package com.example.game

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.opengl.GLES20
import android.opengl.Matrix
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Pure-Kotlin binary glTF 2.0 (.glb) loader with:
 * - Full-body skeletal skinning & automatic bone retargeting (Mixamo, Unity, Rigify, VRoid, Spanish, spatial fallback)
 * - Automatic procedural 2-bone full-body rigging for unrigged single-mesh avatars
 * - Texture deduplication & safe 1024px downscaling to keep VRAM lean
 * - Persistent zero-permission SAF storage + auto-saved selection, scale & rig settings
 */
class GlbSubMesh(
    val vertices: FloatArray, // interleaved rest pose [px,py,pz, nx,ny,nz, u,v]
    val indices: ShortArray,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val alpha: Float,
    val textureBytes: ByteArray? = null,
    val textureKey: Int = -1,
    val partRole: Int = -1, // -1 = full/torso/skinned, >=0 = GlbBoneRole.ordinal for rigid fallback
    val pivotX: Float = 0f,
    val pivotY: Float = 0f,
    val pivotZ: Float = 0f,
    val weights: QuadWeightData? = null
)

class GlbCpuModel(
    val name: String,
    val subMeshes: List<GlbSubMesh>,
    val totalVertices: Int,
    val centerOffsetX: Float,
    val minYOffset: Float,
    val centerOffsetZ: Float,
    val scaleFactor: Float,
    val rig: GlbHumanoidRig,
    val allowDynamicSkinning: Boolean
)

class GlbGpuSubMesh(
    val mesh: GlMesh,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val alpha: Float,
    val textureId: Int,
    val partRole: Int = -1,
    val pivotX: Float = 0f,
    val pivotY: Float = 0f,
    val pivotZ: Float = 0f,
    val restVerts: FloatArray? = null,
    val weights: QuadWeightData? = null,
    val workVerts: FloatArray? = null,
    val workBuffer: FloatBuffer? = null
) {
    val isSkinned: Boolean get() = restVerts != null && weights != null && workVerts != null && workBuffer != null
    fun releaseMesh() {
        mesh.release()
    }
}

class GlbGpuModel(
    val filePath: String,
    val subMeshes: List<GlbGpuSubMesh>,
    private val ownedTextureIds: IntArray,
    val rig: GlbHumanoidRig,
    val totalVertices: Int
) {
    val hasSkinnedMeshes: Boolean = subMeshes.any { it.isSkinned }
    var lastUsedFrame: Long = 0L

    fun release() {
        for (sm in subMeshes) sm.releaseMesh()
        if (ownedTextureIds.isNotEmpty()) {
            GLES20.glDeleteTextures(ownedTextureIds.size, ownedTextureIds, 0)
        }
    }
}

object GlbLoader {
    private const val TAG = "GlbLoader"
    private const val GLB_MAGIC = 0x46546C67 // "glTF"
    private const val CHUNK_JSON = 0x4E4F534A // "JSON"
    private const val CHUNK_BIN = 0x004E4942  // "BIN\0"
    private const val MAX_VERTS_PER_SUBMESH = 60000
    private const val MAX_SKINNED_TOTAL_VERTS = 26000
    private const val MAX_TEXTURE_DIM = 1024

    fun loadFromFile(file: File, displayName: String = file.nameWithoutExtension): GlbCpuModel? {
        return try {
            val bytes = FileInputStream(file).use { it.readBytes() }
            parseGlb(bytes, displayName)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to read GLB file: ${file.absolutePath}", t)
            null
        }
    }

    /** Upload parsed CPU model to GPU with deduplicated, safely downscaled textures. Must run on GL thread! */
    fun uploadToGpu(cpu: GlbCpuModel, filePath: String): GlbGpuModel {
        val texMap = HashMap<Int, Int>()
        val ownedTex = ArrayList<Int>()
        val gpuSubs = ArrayList<GlbGpuSubMesh>(cpu.subMeshes.size)

        for (sm in cpu.subMeshes) {
            val skinnable = cpu.allowDynamicSkinning && sm.weights != null
            val glMesh = GlMesh(sm.vertices, sm.indices, dynamic = skinnable)
            var texId = 0
            if (sm.textureBytes != null && sm.textureBytes.isNotEmpty()) {
                val key = if (sm.textureKey >= 0) sm.textureKey else sm.textureBytes.contentHashCode()
                val cached = texMap[key]
                if (cached != null) {
                    texId = cached
                } else {
                    texId = decodeAndUploadTexture(sm.textureBytes)
                    if (texId != 0) {
                        texMap[key] = texId
                        ownedTex.add(texId)
                    }
                }
            }
            gpuSubs.add(
                GlbGpuSubMesh(
                    mesh = glMesh,
                    colorR = sm.colorR,
                    colorG = sm.colorG,
                    colorB = sm.colorB,
                    alpha = sm.alpha,
                    textureId = texId,
                    partRole = sm.partRole,
                    pivotX = sm.pivotX,
                    pivotY = sm.pivotY,
                    pivotZ = sm.pivotZ,
                    restVerts = if (skinnable) sm.vertices else null,
                    weights = if (skinnable) sm.weights else null,
                    workVerts = if (skinnable) FloatArray(sm.vertices.size) else null,
                    workBuffer = if (skinnable) GlbAnimator.allocFloatBuffer(sm.vertices.size) else null
                )
            )
        }
        return GlbGpuModel(filePath, gpuSubs, ownedTex.toIntArray(), cpu.rig, cpu.totalVertices)
    }

    private fun decodeAndUploadTexture(bytes: ByteArray): Int {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
            var sample = 1
            val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
            while (maxSide / sample > MAX_TEXTURE_DIM) sample *= 2
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return 0
            ProceduralTextures.loadTexture(bmp, repeat = true)
        } catch (_: Throwable) {
            0
        }
    }

    fun parseGlb(data: ByteArray, displayName: String): GlbCpuModel? {
        if (data.size < 20) return null
        val buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buf.int
        val version = buf.int
        val length = buf.int
        if (magic != GLB_MAGIC || version != 2 || length > data.size + 4) {
            Log.e(TAG, "Invalid GLB header magic=$magic version=$version len=$length size=${data.size}")
            return null
        }

        var jsonText: String? = null
        var binStart = 0
        var binLen = 0
        var offset = 12
        while (offset + 8 <= data.size) {
            buf.position(offset)
            val chunkLen = buf.int
            val chunkType = buf.int
            val chunkDataStart = offset + 8
            if (chunkDataStart + chunkLen > data.size) break
            if (chunkType == CHUNK_JSON) {
                jsonText = String(data, chunkDataStart, chunkLen, Charsets.UTF_8)
            } else if (chunkType == CHUNK_BIN) {
                binStart = chunkDataStart
                binLen = chunkLen
            }
            offset = chunkDataStart + chunkLen
        }
        if (jsonText == null || binLen <= 0) return null

        val root = JSONObject(jsonText)
        val accessors = root.optJSONArray("accessors") ?: return null
        val bufferViews = root.optJSONArray("bufferViews") ?: return null
        val meshes = root.optJSONArray("meshes") ?: return null
        val materials = root.optJSONArray("materials")
        val textures = root.optJSONArray("textures")
        val images = root.optJSONArray("images")
        val nodes = root.optJSONArray("nodes")
        val skins = root.optJSONArray("skins")

        // Pre-compute world matrices for ALL nodes (mesh transforms + skeleton joint rest pivots!)
        val nodeWorldMat = HashMap<Int, FloatArray>()
        val meshToWorldMat = HashMap<Int, FloatArray>()
        val meshToNodeName = HashMap<Int, String>()
        val meshToSkinIdx = HashMap<Int, Int>()

        if (nodes != null) {
            val childSet = HashSet<Int>()
            for (i in 0 until nodes.length()) {
                val children = nodes.getJSONObject(i).optJSONArray("children") ?: continue
                for (k in 0 until children.length()) childSet.add(children.getInt(k))
            }
            fun visit(nodeIdx: Int, parentMat: FloatArray) {
                val node = nodes.getJSONObject(nodeIdx)
                val local = readNodeMatrix(node)
                val world = FloatArray(16)
                Matrix.multiplyMM(world, 0, parentMat, 0, local, 0)
                nodeWorldMat[nodeIdx] = world
                if (node.has("mesh")) {
                    val mIdx = node.getInt("mesh")
                    if (!meshToWorldMat.containsKey(mIdx)) {
                        meshToWorldMat[mIdx] = world
                        meshToNodeName[mIdx] = node.optString("name", "")
                        if (node.has("skin")) meshToSkinIdx[mIdx] = node.getInt("skin")
                    }
                }
                val children = node.optJSONArray("children") ?: return
                for (k in 0 until children.length()) {
                    visit(children.getInt(k), world)
                }
            }
            val identity = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
            for (i in 0 until nodes.length()) {
                if (i !in childSet) visit(i, identity)
            }
        }

        val tempSubs = ArrayList<TempSub>()
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        var totalVerts = 0
        var hasAnySkinWeights = false

        val identity = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
        val tmpPos = FloatArray(4)
        val tmpOut = FloatArray(4)
        val imageBytesCache = HashMap<Int, ByteArray>()

        for (mIdx in 0 until meshes.length()) {
            val meshObj = meshes.getJSONObject(mIdx)
            val meshName = meshObj.optString("name", "")
            val fullName = (meshToNodeName[mIdx] ?: "").ifBlank { meshName }
            val prims = meshObj.optJSONArray("primitives") ?: continue
            val mat4 = meshToWorldMat[mIdx] ?: identity
            val skinIdx = meshToSkinIdx[mIdx] ?: -1

            for (pIdx in 0 until prims.length()) {
                val prim = prims.getJSONObject(pIdx)
                if (prim.optInt("mode", 4) != 4) continue
                val attrs = prim.optJSONObject("attributes") ?: continue
                if (!attrs.has("POSITION")) continue

                val positions = readFloatAccessor(data, binStart, accessors, bufferViews, attrs.getInt("POSITION"), 3) ?: continue
                val vertCount = positions.size / 3
                if (vertCount < 3) continue

                val normals = if (attrs.has("NORMAL")) readFloatAccessor(data, binStart, accessors, bufferViews, attrs.getInt("NORMAL"), 3) else null
                val uvs = if (attrs.has("TEXCOORD_0")) readFloatAccessor(data, binStart, accessors, bufferViews, attrs.getInt("TEXCOORD_0"), 2) else null

                // Read real skeletal bone influences when present!
                val rawJoints = if (skinIdx >= 0 && attrs.has("JOINTS_0")) {
                    readJointAccessor(data, binStart, accessors, bufferViews, attrs.getInt("JOINTS_0"))
                } else null
                val rawWeights = if (skinIdx >= 0 && attrs.has("WEIGHTS_0")) {
                    readWeightAccessor(data, binStart, accessors, bufferViews, attrs.getInt("WEIGHTS_0"))
                } else null
                if (rawJoints != null && rawWeights != null) hasAnySkinWeights = true

                val rawIndices = if (prim.has("indices")) {
                    readIndexAccessor(data, binStart, accessors, bufferViews, prim.getInt("indices"))
                } else {
                    IntArray(vertCount) { it }
                } ?: continue

                var cr = 0.88f; var cg = 0.88f; var cb = 0.90f; var ca = 1.0f
                var texBytes: ByteArray? = null
                var texKey = -1
                if (prim.has("material") && materials != null) {
                    val matObj = materials.optJSONObject(prim.getInt("material"))
                    val pbr = matObj?.optJSONObject("pbrMetallicRoughness")
                    val factor = pbr?.optJSONArray("baseColorFactor")
                    if (factor != null && factor.length() >= 3) {
                        cr = factor.getDouble(0).toFloat()
                        cg = factor.getDouble(1).toFloat()
                        cb = factor.getDouble(2).toFloat()
                        ca = if (factor.length() >= 4) factor.getDouble(3).toFloat() else 1f
                    }
                    val baseTex = pbr?.optJSONObject("baseColorTexture")
                    if (baseTex != null && textures != null && images != null) {
                        val texObj = textures.optJSONObject(baseTex.getInt("index"))
                        val imgIdx = texObj?.optInt("source", -1) ?: -1
                        if (imgIdx >= 0 && imgIdx < images.length()) {
                            texKey = imgIdx
                            texBytes = imageBytesCache[imgIdx]
                            if (texBytes == null) {
                                val imgObj = images.getJSONObject(imgIdx)
                                if (imgObj.has("bufferView")) {
                                    val bv = bufferViews.getJSONObject(imgObj.getInt("bufferView"))
                                    val bvOff = binStart + bv.optInt("byteOffset", 0)
                                    val bvLen = bv.getInt("byteLength")
                                    if (bvOff >= 0 && bvOff + bvLen <= data.size) {
                                        val copied = data.copyOfRange(bvOff, bvOff + bvLen)
                                        imageBytesCache[imgIdx] = copied
                                        texBytes = copied
                                    }
                                }
                            }
                        }
                    }
                }

                val triCount = rawIndices.size / 3
                val outVerts = ArrayList<Float>()
                val outInds = ArrayList<Short>()
                val outJ = if (rawJoints != null && rawWeights != null) ArrayList<Int>() else null
                val outW = if (rawJoints != null && rawWeights != null) ArrayList<Float>() else null
                val remap = HashMap<Int, Short>()

                fun flushChunk() {
                    if (outInds.isNotEmpty()) {
                        tempSubs.add(
                            TempSub(
                                outVerts.toFloatArray(),
                                outInds.toShortArray(),
                                cr, cg, cb, ca,
                                texBytes, texKey,
                                fullName, skinIdx,
                                outJ?.toIntArray(),
                                outW?.toFloatArray()
                            )
                        )
                        totalVerts += outVerts.size / 8
                    }
                    outVerts.clear()
                    outInds.clear()
                    outJ?.clear()
                    outW?.clear()
                    remap.clear()
                }

                for (t in 0 until triCount) {
                    val i0 = rawIndices[t * 3]
                    val i1 = rawIndices[t * 3 + 1]
                    val i2 = rawIndices[t * 3 + 2]
                    if (i0 < 0 || i1 < 0 || i2 < 0 || i0 >= vertCount || i1 >= vertCount || i2 >= vertCount) continue
                    if (remap.size > MAX_VERTS_PER_SUBMESH - 3) flushChunk()

                    var fnx = 0f; var fny = 1f; var fnz = 0f
                    if (normals == null) {
                        val ax = positions[i1 * 3] - positions[i0 * 3]
                        val ay = positions[i1 * 3 + 1] - positions[i0 * 3 + 1]
                        val az = positions[i1 * 3 + 2] - positions[i0 * 3 + 2]
                        val bx = positions[i2 * 3] - positions[i0 * 3]
                        val by = positions[i2 * 3 + 1] - positions[i0 * 3 + 1]
                        val bz = positions[i2 * 3 + 2] - positions[i0 * 3 + 2]
                        fnx = ay * bz - az * by; fny = az * bx - ax * bz; fnz = ax * by - ay * bx
                        val len = sqrt(fnx * fnx + fny * fny + fnz * fnz).coerceAtLeast(0.0001f)
                        fnx /= len; fny /= len; fnz /= len
                    }

                    val tri = intArrayOf(i0, i1, i2)
                    for (srcIdx in tri) {
                        val existing = remap[srcIdx]
                        if (existing != null) {
                            outInds.add(existing)
                        } else {
                            tmpPos[0] = positions[srcIdx * 3]
                            tmpPos[1] = positions[srcIdx * 3 + 1]
                            tmpPos[2] = positions[srcIdx * 3 + 2]
                            tmpPos[3] = 1f
                            Matrix.multiplyMV(tmpOut, 0, mat4, 0, tmpPos, 0)
                            val px = tmpOut[0]; val py = tmpOut[1]; val pz = tmpOut[2]
                            if (px < minX) minX = px; if (px > maxX) maxX = px
                            if (py < minY) minY = py; if (py > maxY) maxY = py
                            if (pz < minZ) minZ = pz; if (pz > maxZ) maxZ = pz

                            val nx0 = if (normals != null) normals[srcIdx * 3] else fnx
                            val ny0 = if (normals != null) normals[srcIdx * 3 + 1] else fny
                            val nz0 = if (normals != null) normals[srcIdx * 3 + 2] else fnz
                            val rnx = mat4[0] * nx0 + mat4[4] * ny0 + mat4[8] * nz0
                            val rny = mat4[1] * nx0 + mat4[5] * ny0 + mat4[9] * nz0
                            val rnz = mat4[2] * nx0 + mat4[6] * ny0 + mat4[10] * nz0
                            val rLen = sqrt(rnx * rnx + rny * rny + rnz * rnz).coerceAtLeast(0.0001f)

                            val u = if (uvs != null) uvs[srcIdx * 2] else 0.5f
                            val v = if (uvs != null) uvs[srcIdx * 2 + 1] else 0.5f

                            val newIdx = (outVerts.size / 8).toShort()
                            outVerts.add(px); outVerts.add(py); outVerts.add(pz)
                            outVerts.add(rnx / rLen); outVerts.add(rny / rLen); outVerts.add(rnz / rLen)
                            outVerts.add(u); outVerts.add(v)
                            if (outJ != null && outW != null && rawJoints != null && rawWeights != null) {
                                val jb = srcIdx * 4
                                for (k in 0 until 4) {
                                    outJ.add(if (jb + k < rawJoints.size) rawJoints[jb + k] else 0)
                                    outW.add(if (jb + k < rawWeights.size) rawWeights[jb + k] else 0f)
                                }
                            }
                            remap[srcIdx] = newIdx
                            outInds.add(newIdx)
                        }
                    }
                }
                flushChunk()
            }
        }

        if (tempSubs.isEmpty()) return null
        val spanY = (maxY - minY).coerceAtLeast(0.001f)
        val spanXZ = max(maxX - minX, maxZ - minZ).coerceAtLeast(0.001f)
        val normScale = min(1.95f / spanY, 2.2f / spanXZ).coerceIn(0.002f, 250f)
        val cx = (minX + maxX) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        val normH = spanY * normScale
        val normHalfW = (maxX - minX) * 0.5f * normScale

        // Normalize all vertex positions into clean hero space [y in 0..normH]
        for (ts in tempSubs) {
            val v = ts.verts
            var i = 0
            while (i < v.size) {
                v[i] = (v[i] - cx) * normScale
                v[i + 1] = (v[i + 1] - minY) * normScale
                v[i + 2] = (v[i + 2] - cz) * normScale
                i += 8
            }
        }

        // Build full-body rig: real glTF skins auto-retargeted -> OR multi-part pivots -> OR procedural auto-rig!
        val skinRoleMaps = HashMap<Int, IntArray>()
        var primaryRig: GlbHumanoidRig? = null
        if (hasAnySkinWeights && skins != null && nodes != null) {
            for (sIdx in 0 until skins.length()) {
                val skinObj = skins.optJSONObject(sIdx) ?: continue
                val jointsArr = skinObj.optJSONArray("joints") ?: continue
                if (jointsArr.length() == 0) continue
                val jNames = Array<String?>(jointsArr.length()) { null }
                val jx = FloatArray(jointsArr.length())
                val jy = FloatArray(jointsArr.length())
                val jz = FloatArray(jointsArr.length())
                for (ji in 0 until jointsArr.length()) {
                    val nIdx = jointsArr.getInt(ji)
                    jNames[ji] = nodes.optJSONObject(nIdx)?.optString("name", null)
                    val wm = nodeWorldMat[nIdx] ?: identity
                    jx[ji] = (wm[12] - cx) * normScale
                    jy[ji] = (wm[13] - minY) * normScale
                    jz[ji] = (wm[14] - cz) * normScale
                }
                val (roleMap, builtRig) = GlbBoneMapper.buildRigFromJoints(jNames, jx, jy, jz, normH, normHalfW)
                skinRoleMaps[sIdx] = roleMap
                if (primaryRig == null || builtRig.mappedBoneCount > primaryRig.mappedBoneCount) {
                    primaryRig = builtRig
                }
            }
        }

        // Fallback rig if the model has NO real glTF skin joints
        val hasRealSkin = primaryRig != null && skinRoleMaps.isNotEmpty()
        var workingSubs = tempSubs
        var detectedPartRoles: IntArray? = null
        var detectedPartRig: GlbHumanoidRig? = null

        if (!hasRealSkin) {
            // Split merged meshes into position-connected 3D islands (keeps all 6 faces of blocky limbs solid!)
            val islandSubs = ArrayList<TempSub>()
            for (ts in tempSubs) {
                if (ts.verts.size / 8 <= MAX_VERTS_PER_SUBMESH && ts.inds.size / 3 in 1..20000) {
                    val split = splitConnectedIslands(ts)
                    if (split != null && split.size in 2..160) {
                        islandSubs.addAll(split)
                    } else {
                        islandSubs.add(ts)
                    }
                } else {
                    islandSubs.add(ts)
                }
            }
            val classified = classifyRigidLimbIslands(islandSubs, normH, normHalfW)
            if (classified != null) {
                workingSubs = islandSubs
                detectedPartRoles = classified.first
                detectedPartRig = classified.second
            }
        }

        val useDetectedParts = !hasRealSkin && detectedPartRoles != null && detectedPartRig != null
        val combinedVertsSample = if (!hasRealSkin && !useDetectedParts) {
            val all = FloatArray(workingSubs.sumOf { it.verts.size })
            var pos = 0
            for (ts in workingSubs) {
                System.arraycopy(ts.verts, 0, all, pos, ts.verts.size)
                pos += ts.verts.size
            }
            all
        } else null
        val rig = primaryRig ?: detectedPartRig ?: GlbAutoRigger.buildAutoRig(combinedVertsSample ?: workingSubs.first().verts)
        // Strict LEGO mode: NEVER auto-skin/warp unrigged GLBs! Only allow bone skinning if the GLB has real bones
        // (and even then, each vertex is locked rigidly to 1 solid LEGO limb group so zero knees/elbows/skins bug out).
        val allowDynamicSkinning = !useDetectedParts && hasRealSkin && totalVerts <= MAX_SKINNED_TOTAL_VERTS
        val allowPartFallback = useDetectedParts || workingSubs.size >= 2

        val finalSubs = ArrayList<GlbSubMesh>(workingSubs.size)
        for ((subIdx, ts) in workingSubs.withIndex()) {
            val v = ts.verts
            var sMinX = Float.MAX_VALUE; var sMaxX = -Float.MAX_VALUE
            var sMinY = Float.MAX_VALUE; var sMaxY = -Float.MAX_VALUE
            var sMinZ = Float.MAX_VALUE; var sMaxZ = -Float.MAX_VALUE
            var i = 0
            while (i < v.size) {
                val x = v[i]; val y = v[i + 1]; val z = v[i + 2]
                if (x < sMinX) sMinX = x; if (x > sMaxX) sMaxX = x
                if (y < sMinY) sMinY = y; if (y > sMaxY) sMaxY = y
                if (z < sMinZ) sMinZ = z; if (z > sMaxZ) sMaxZ = z
                i += 8
            }
            val pCx = (sMinX + sMaxX) * 0.5f
            val pCy = (sMinY + sMaxY) * 0.5f
            val pCz = (sMinZ + sMaxZ) * 0.5f
            val partH = sMaxY - sMinY

            var roleOrd = -1
            var pvX = pCx; var pvY = pCy; var pvZ = pCz
            if (useDetectedParts && detectedPartRoles != null) {
                roleOrd = detectedPartRoles[subIdx]
                if (roleOrd in 0 until GlbBoneRole.COUNT) {
                    pvX = rig.pivotX[roleOrd]
                    pvY = rig.pivotY[roleOrd]
                    pvZ = rig.pivotZ[roleOrd]
                }
            } else if (allowPartFallback && partH <= normH * 0.72f) {
                val byName = GlbBoneMapper.mapNameToRole(ts.nodeName)
                val chosen = byName ?: if (partH <= 1.25f) {
                    GlbBoneMapper.mapPositionToRole(pCx, pCy, pCz, normH, normHalfW)
                } else null
                if (chosen != null) {
                    roleOrd = chosen.ordinal
                    pvX = rig.pivotX[roleOrd]
                    pvY = rig.pivotY[roleOrd]
                    pvZ = rig.pivotZ[roleOrd]
                }
            }

            // Build 2-bone skin weights per vertex ONLY when dynamic skinning is actually used
            val qWeights: QuadWeightData? = if (allowDynamicSkinning) {
                val roleMap = if (ts.skinIdx >= 0) skinRoleMaps[ts.skinIdx] else null
                if (hasRealSkin && roleMap != null && ts.jointIds != null && ts.jointWeights != null) {
                    retargetVertexWeights(v.size / 8, ts.jointIds, ts.jointWeights, roleMap)
                } else {
                    GlbAutoRigger.assignWeights(v, rig)
                }
            } else null

            finalSubs.add(
                GlbSubMesh(
                    vertices = v,
                    indices = ts.inds,
                    colorR = ts.cr,
                    colorG = ts.cg,
                    colorB = ts.cb,
                    alpha = ts.ca,
                    textureBytes = ts.texBytes,
                    textureKey = ts.texKey,
                    partRole = roleOrd,
                    pivotX = pvX,
                    pivotY = pvY,
                    pivotZ = pvZ,
                    weights = qWeights
                )
            )
        }

        val finalRig = when {
            useDetectedParts -> rig
            !allowDynamicSkinning && allowPartFallback ->
                GlbHumanoidRig(GlbRigMode.PARTS, rig.mappedBoneCount, rig.pivotX, rig.pivotY, rig.pivotZ, rig.rolePresent)
            else -> rig
        }

        return GlbCpuModel(
            name = displayName,
            subMeshes = finalSubs,
            totalVertices = totalVerts,
            centerOffsetX = cx,
            minYOffset = minY,
            centerOffsetZ = cz,
            scaleFactor = normScale,
            rig = finalRig,
            allowDynamicSkinning = allowDynamicSkinning
        )
    }

    private class TempSub(
        val verts: FloatArray,
        val inds: ShortArray,
        val cr: Float, val cg: Float, val cb: Float, val ca: Float,
        val texBytes: ByteArray?,
        val texKey: Int,
        val nodeName: String,
        val skinIdx: Int,
        val jointIds: IntArray?,
        val jointWeights: FloatArray?
    )

    /** Split merged submesh into position-connected 3D islands (solid arms, fists, legs, head). */
    private fun splitConnectedIslands(src: TempSub): List<TempSub>? =
        extractIslandsGeneric(src.verts, src.inds) { nv, ni ->
            TempSub(nv, ni, src.cr, src.cg, src.cb, src.ca, src.texBytes, src.texKey, src.nodeName, src.skinIdx, null, null)
        }

    /**
     * Classify solid islands into anatomical roles (HEAD, LEFT/RIGHT ARM, LEFT/RIGHT LEG, CHEST/HIPS)
     * and compute exact socket pivots from each limb's actual union bounding box.
     * Returns null if distinct arms + legs aren't clearly separated (single watertight shell).
     */
    private fun classifyRigidLimbIslands(
        subs: List<TempSub>,
        normH: Float,
        normHalfW: Float
    ): Pair<IntArray, GlbHumanoidRig>? {
        if (subs.size < 4) return null

        val count = subs.size
        val minXs = FloatArray(count); val maxXs = FloatArray(count)
        val minYs = FloatArray(count); val maxYs = FloatArray(count)
        val minZs = FloatArray(count); val maxZs = FloatArray(count)
        var maxTorsoCandidateW = 0f

        for (s in 0 until count) {
            val v = subs[s].verts
            var x0 = Float.MAX_VALUE; var x1 = -Float.MAX_VALUE
            var y0 = Float.MAX_VALUE; var y1 = -Float.MAX_VALUE
            var z0 = Float.MAX_VALUE; var z1 = -Float.MAX_VALUE
            var i = 0
            while (i < v.size) {
                val x = v[i]; val y = v[i + 1]; val z = v[i + 2]
                if (x < x0) x0 = x; if (x > x1) x1 = x
                if (y < y0) y0 = y; if (y > y1) y1 = y
                if (z < z0) z0 = z; if (z > z1) z1 = z
                i += 8
            }
            minXs[s] = x0; maxXs[s] = x1
            minYs[s] = y0; maxYs[s] = y1
            minZs[s] = z0; maxZs[s] = z1
            val cy = (y0 + y1) * 0.5f
            val spansCenter = x0 < -0.04f && x1 > 0.04f
            if (spansCenter && cy in (normH * 0.44f)..(normH * 0.78f)) {
                val hw = max(abs(x0), abs(x1))
                if (hw > maxTorsoCandidateW && hw < normHalfW * 0.85f) {
                    maxTorsoCandidateW = hw
                }
            }
        }

        // Torso half-width cleanly separates central torso/head/pelvis from outer arms
        val torsoHalfW = if (maxTorsoCandidateW > 0.14f) {
            maxTorsoCandidateW * 0.90f
        } else {
            (normHalfW * 0.44f).coerceIn(0.18f, 0.42f)
        }

        val roles = IntArray(count) { GlbBoneRole.CHEST.ordinal }
        val rHips = GlbBoneRole.ROOT_HIPS.ordinal
        val rChest = GlbBoneRole.CHEST.ordinal
        val rHead = GlbBoneRole.HEAD.ordinal
        val rLArm = GlbBoneRole.LEFT_UPPER_ARM.ordinal
        val rRArm = GlbBoneRole.RIGHT_UPPER_ARM.ordinal
        val rLLeg = GlbBoneRole.LEFT_THIGH.ordinal
        val rRLeg = GlbBoneRole.RIGHT_THIGH.ordinal

        var hasLArm = false; var hasRArm = false
        var hasLLeg = false; var hasRLeg = false
        var hasHead = false

        // Union bounding boxes per role so multi-piece arms (arm + fist) or legs (leg + boot) share one clean socket!
        val uMinX = FloatArray(GlbBoneRole.COUNT) { Float.MAX_VALUE }
        val uMaxX = FloatArray(GlbBoneRole.COUNT) { -Float.MAX_VALUE }
        val uMinY = FloatArray(GlbBoneRole.COUNT) { Float.MAX_VALUE }
        val uMaxY = FloatArray(GlbBoneRole.COUNT) { -Float.MAX_VALUE }
        val uMinZ = FloatArray(GlbBoneRole.COUNT) { Float.MAX_VALUE }
        val uMaxZ = FloatArray(GlbBoneRole.COUNT) { -Float.MAX_VALUE }

        fun include(role: Int, s: Int) {
            if (minXs[s] < uMinX[role]) uMinX[role] = minXs[s]
            if (maxXs[s] > uMaxX[role]) uMaxX[role] = maxXs[s]
            if (minYs[s] < uMinY[role]) uMinY[role] = minYs[s]
            if (maxYs[s] > uMaxY[role]) uMaxY[role] = maxYs[s]
            if (minZs[s] < uMinZ[role]) uMinZ[role] = minZs[s]
            if (maxZs[s] > uMaxZ[role]) uMaxZ[role] = maxZs[s]
        }

        for (s in 0 until count) {
            val cx = (minXs[s] + maxXs[s]) * 0.5f
            val cy = (minYs[s] + maxYs[s]) * 0.5f
            val h = maxYs[s] - minYs[s]
            val crossesMid = minXs[s] < -0.05f && maxXs[s] > 0.05f
            val byName = GlbBoneMapper.mapNameToRole(subs[s].nodeName)

            val assigned = when {
                // Reject full-body merged island if somehow present
                h > normH * 0.80f -> rHips
                // Explicit node name if it's unmistakably a limb/head
                byName == GlbBoneRole.HEAD -> rHead
                byName == GlbBoneRole.LEFT_UPPER_ARM || byName == GlbBoneRole.LEFT_FOREARM -> rLArm
                byName == GlbBoneRole.RIGHT_UPPER_ARM || byName == GlbBoneRole.RIGHT_FOREARM -> rRArm
                byName == GlbBoneRole.LEFT_THIGH || byName == GlbBoneRole.LEFT_SHIN || byName == GlbBoneRole.LEFT_FOOT -> rLLeg
                byName == GlbBoneRole.RIGHT_THIGH || byName == GlbBoneRole.RIGHT_SHIN || byName == GlbBoneRole.RIGHT_FOOT -> rRLeg
                // Geometric classification (works even when names are generic Cube.001, Mesh_0, etc.!)
                // 1. Head & hair/eyes/helmet above shoulders near center
                cy >= normH * 0.73f && abs(cx) <= torsoHalfW * 0.92f -> rHead
                // 2. Arms & fists clearly outside torso width (includes low-hanging blocky fists!)
                !crossesMid && abs(cx) >= torsoHalfW * 0.84f && maxYs[s] >= normH * 0.30f && minYs[s] >= normH * 0.10f -> {
                    if (cx < 0f) rLArm else rRArm
                }
                // 3. Legs & feet below waist, cleanly inside torso width on left or right side
                !crossesMid && maxYs[s] <= normH * 0.58f && minYs[s] <= normH * 0.28f && abs(cx) < torsoHalfW * 0.96f -> {
                    if (cx < 0f) rLLeg else rRLeg
                }
                // 4. Pelvis/belt/shorts crossing center below waist
                cy < normH * 0.48f -> rHips
                // 5. Torso / chest / shoulder armor
                else -> rChest
            }

            roles[s] = assigned
            include(assigned, s)
            when (assigned) {
                rLArm -> hasLArm = true
                rRArm -> hasRArm = true
                rLLeg -> hasLLeg = true
                rRLeg -> hasRLeg = true
                rHead -> hasHead = true
            }
        }

        // Require actual separated arms AND legs before trusting rigid part animation
        val limbOk = (hasLArm || hasRArm) && (hasLLeg || hasRLeg)
        if (!limbOk) return null

        val pX = FloatArray(GlbBoneRole.COUNT) { GlbBoneRole.ALL[it].defaultX }
        val pY = FloatArray(GlbBoneRole.COUNT) { GlbBoneRole.ALL[it].defaultY }
        val pZ = FloatArray(GlbBoneRole.COUNT) { GlbBoneRole.ALL[it].defaultZ }

        // Core pivots scaled to model height
        pX[rHips] = 0f; pY[rHips] = normH * 0.45f; pZ[rHips] = 0f
        pX[GlbBoneRole.SPINE_TORSO.ordinal] = 0f; pY[GlbBoneRole.SPINE_TORSO.ordinal] = normH * 0.54f; pZ[GlbBoneRole.SPINE_TORSO.ordinal] = 0f
        pX[rChest] = 0f; pY[rChest] = normH * 0.68f; pZ[rChest] = 0f

        if (hasHead && uMaxY[rHead] > uMinY[rHead]) {
            pX[rHead] = (uMinX[rHead] + uMaxX[rHead]) * 0.5f
            pY[rHead] = uMinY[rHead] + (uMaxY[rHead] - uMinY[rHead]) * 0.08f
            pZ[rHead] = (uMinZ[rHead] + uMaxZ[rHead]) * 0.5f
        } else {
            pX[rHead] = 0f; pY[rHead] = normH * 0.78f; pZ[rHead] = 0f
        }
        pX[GlbBoneRole.NECK.ordinal] = pX[rHead]
        pY[GlbBoneRole.NECK.ordinal] = (pY[rHead] - normH * 0.03f).coerceAtLeast(normH * 0.65f)
        pZ[GlbBoneRole.NECK.ordinal] = pZ[rHead]

        // Shoulder sockets sit at the real inner-top edge of each arm's union box!
        if (hasLArm && uMaxY[rLArm] > uMinY[rLArm]) {
            val w = uMaxX[rLArm] - uMinX[rLArm]
            val h = uMaxY[rLArm] - uMinY[rLArm]
            pX[rLArm] = uMaxX[rLArm] - w * 0.22f
            pY[rLArm] = uMaxY[rLArm] - h * 0.16f
            pZ[rLArm] = (uMinZ[rLArm] + uMaxZ[rLArm]) * 0.5f
        }
        if (hasRArm && uMaxY[rRArm] > uMinY[rRArm]) {
            val w = uMaxX[rRArm] - uMinX[rRArm]
            val h = uMaxY[rRArm] - uMinY[rRArm]
            pX[rRArm] = uMinX[rRArm] + w * 0.22f
            pY[rRArm] = uMaxY[rRArm] - h * 0.16f
            pZ[rRArm] = (uMinZ[rRArm] + uMaxZ[rRArm]) * 0.5f
        }

        // Hip sockets sit at the real top-center of each leg's union box!
        if (hasLLeg && uMaxY[rLLeg] > uMinY[rLLeg]) {
            val h = uMaxY[rLLeg] - uMinY[rLLeg]
            pX[rLLeg] = (uMinX[rLLeg] + uMaxX[rLLeg]) * 0.5f
            pY[rLLeg] = uMaxY[rLLeg] - h * 0.10f
            pZ[rLLeg] = (uMinZ[rLLeg] + uMaxZ[rLLeg]) * 0.5f
        }
        if (hasRLeg && uMaxY[rRLeg] > uMinY[rRLeg]) {
            val h = uMaxY[rRLeg] - uMinY[rRLeg]
            pX[rRLeg] = (uMinX[rRLeg] + uMaxX[rRLeg]) * 0.5f
            pY[rRLeg] = uMaxY[rRLeg] - h * 0.10f
            pZ[rRLeg] = (uMinZ[rRLeg] + uMaxZ[rRLeg]) * 0.5f
        }

        val mapped = (if (hasHead) 1 else 0) + (if (hasLArm) 1 else 0) + (if (hasRArm) 1 else 0) +
            (if (hasLLeg) 1 else 0) + (if (hasRLeg) 1 else 0) + 2
        return roles to GlbHumanoidRig(
            mode = GlbRigMode.PARTS,
            mappedBoneCount = mapped,
            pivotX = pX,
            pivotY = pY,
            pivotZ = pZ
        )
    }

    private fun <T> extractIslandsGeneric(
        verts: FloatArray,
        inds: ShortArray,
        build: (FloatArray, ShortArray) -> T
    ): List<T>? {
        val vCount = verts.size / 8
        val triCount = inds.size / 3
        if (vCount < 6 || triCount < 4) return null

        val parent = IntArray(triCount) { it }
        fun find(x: Int): Int {
            var r = x
            while (parent[r] != r) {
                parent[r] = parent[parent[r]]
                r = parent[r]
            }
            return r
        }
        fun union(a: Int, b: Int) {
            val ra = find(a); val rb = find(b)
            if (ra != rb) parent[ra] = rb
        }

        // Quantize positions to ~5mm grid so hard-edged cube faces stay welded into ONE solid piece!
        val invEps = 200f
        val posOwner = HashMap<Long, Int>(vCount)
        for (t in 0 until triCount) {
            for (k in 0 until 3) {
                val vi = inds[t * 3 + k].toInt() and 0xFFFF
                if (vi >= vCount) continue
                val qx = (verts[vi * 8] * invEps).toInt().toLong() and 0x1FFFFFL
                val qy = (verts[vi * 8 + 1] * invEps).toInt().toLong() and 0x1FFFFFL
                val qz = (verts[vi * 8 + 2] * invEps).toInt().toLong() and 0x1FFFFFL
                val key = (qx shl 42) or (qy shl 21) or qz
                val prev = posOwner.put(key, t)
                if (prev != null) union(t, prev)
            }
        }

        val groups = HashMap<Int, ArrayList<Int>>()
        for (t in 0 until triCount) {
            val root = find(t)
            groups.getOrPut(root) { ArrayList() }.add(t)
        }
        if (groups.size < 2 || groups.size > 160) return null

        val out = ArrayList<T>(groups.size)
        for (triList in groups.values) {
            val remap = HashMap<Int, Short>(triList.size * 2)
            val nv = ArrayList<Float>(triList.size * 24)
            val ni = ShortArray(triList.size * 3)
            for ((ti, tIdx) in triList.withIndex()) {
                for (k in 0 until 3) {
                    val srcIdx = inds[tIdx * 3 + k].toInt() and 0xFFFF
                    val mapped = remap[srcIdx] ?: run {
                        val id = (nv.size / 8).toShort()
                        val b = srcIdx * 8
                        for (c in 0 until 8) nv.add(verts[b + c])
                        remap[srcIdx] = id
                        id
                    }
                    ni[ti * 3 + k] = mapped
                }
            }
            out.add(build(nv.toFloatArray(), ni))
        }
        return out
    }

    /** Retarget glTF joint indices rigidly (100% weight on 1 collapsed LEGO part bone) so no knees/elbows/skins bend or tear. */
    private fun retargetVertexWeights(
        vCount: Int,
        jointIds: IntArray,
        jointWeights: FloatArray,
        roleMap: IntArray
    ): QuadWeightData {
        val b0 = ByteArray(vCount)
        val b1 = ByteArray(vCount)
        val w0 = FloatArray(vCount)
        val w1 = FloatArray(vCount)
        val roleAcc = FloatArray(GlbBoneRole.COUNT)

        fun collapseToRigidLegoRole(role: Int): Int = when (role) {
            GlbBoneRole.LEFT_FOREARM.ordinal -> GlbBoneRole.LEFT_UPPER_ARM.ordinal
            GlbBoneRole.RIGHT_FOREARM.ordinal -> GlbBoneRole.RIGHT_UPPER_ARM.ordinal
            GlbBoneRole.LEFT_SHIN.ordinal, GlbBoneRole.LEFT_FOOT.ordinal -> GlbBoneRole.LEFT_THIGH.ordinal
            GlbBoneRole.RIGHT_SHIN.ordinal, GlbBoneRole.RIGHT_FOOT.ordinal -> GlbBoneRole.RIGHT_THIGH.ordinal
            GlbBoneRole.NECK.ordinal -> GlbBoneRole.HEAD.ordinal
            GlbBoneRole.SPINE_TORSO.ordinal, GlbBoneRole.CHEST.ordinal -> GlbBoneRole.ROOT_HIPS.ordinal
            else -> role
        }

        for (vi in 0 until vCount) {
            for (r in 0 until GlbBoneRole.COUNT) roleAcc[r] = 0f
            val base = vi * 4
            for (k in 0 until 4) {
                val wt = if (base + k < jointWeights.size) jointWeights[base + k] else 0f
                if (wt <= 0.0001f) continue
                val ji = if (base + k < jointIds.size) jointIds[base + k] else 0
                val rawRole = if (ji in roleMap.indices) roleMap[ji] else GlbBoneRole.ROOT_HIPS.ordinal
                val rigidRole = collapseToRigidLegoRole(rawRole)
                roleAcc[rigidRole] += wt
            }
            var bestR0 = GlbBoneRole.ROOT_HIPS.ordinal
            var bestW0 = -1f
            for (r in 0 until GlbBoneRole.COUNT) {
                val wt = roleAcc[r]
                if (wt > bestW0) {
                    bestW0 = wt
                    bestR0 = r
                }
            }
            b0[vi] = bestR0.toByte()
            b1[vi] = bestR0.toByte()
            w0[vi] = 1f
            w1[vi] = 0f
        }
        return QuadWeightData(b0, b1, w0, w1)
    }

    private fun readNodeMatrix(node: JSONObject): FloatArray {
        val m = FloatArray(16)
        val arr = node.optJSONArray("matrix")
        if (arr != null && arr.length() == 16) {
            for (i in 0 until 16) m[i] = arr.getDouble(i).toFloat()
            return m
        }
        Matrix.setIdentityM(m, 0)
        val t = node.optJSONArray("translation")
        if (t != null && t.length() == 3) {
            Matrix.translateM(m, 0, t.getDouble(0).toFloat(), t.getDouble(1).toFloat(), t.getDouble(2).toFloat())
        }
        val r = node.optJSONArray("rotation")
        if (r != null && r.length() == 4) {
            val qx = r.getDouble(0).toFloat(); val qy = r.getDouble(1).toFloat()
            val qz = r.getDouble(2).toFloat(); val qw = r.getDouble(3).toFloat()
            val qm = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
            val xx = qx * qx; val yy = qy * qy; val zz = qz * qz
            val xy = qx * qy; val xz = qx * qz; val yz = qy * qz
            val wx = qw * qx; val wy = qw * qy; val wz = qw * qz
            qm[0] = 1f - 2f * (yy + zz); qm[1] = 2f * (xy + wz); qm[2] = 2f * (xz - wy)
            qm[4] = 2f * (xy - wz); qm[5] = 1f - 2f * (xx + zz); qm[6] = 2f * (yz + wx)
            qm[8] = 2f * (xz + wy); qm[9] = 2f * (yz - wx); qm[10] = 1f - 2f * (xx + yy)
            val tmp = FloatArray(16)
            Matrix.multiplyMM(tmp, 0, m, 0, qm, 0)
            System.arraycopy(tmp, 0, m, 0, 16)
        }
        val s = node.optJSONArray("scale")
        if (s != null && s.length() == 3) {
            Matrix.scaleM(m, 0, s.getDouble(0).toFloat(), s.getDouble(1).toFloat(), s.getDouble(2).toFloat())
        }
        return m
    }

    private fun readFloatAccessor(data: ByteArray, binStart: Int, accessors: JSONArray, bufferViews: JSONArray, accIdx: Int, comps: Int): FloatArray? {
        val acc = accessors.optJSONObject(accIdx) ?: return null
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx < 0) return null
        val bv = bufferViews.optJSONObject(bvIdx) ?: return null
        if (acc.getInt("componentType") != 5126) return null
        val count = acc.getInt("count")
        val stride = bv.optInt("byteStride", comps * 4).coerceAtLeast(comps * 4)
        val base = binStart + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        val out = FloatArray(count * comps)
        for (i in 0 until count) {
            val p = base + i * stride
            if (p + comps * 4 > data.size) break
            for (c in 0 until comps) out[i * comps + c] = bb.getFloat(p + c * 4)
        }
        return out
    }

    private fun readJointAccessor(data: ByteArray, binStart: Int, accessors: JSONArray, bufferViews: JSONArray, accIdx: Int): IntArray? {
        val acc = accessors.optJSONObject(accIdx) ?: return null
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx < 0) return null
        val bv = bufferViews.optJSONObject(bvIdx) ?: return null
        val count = acc.getInt("count")
        val compType = acc.getInt("componentType")
        val compBytes = when (compType) { 5121 -> 1; 5123 -> 2; else -> return null }
        val stride = bv.optInt("byteStride", 4 * compBytes).coerceAtLeast(4 * compBytes)
        val base = binStart + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        val out = IntArray(count * 4)
        for (i in 0 until count) {
            val p = base + i * stride
            if (p + 4 * compBytes > data.size) break
            for (c in 0 until 4) {
                out[i * 4 + c] = if (compType == 5121) {
                    data[p + c].toInt() and 0xFF
                } else {
                    bb.getShort(p + c * 2).toInt() and 0xFFFF
                }
            }
        }
        return out
    }

    private fun readWeightAccessor(data: ByteArray, binStart: Int, accessors: JSONArray, bufferViews: JSONArray, accIdx: Int): FloatArray? {
        val acc = accessors.optJSONObject(accIdx) ?: return null
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx < 0) return null
        val bv = bufferViews.optJSONObject(bvIdx) ?: return null
        val count = acc.getInt("count")
        val compType = acc.getInt("componentType")
        val compBytes = when (compType) { 5126 -> 4; 5121 -> 1; 5123 -> 2; else -> return null }
        val stride = bv.optInt("byteStride", 4 * compBytes).coerceAtLeast(4 * compBytes)
        val base = binStart + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        val out = FloatArray(count * 4)
        for (i in 0 until count) {
            val p = base + i * stride
            if (p + 4 * compBytes > data.size) break
            for (c in 0 until 4) {
                out[i * 4 + c] = when (compType) {
                    5126 -> bb.getFloat(p + c * 4)
                    5121 -> (data[p + c].toInt() and 0xFF) / 255f
                    else -> (bb.getShort(p + c * 2).toInt() and 0xFFFF) / 65535f
                }
            }
        }
        return out
    }

    private fun readIndexAccessor(data: ByteArray, binStart: Int, accessors: JSONArray, bufferViews: JSONArray, accIdx: Int): IntArray? {
        val acc = accessors.optJSONObject(accIdx) ?: return null
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx < 0) return null
        val bv = bufferViews.optJSONObject(bvIdx) ?: return null
        val count = acc.getInt("count")
        val compType = acc.getInt("componentType")
        val base = binStart + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        val out = IntArray(count)
        when (compType) {
            5121 -> for (i in 0 until count) if (base + i < data.size) out[i] = data[base + i].toInt() and 0xFF
            5123 -> for (i in 0 until count) {
                val p = base + i * 2
                if (p + 2 <= data.size) out[i] = bb.getShort(p).toInt() and 0xFFFF
            }
            5125 -> for (i in 0 until count) {
                val p = base + i * 4
                if (p + 4 <= data.size) out[i] = bb.getInt(p)
            }
            else -> return null
        }
        return out
    }
}

/** Persistent storage for imported .glb skins, powers, scale/rig configs, and last-selected character. */
object GlbStorage {
    private const val PREFS = "custom_glb_profiles"
    private const val KEY_LIST = "profiles_json"
    private const val KEY_LAST_CHAR = "last_character"
    private const val KEY_LAST_SKIN = "last_skin_index"
    private const val KEY_LAST_GLB = "last_glb_id"

    @Volatile private var cachedProfiles: List<CustomGlbProfile>? = null

    fun peekCachedProfiles(): List<CustomGlbProfile> = cachedProfiles ?: emptyList()

    fun importFromUri(context: Context, uri: Uri, rawFileName: String?): CustomGlbProfile? {
        return try {
            val dir = File(context.filesDir, "custom_glb").apply { mkdirs() }
            val id = UUID.randomUUID().toString().take(8)
            val cleanName = (rawFileName ?: "Modelo $id")
                .substringBeforeLast('.')
                .replace('_', ' ')
                .trim()
                .ifEmpty { "Modelo $id" }
                .take(22)
            val destFile = File(dir, "$id.glb")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return null

            val parsed = GlbLoader.loadFromFile(destFile, cleanName)
            if (parsed == null) {
                destFile.delete()
                return null
            }

            val firstSub = parsed.subMeshes.firstOrNull()
            val accent = if (firstSub != null) {
                val r = (firstSub.colorR.coerceIn(0.25f, 1f) * 255).toInt()
                val g = (firstSub.colorG.coerceIn(0.25f, 1f) * 255).toInt()
                val b = (firstSub.colorB.coerceIn(0.25f, 1f) * 255).toInt()
                (0xFF000000L) or ((r.toLong() and 0xFFL) shl 16) or ((g.toLong() and 0xFFL) shl 8) or (b.toLong() and 0xFFL)
            } else 0xFF14D4A0L

            val rigCode = if (parsed.rig.mode == GlbRigMode.PARTS) "PARTS" else "AUTO"
            val profile = CustomGlbProfile(
                id = id,
                name = cleanName,
                filePath = destFile.absolutePath,
                powers = listOf(CustomPower.SUPER_JUMP, CustomPower.FLIGHT, CustomPower.SUPER_PUNCH),
                accentHex = accent,
                vertexCount = parsed.totalVertices,
                baseScale = 1.0f,
                rigMode = rigCode,
                mappedBones = parsed.rig.mappedBoneCount
            )
            val existing = loadProfiles(context, forceReload = true).toMutableList()
            existing.add(profile)
            saveProfiles(context, existing)
            profile
        } catch (t: Throwable) {
            Log.e("GlbStorage", "Import error", t)
            null
        }
    }

    fun updatePowers(context: Context, id: String, powers: List<CustomPower>): List<CustomGlbProfile> {
        val list = loadProfiles(context).map {
            if (it.id == id) it.copy(powers = powers.take(3)) else it
        }
        saveProfiles(context, list)
        return list
    }

    fun updateProfileConfig(
        context: Context,
        id: String,
        baseScale: Float? = null,
        rigMode: String? = null
    ): List<CustomGlbProfile> {
        val list = loadProfiles(context).map {
            if (it.id == id) {
                it.copy(
                    baseScale = (baseScale ?: it.baseScale).coerceIn(0.5f, 1.8f),
                    rigMode = rigMode ?: it.rigMode
                )
            } else it
        }
        saveProfiles(context, list)
        return list
    }

    /** Deletes the saved GLB record, removes its file on disk, and clears last selection if it was active. */
    fun deleteProfile(context: Context, id: String): Pair<List<CustomGlbProfile>, String?> {
        val all = loadProfiles(context)
        val removed = all.firstOrNull { it.id == id }
        removed?.let { runCatching { File(it.filePath).delete() } }
        val kept = all.filter { it.id != id }
        saveProfiles(context, kept)
        val last = loadLastSelection(context)
        if (last?.activeGlbId == id) {
            saveLastSelection(context, PlayableCharacter.SPIDER_MAN, 0, null)
        }
        return kept to removed?.filePath
    }

    fun saveLastSelection(
        context: Context,
        character: PlayableCharacter,
        skinIndex: Int,
        activeGlbId: String?
    ) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_CHAR, character.name)
            .putInt(KEY_LAST_SKIN, skinIndex)
            .putString(KEY_LAST_GLB, activeGlbId)
            .apply()
    }

    fun loadLastSelection(context: Context): SavedCharacterSelection? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val charName = prefs.getString(KEY_LAST_CHAR, null) ?: return null
        return SavedCharacterSelection(
            characterName = charName,
            skinIndex = prefs.getInt(KEY_LAST_SKIN, 0),
            activeGlbId = prefs.getString(KEY_LAST_GLB, null)
        )
    }

    fun loadProfiles(context: Context, forceReload: Boolean = false): List<CustomGlbProfile> {
        val existing = cachedProfiles
        if (existing != null && !forceReload) return existing
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LIST, null) ?: run {
            cachedProfiles = emptyList()
            return emptyList()
        }
        return try {
            val arr = JSONArray(raw)
            val out = mutableListOf<CustomGlbProfile>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val fp = o.getString("filePath")
                if (!File(fp).exists()) continue
                val pArr = o.optJSONArray("powers")
                val powers = mutableListOf<CustomPower>()
                if (pArr != null) {
                    for (k in 0 until pArr.length()) {
                        runCatching { CustomPower.valueOf(pArr.getString(k)) }.getOrNull()?.let { powers.add(it) }
                    }
                }
                while (powers.size < 3) {
                    val fallback = CustomPower.entries[powers.size % CustomPower.entries.size]
                    if (fallback !in powers) powers.add(fallback) else break
                }
                out.add(
                    CustomGlbProfile(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        filePath = fp,
                        powers = powers.take(3),
                        accentHex = o.optLong("accentHex", 0xFF14D4A0L),
                        vertexCount = o.optInt("vertexCount", 0),
                        baseScale = o.optDouble("baseScale", 1.0).toFloat().coerceIn(0.5f, 1.8f),
                        rigMode = o.optString("rigMode", "AUTO"),
                        mappedBones = o.optInt("mappedBones", 0)
                    )
                )
            }
            cachedProfiles = out
            out
        } catch (_: Throwable) {
            cachedProfiles = emptyList()
            emptyList()
        }
    }

    private fun saveProfiles(context: Context, list: List<CustomGlbProfile>) {
        cachedProfiles = list
        val arr = JSONArray()
        for (p in list) {
            val o = JSONObject()
            o.put("id", p.id)
            o.put("name", p.name)
            o.put("filePath", p.filePath)
            o.put("accentHex", p.accentHex)
            o.put("vertexCount", p.vertexCount)
            o.put("baseScale", p.baseScale.toDouble())
            o.put("rigMode", p.rigMode)
            o.put("mappedBones", p.mappedBones)
            val pa = JSONArray()
            for (pw in p.powers.take(3)) pa.put(pw.name)
            o.put("powers", pa)
            arr.put(o)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, arr.toString())
            .apply()
    }
}
