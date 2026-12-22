package com.example.game

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.opengl.GLES20
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Pure-Kotlin binary glTF 2.0 (.glb) loader & persistent profile store.
 * Zero external dependencies and zero storage permissions (uses SAF OpenDocument URIs).
 */
class GlbSubMesh(
    val vertices: FloatArray, // interleaved [px,py,pz, nx,ny,nz, u,v]
    val indices: ShortArray,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val alpha: Float,
    val textureBytes: ByteArray? = null,
    val partKind: Int = 0, // 0=body/full, 1=head, 2=leftArm, 3=rightArm, 4=leftLeg, 5=rightLeg
    val pivotX: Float = 0f,
    val pivotY: Float = 0f,
    val pivotZ: Float = 0f
)

class GlbCpuModel(
    val name: String,
    val subMeshes: List<GlbSubMesh>,
    val totalVertices: Int,
    val centerOffsetX: Float,
    val minYOffset: Float,
    val centerOffsetZ: Float,
    val scaleFactor: Float
)

class GlbGpuSubMesh(
    val mesh: GlMesh,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val alpha: Float,
    val textureId: Int,
    val partKind: Int = 0,
    val pivotX: Float = 0f,
    val pivotY: Float = 0f,
    val pivotZ: Float = 0f
) {
    fun release() {
        mesh.release()
        if (textureId != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(textureId), 0)
        }
    }
}

class GlbGpuModel(
    val subMeshes: List<GlbGpuSubMesh>
) {
    fun release() {
        for (sm in subMeshes) sm.release()
    }
}

object GlbLoader {
    private const val TAG = "GlbLoader"
    private const val GLB_MAGIC = 0x46546C67 // "glTF"
    private const val CHUNK_JSON = 0x4E4F534A // "JSON"
    private const val CHUNK_BIN = 0x004E4942  // "BIN\0"
    private const val MAX_VERTS_PER_SUBMESH = 60000

    fun loadFromFile(file: File, displayName: String = file.nameWithoutExtension): GlbCpuModel? {
        return try {
            val bytes = FileInputStream(file).use { it.readBytes() }
            parseGlb(bytes, displayName)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to read GLB file: ${file.absolutePath}", t)
            null
        }
    }

    fun uploadToGpu(cpu: GlbCpuModel): GlbGpuModel {
        val gpuSubs = ArrayList<GlbGpuSubMesh>(cpu.subMeshes.size)
        for (sm in cpu.subMeshes) {
            val glMesh = GlMesh(sm.vertices, sm.indices)
            var texId = 0
            if (sm.textureBytes != null && sm.textureBytes.isNotEmpty()) {
                try {
                    val bmp = BitmapFactory.decodeByteArray(sm.textureBytes, 0, sm.textureBytes.size)
                    if (bmp != null) {
                        texId = ProceduralTextures.loadTexture(bmp, repeat = true)
                    }
                } catch (_: Throwable) {
                    texId = 0
                }
            }
            gpuSubs.add(GlbGpuSubMesh(glMesh, sm.colorR, sm.colorG, sm.colorB, sm.alpha, texId, sm.partKind, sm.pivotX, sm.pivotY, sm.pivotZ))
        }
        return GlbGpuModel(gpuSubs)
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
        if (jsonText == null || binLen <= 0) {
            Log.e(TAG, "Missing JSON or BIN chunk in GLB")
            return null
        }

        val root = JSONObject(jsonText)
        val accessors = root.optJSONArray("accessors") ?: return null
        val bufferViews = root.optJSONArray("bufferViews") ?: return null
        val meshes = root.optJSONArray("meshes") ?: return null
        val materials = root.optJSONArray("materials")
        val textures = root.optJSONArray("textures")
        val images = root.optJSONArray("images")
        val nodes = root.optJSONArray("nodes")

        // Pre-compute world matrices for mesh nodes (supports flat or nested glTF hierarchies)
        val nodeTransforms = mutableMapOf<Int, FloatArray>()
        if (nodes != null) {
            val childSet = mutableSetOf<Int>()
            for (i in 0 until nodes.length()) {
                val children = nodes.getJSONObject(i).optJSONArray("children") ?: continue
                for (k in 0 until children.length()) childSet.add(children.getInt(k))
            }
            fun visit(nodeIdx: Int, parentMat: FloatArray) {
                val node = nodes.getJSONObject(nodeIdx)
                val local = readNodeMatrix(node)
                val world = FloatArray(16)
                android.opengl.Matrix.multiplyMM(world, 0, parentMat, 0, local, 0)
                if (node.has("mesh")) {
                    val mIdx = node.getInt("mesh")
                    if (!nodeTransforms.containsKey(mIdx)) {
                        nodeTransforms[mIdx] = world
                    }
                }
                val children = node.optJSONArray("children") ?: return
                for (k in 0 until children.length()) {
                    visit(children.getInt(k), world)
                }
            }
            val identity = FloatArray(16)
            android.opengl.Matrix.setIdentityM(identity, 0)
            for (i in 0 until nodes.length()) {
                if (i !in childSet) visit(i, identity)
            }
        }

        val rawSubs = mutableListOf<GlbSubMesh>()
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        var totalVerts = 0

        val identity = FloatArray(16).also { android.opengl.Matrix.setIdentityM(it, 0) }
        val tmpPos = FloatArray(4)
        val tmpOut = FloatArray(4)

        for (mIdx in 0 until meshes.length()) {
            val meshObj = meshes.getJSONObject(mIdx)
            val prims = meshObj.optJSONArray("primitives") ?: continue
            val mat4 = nodeTransforms[mIdx] ?: identity

            for (pIdx in 0 until prims.length()) {
                val prim = prims.getJSONObject(pIdx)
                val mode = prim.optInt("mode", 4)
                if (mode != 4) continue // only TRIANGLES
                val attrs = prim.optJSONObject("attributes") ?: continue
                if (!attrs.has("POSITION")) continue

                val posAccIdx = attrs.getInt("POSITION")
                val positions = readFloatAccessor(data, binStart, accessors, bufferViews, posAccIdx, 3) ?: continue
                val vertCount = positions.size / 3
                if (vertCount < 3) continue

                val normals = if (attrs.has("NORMAL")) {
                    readFloatAccessor(data, binStart, accessors, bufferViews, attrs.getInt("NORMAL"), 3)
                } else null
                val uvs = if (attrs.has("TEXCOORD_0")) {
                    readFloatAccessor(data, binStart, accessors, bufferViews, attrs.getInt("TEXCOORD_0"), 2)
                } else null

                val rawIndices = if (prim.has("indices")) {
                    readIndexAccessor(data, binStart, accessors, bufferViews, prim.getInt("indices"))
                } else {
                    IntArray(vertCount) { it }
                } ?: continue

                // Read material PBR baseColorFactor & embedded image bytes
                var cr = 0.88f; var cg = 0.88f; var cb = 0.90f; var ca = 1.0f
                var texBytes: ByteArray? = null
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
                            val imgObj = images.getJSONObject(imgIdx)
                            if (imgObj.has("bufferView")) {
                                val bv = bufferViews.getJSONObject(imgObj.getInt("bufferView"))
                                val bvOff = binStart + bv.optInt("byteOffset", 0)
                                val bvLen = bv.getInt("byteLength")
                                if (bvOff >= 0 && bvOff + bvLen <= data.size) {
                                    texBytes = data.copyOfRange(bvOff, bvOff + bvLen)
                                }
                            }
                        }
                    }
                }

                // Flatten triangles cleanly (also handles >65k vertex meshes safely by chunking!)
                val triCount = rawIndices.size / 3
                val outVerts = ArrayList<Float>()
                val outInds = ArrayList<Short>()
                val remap = HashMap<Int, Short>()

                fun flushChunk() {
                    if (outInds.isNotEmpty()) {
                        rawSubs.add(GlbSubMesh(outVerts.toFloatArray(), outInds.toShortArray(), cr, cg, cb, ca, texBytes))
                        totalVerts += outVerts.size / 8
                    }
                    outVerts.clear()
                    outInds.clear()
                    remap.clear()
                }

                for (t in 0 until triCount) {
                    val i0 = rawIndices[t * 3]
                    val i1 = rawIndices[t * 3 + 1]
                    val i2 = rawIndices[t * 3 + 2]
                    if (i0 < 0 || i1 < 0 || i2 < 0 || i0 >= vertCount || i1 >= vertCount || i2 >= vertCount) continue
                    if (remap.size > MAX_VERTS_PER_SUBMESH - 3) flushChunk()

                    val tri = intArrayOf(i0, i1, i2)
                    var fnx = 0f; var fny = 1f; var fnz = 0f
                    if (normals == null) {
                        val ax = positions[i1 * 3] - positions[i0 * 3]
                        val ay = positions[i1 * 3 + 1] - positions[i0 * 3 + 1]
                        val az = positions[i1 * 3 + 2] - positions[i0 * 3 + 2]
                        val bx = positions[i2 * 3] - positions[i0 * 3]
                        val by = positions[i2 * 3 + 1] - positions[i0 * 3 + 1]
                        val bz = positions[i2 * 3 + 2] - positions[i0 * 3 + 2]
                        fnx = ay * bz - az * by
                        fny = az * bx - ax * bz
                        fnz = ax * by - ay * bx
                        val len = sqrt(fnx * fnx + fny * fny + fnz * fnz).coerceAtLeast(0.0001f)
                        fnx /= len; fny /= len; fnz /= len
                    }

                    for (srcIdx in tri) {
                        val existing = remap[srcIdx]
                        if (existing != null) {
                            outInds.add(existing)
                        } else {
                            tmpPos[0] = positions[srcIdx * 3]
                            tmpPos[1] = positions[srcIdx * 3 + 1]
                            tmpPos[2] = positions[srcIdx * 3 + 2]
                            tmpPos[3] = 1f
                            android.opengl.Matrix.multiplyMV(tmpOut, 0, mat4, 0, tmpPos, 0)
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
                            remap[srcIdx] = newIdx
                            outInds.add(newIdx)
                        }
                    }
                }
                flushChunk()
            }
        }

        if (rawSubs.isEmpty()) return null
        val spanY = (maxY - minY).coerceAtLeast(0.001f)
        val spanXZ = max(maxX - minX, maxZ - minZ).coerceAtLeast(0.001f)
        val normScale = min(1.95f / spanY, 2.2f / spanXZ).coerceIn(0.002f, 250f)
        val cx = (minX + maxX) * 0.5f
        val cz = (minZ + maxZ) * 0.5f

        // Bake normalization transform directly into vertices and classify articulated parts safely!
        val allowPartAnim = rawSubs.size >= 3
        val normalizedSubs = rawSubs.map { sm ->
            val v = sm.vertices
            var sMinX = Float.MAX_VALUE; var sMaxX = -Float.MAX_VALUE
            var sMinY = Float.MAX_VALUE; var sMaxY = -Float.MAX_VALUE
            var sMinZ = Float.MAX_VALUE; var sMaxZ = -Float.MAX_VALUE
            var i = 0
            while (i < v.size) {
                val nx = (v[i] - cx) * normScale
                val ny = (v[i + 1] - minY) * normScale
                val nz = (v[i + 2] - cz) * normScale
                v[i] = nx; v[i + 1] = ny; v[i + 2] = nz
                if (nx < sMinX) sMinX = nx; if (nx > sMaxX) sMaxX = nx
                if (ny < sMinY) sMinY = ny; if (ny > sMaxY) sMaxY = ny
                if (nz < sMinZ) sMinZ = nz; if (nz > sMaxZ) sMaxZ = nz
                i += 8
            }
            val partH = sMaxY - sMinY
            val partCx = (sMinX + sMaxX) * 0.5f
            val partCy = (sMinY + sMaxY) * 0.5f
            val partCz = (sMinZ + sMaxZ) * 0.5f
            val isFullBody = partH > 1.35f
            var pKind = 0
            var pvX = partCx; var pvY = partCy; var pvZ = partCz
            if (allowPartAnim && !isFullBody) {
                when {
                    partCy > 1.36f && abs(partCx) < 0.28f -> { pKind = 1; pvY = sMinY } // Head pivots at neck
                    partCy < 0.90f && sMaxY < 1.05f && partCx < -0.06f -> { pKind = 4; pvY = sMaxY } // Left leg pivots at hip
                    partCy < 0.90f && sMaxY < 1.05f && partCx > 0.06f -> { pKind = 5; pvY = sMaxY }  // Right leg pivots at hip
                    partCy in 0.72f..1.48f && partCx < -0.24f -> { pKind = 2; pvX = sMaxX; pvY = sMaxY - 0.1f } // Left arm pivots at shoulder
                    partCy in 0.72f..1.48f && partCx > 0.24f -> { pKind = 3; pvX = sMinX; pvY = sMaxY - 0.1f }  // Right arm pivots at shoulder
                }
            }
            GlbSubMesh(v, sm.indices, sm.colorR, sm.colorG, sm.colorB, sm.alpha, sm.textureBytes, pKind, pvX, pvY, pvZ)
        }

        return GlbCpuModel(
            name = displayName,
            subMeshes = normalizedSubs,
            totalVertices = totalVerts,
            centerOffsetX = cx,
            minYOffset = minY,
            centerOffsetZ = cz,
            scaleFactor = normScale
        )
    }

    private fun readNodeMatrix(node: JSONObject): FloatArray {
        val m = FloatArray(16)
        val arr = node.optJSONArray("matrix")
        if (arr != null && arr.length() == 16) {
            for (i in 0 until 16) m[i] = arr.getDouble(i).toFloat()
            return m
        }
        android.opengl.Matrix.setIdentityM(m, 0)
        val t = node.optJSONArray("translation")
        if (t != null && t.length() == 3) {
            android.opengl.Matrix.translateM(m, 0, t.getDouble(0).toFloat(), t.getDouble(1).toFloat(), t.getDouble(2).toFloat())
        }
        val r = node.optJSONArray("rotation")
        if (r != null && r.length() == 4) {
            val qx = r.getDouble(0).toFloat()
            val qy = r.getDouble(1).toFloat()
            val qz = r.getDouble(2).toFloat()
            val qw = r.getDouble(3).toFloat()
            val qm = FloatArray(16)
            android.opengl.Matrix.setIdentityM(qm, 0)
            val xx = qx * qx; val yy = qy * qy; val zz = qz * qz
            val xy = qx * qy; val xz = qx * qz; val yz = qy * qz
            val wx = qw * qx; val wy = qw * qy; val wz = qw * qz
            qm[0] = 1f - 2f * (yy + zz); qm[1] = 2f * (xy + wz); qm[2] = 2f * (xz - wy)
            qm[4] = 2f * (xy - wz); qm[5] = 1f - 2f * (xx + zz); qm[6] = 2f * (yz + wx)
            qm[8] = 2f * (xz + wy); qm[9] = 2f * (yz - wx); qm[10] = 1f - 2f * (xx + yy)
            val tmp = FloatArray(16)
            android.opengl.Matrix.multiplyMM(tmp, 0, m, 0, qm, 0)
            System.arraycopy(tmp, 0, m, 0, 16)
        }
        val s = node.optJSONArray("scale")
        if (s != null && s.length() == 3) {
            android.opengl.Matrix.scaleM(m, 0, s.getDouble(0).toFloat(), s.getDouble(1).toFloat(), s.getDouble(2).toFloat())
        }
        return m
    }

    private fun readFloatAccessor(
        data: ByteArray,
        binStart: Int,
        accessors: JSONArray,
        bufferViews: JSONArray,
        accIdx: Int,
        comps: Int
    ): FloatArray? {
        val acc = accessors.optJSONObject(accIdx) ?: return null
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx < 0) return null
        val bv = bufferViews.optJSONObject(bvIdx) ?: return null
        val count = acc.getInt("count")
        val compType = acc.getInt("componentType")
        if (compType != 5126) return null // FLOAT
        val stride = bv.optInt("byteStride", comps * 4).coerceAtLeast(comps * 4)
        val base = binStart + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        val out = FloatArray(count * comps)
        for (i in 0 until count) {
            val p = base + i * stride
            if (p + comps * 4 > data.size) break
            for (c in 0 until comps) {
                out[i * comps + c] = bb.getFloat(p + c * 4)
            }
        }
        return out
    }

    private fun readIndexAccessor(
        data: ByteArray,
        binStart: Int,
        accessors: JSONArray,
        bufferViews: JSONArray,
        accIdx: Int
    ): IntArray? {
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
            5121 -> { // UNSIGNED_BYTE
                for (i in 0 until count) {
                    if (base + i >= data.size) break
                    out[i] = data[base + i].toInt() and 0xFF
                }
            }
            5123 -> { // UNSIGNED_SHORT
                for (i in 0 until count) {
                    val p = base + i * 2
                    if (p + 2 > data.size) break
                    out[i] = bb.getShort(p).toInt() and 0xFFFF
                }
            }
            5125 -> { // UNSIGNED_INT
                for (i in 0 until count) {
                    val p = base + i * 4
                    if (p + 4 > data.size) break
                    out[i] = bb.getInt(p)
                }
            }
            else -> return null
        }
        return out
    }
}

/** Handles zero-permission SAF import copying into app filesDir and persisting custom hero profiles */
object GlbStorage {
    private const val PREFS = "custom_glb_profiles"
    private const val KEY_LIST = "profiles_json"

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

            // Pick a vibrant accent color from the mesh material or default emerald
            val firstSub = parsed.subMeshes.firstOrNull()
            val accent = if (firstSub != null) {
                val r = (firstSub.colorR.coerceIn(0.25f, 1f) * 255).toInt()
                val g = (firstSub.colorG.coerceIn(0.25f, 1f) * 255).toInt()
                val b = (firstSub.colorB.coerceIn(0.25f, 1f) * 255).toInt()
                (0xFF000000L) or ((r.toLong() and 0xFFL) shl 16) or ((g.toLong() and 0xFFL) shl 8) or (b.toLong() and 0xFFL)
            } else 0xFF14D4A0L

            val profile = CustomGlbProfile(
                id = id,
                name = cleanName,
                filePath = destFile.absolutePath,
                powers = listOf(CustomPower.SUPER_JUMP, CustomPower.FLIGHT, CustomPower.SUPER_PUNCH),
                accentHex = accent,
                vertexCount = parsed.totalVertices
            )
            val existing = loadProfiles(context).toMutableList()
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

    fun deleteProfile(context: Context, id: String): List<CustomGlbProfile> {
        val all = loadProfiles(context)
        all.firstOrNull { it.id == id }?.let { File(it.filePath).delete() }
        val kept = all.filter { it.id != id }
        saveProfiles(context, kept)
        return kept
    }

    fun loadProfiles(context: Context): List<CustomGlbProfile> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LIST, null) ?: return emptyList()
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
                        vertexCount = o.optInt("vertexCount", 0)
                    )
                )
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun saveProfiles(context: Context, list: List<CustomGlbProfile>) {
        val arr = JSONArray()
        for (p in list) {
            val o = JSONObject()
            o.put("id", p.id)
            o.put("name", p.name)
            o.put("filePath", p.filePath)
            o.put("accentHex", p.accentHex)
            o.put("vertexCount", p.vertexCount)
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
