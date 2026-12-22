package com.example.game

import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Full-body humanoid anatomical bone roles used for automatic glTF skeleton retargeting,
 * safe multi-part fallback, and procedural full-body skinning on unrigged .glb imports.
 */
enum class GlbBoneRole(val parent: Int, val defaultX: Float, val defaultY: Float, val defaultZ: Float) {
    ROOT_HIPS(-1, 0f, 0.96f, 0f),
    SPINE_TORSO(0, 0f, 1.12f, 0f),
    CHEST(1, 0f, 1.36f, 0f),
    NECK(2, 0f, 1.56f, 0f),
    HEAD(3, 0f, 1.66f, 0f),
    LEFT_UPPER_ARM(2, -0.27f, 1.46f, 0f),
    LEFT_FOREARM(5, -0.44f, 1.18f, 0f),
    RIGHT_UPPER_ARM(2, 0.27f, 1.46f, 0f),
    RIGHT_FOREARM(7, 0.44f, 1.18f, 0f),
    LEFT_THIGH(0, -0.14f, 0.94f, 0f),
    LEFT_SHIN(9, -0.15f, 0.52f, 0f),
    LEFT_FOOT(10, -0.15f, 0.12f, 0.04f),
    RIGHT_THIGH(0, 0.14f, 0.94f, 0f),
    RIGHT_SHIN(12, 0.15f, 0.52f, 0f),
    RIGHT_FOOT(13, 0.15f, 0.12f, 0.04f);

    companion object {
        const val COUNT = 15
        val ALL: Array<GlbBoneRole> = values()
    }
}

enum class GlbRigMode(val code: String, val label: String) {
    SKINNED("SKINNED", "Esqueleto GLB"),
    AUTO_SKINNED("AUTO_SKINNED", "Auto-Rig Completo"),
    PARTS("PARTS", "Partes / Pivotes");

    companion object {
        fun fromCode(code: String?): GlbRigMode = when (code) {
            "SKINNED" -> SKINNED
            "PARTS" -> PARTS
            else -> AUTO_SKINNED
        }
    }
}

/** Normalized rest-pose pivots for all 15 humanoid bone roles. */
class GlbHumanoidRig(
    val mode: GlbRigMode,
    val mappedBoneCount: Int,
    val pivotX: FloatArray = FloatArray(GlbBoneRole.COUNT) { GlbBoneRole.ALL[it].defaultX },
    val pivotY: FloatArray = FloatArray(GlbBoneRole.COUNT) { GlbBoneRole.ALL[it].defaultY },
    val pivotZ: FloatArray = FloatArray(GlbBoneRole.COUNT) { GlbBoneRole.ALL[it].defaultZ },
    val rolePresent: BooleanArray = BooleanArray(GlbBoneRole.COUNT) { true }
)

/**
 * Automatic bone-name & spatial retargeting mapper supporting Mixamo, Unity Humanoid,
 * Unreal Mannequin, Blender Rigify, VRoid/MMD, ValveBiped, Spanish rigs, and arbitrary names.
 */
object GlbBoneMapper {

    fun mapNameToRole(rawName: String?): GlbBoneRole? {
        if (rawName.isNullOrBlank()) return null
        val n = rawName.lowercase(Locale.ROOT)
            .replace("mixamorig:", "")
            .replace("mixamorig", "")
            .replace("bip01_", "")
            .replace("bip001_", "")
            .replace("j_bip_", "")
            .replace("valvebiped_", "")
            .replace("def_", "")
            .replace("org_", "")
            .replace("mch_", "")
            .replace("armature|", "")
            .replace("character1_", "")
            .replace(":", "_")
            .replace(".", "_")
            .replace("-", "_")
            .replace(" ", "_")

        val isLeft = n.contains("left") || n.contains("_l_") || n.endsWith("_l") ||
            n.startsWith("l_") || n.contains("izq") || n.contains("left_") || n.contains("clavicle_l")
        val isRight = n.contains("right") || n.contains("_r_") || n.endsWith("_r") ||
            n.startsWith("r_") || n.contains("der") || n.contains("right_") || n.contains("clavicle_r")

        // Head & Neck
        if (n.contains("head") || n.contains("cabeza") || n.contains("skull") || n.contains("craneo")) {
            return if (n.contains("end") || n.contains("top")) null else GlbBoneRole.HEAD
        }
        if (n.contains("neck") || n.contains("cuello")) return GlbBoneRole.NECK

        // Arms & Hands
        if (n.contains("forearm") || n.contains("lowerarm") || n.contains("lower_arm") ||
            n.contains("elbow") || n.contains("antebrazo") || n.contains("wrist") || n.contains("hand") || n.contains("mano")
        ) {
            return when {
                isLeft -> GlbBoneRole.LEFT_FOREARM
                isRight -> GlbBoneRole.RIGHT_FOREARM
                else -> null
            }
        }
        if (n.contains("upperarm") || n.contains("upper_arm") || n.contains("arm") ||
            n.contains("shoulder") || n.contains("hombro") || n.contains("brazo") || n.contains("bicep")
        ) {
            return when {
                isLeft -> GlbBoneRole.LEFT_UPPER_ARM
                isRight -> GlbBoneRole.RIGHT_UPPER_ARM
                else -> null
            }
        }

        // Legs & Feet
        if (n.contains("foot") || n.contains("ankle") || n.contains("toe") || n.contains("pie") || n.contains("tobillo")) {
            return when {
                isLeft -> GlbBoneRole.LEFT_FOOT
                isRight -> GlbBoneRole.RIGHT_FOOT
                else -> null
            }
        }
        if (n.contains("calf") || n.contains("shin") || n.contains("lowerleg") || n.contains("lower_leg") ||
            n.contains("knee") || n.contains("pantorrilla") || n.contains("rodilla") || (n.contains("leg") && !n.contains("upleg") && !n.contains("upperleg") && !n.contains("upper_leg"))
        ) {
            return when {
                isLeft -> GlbBoneRole.LEFT_SHIN
                isRight -> GlbBoneRole.RIGHT_SHIN
                else -> null
            }
        }
        if (n.contains("thigh") || n.contains("upleg") || n.contains("upperleg") || n.contains("upper_leg") ||
            n.contains("muslo") || (n.contains("hip") && (isLeft || isRight))
        ) {
            return when {
                isLeft -> GlbBoneRole.LEFT_THIGH
                isRight -> GlbBoneRole.RIGHT_THIGH
                else -> null
            }
        }

        // Core: Hips / Spine / Chest
        if (n.contains("chest") || n.contains("upperchest") || n.contains("upper_chest") ||
            n.contains("pecho") || n.contains("torax") || n.contains("rib") || n.contains("spine2") || n.contains("spine_2") || n.contains("spine3") || n.contains("spine_3")
        ) {
            return GlbBoneRole.CHEST
        }
        if (n.contains("spine") || n.contains("torso") || n.contains("waist") ||
            n.contains("abdomen") || n.contains("cintura") || n.contains("espalda") || n.contains("body") || n.contains("tronco")
        ) {
            return GlbBoneRole.SPINE_TORSO
        }
        if (n.contains("hip") || n.contains("pelvis") || n.contains("cadera") || n.contains("root") || n.contains("cog")) {
            return GlbBoneRole.ROOT_HIPS
        }
        return null
    }

    /** Spatial fallback mapper when bone names are non-descriptive (e.g. Bone_01, Joint_7). */
    fun mapPositionToRole(x: Float, y: Float, z: Float, height: Float, halfWidth: Float): GlbBoneRole {
        val hy = (y / height.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
        val lx = x / halfWidth.coerceAtLeast(0.15f)
        return when {
            hy > 0.82f && abs(lx) < 0.42f -> GlbBoneRole.HEAD
            hy > 0.76f && abs(lx) < 0.34f -> GlbBoneRole.NECK
            hy in 0.46f..0.82f && lx < -0.52f -> if (hy < 0.62f) GlbBoneRole.LEFT_FOREARM else GlbBoneRole.LEFT_UPPER_ARM
            hy in 0.46f..0.82f && lx > 0.52f -> if (hy < 0.62f) GlbBoneRole.RIGHT_FOREARM else GlbBoneRole.RIGHT_UPPER_ARM
            hy < 0.12f -> if (lx < 0f) GlbBoneRole.LEFT_FOOT else GlbBoneRole.RIGHT_FOOT
            hy < 0.31f -> if (lx < 0f) GlbBoneRole.LEFT_SHIN else GlbBoneRole.RIGHT_SHIN
            hy < 0.50f -> if (lx < 0f) GlbBoneRole.LEFT_THIGH else GlbBoneRole.RIGHT_THIGH
            hy > 0.64f -> GlbBoneRole.CHEST
            hy > 0.52f -> GlbBoneRole.SPINE_TORSO
            else -> GlbBoneRole.ROOT_HIPS
        }
    }

    /** Map a full list of bone nodes (name + normalized world pivot) into our 15 humanoid roles and build rig pivots. */
    fun buildRigFromJoints(
        names: Array<String?>,
        jointX: FloatArray,
        jointY: FloatArray,
        jointZ: FloatArray,
        height: Float,
        halfWidth: Float
    ): Pair<IntArray, GlbHumanoidRig> {
        val mapping = IntArray(names.size)
        val accX = FloatArray(GlbBoneRole.COUNT)
        val accY = FloatArray(GlbBoneRole.COUNT)
        val accZ = FloatArray(GlbBoneRole.COUNT)
        val accCnt = IntArray(GlbBoneRole.COUNT)
        var byNameHits = 0

        for (i in names.indices) {
            val byName = mapNameToRole(names[i])
            val role = byName ?: mapPositionToRole(jointX[i], jointY[i], jointZ[i], height, halfWidth)
            if (byName != null) byNameHits++
            val ri = role.ordinal
            mapping[i] = ri
            accX[ri] += jointX[i]
            accY[ri] += jointY[i]
            accZ[ri] += jointZ[i]
            accCnt[ri]++
        }

        val pX = FloatArray(GlbBoneRole.COUNT) { GlbBoneRole.ALL[it].defaultX }
        val pY = FloatArray(GlbBoneRole.COUNT) { GlbBoneRole.ALL[it].defaultY }
        val pZ = FloatArray(GlbBoneRole.COUNT) { GlbBoneRole.ALL[it].defaultZ }
        val present = BooleanArray(GlbBoneRole.COUNT)
        var distinct = 0
        for (r in 0 until GlbBoneRole.COUNT) {
            if (accCnt[r] > 0) {
                pX[r] = accX[r] / accCnt[r]
                pY[r] = accY[r] / accCnt[r]
                pZ[r] = accZ[r] / accCnt[r]
                present[r] = true
                distinct++
            }
        }
        // Keep left/right hip/knee symmetry sensible if a model had unusual root offset
        val safeMapped = max(distinct, if (byNameHits > 0) min(GlbBoneRole.COUNT, byNameHits) else distinct)
        return mapping to GlbHumanoidRig(
            mode = GlbRigMode.SKINNED,
            mappedBoneCount = safeMapped,
            pivotX = pX,
            pivotY = pY,
            pivotZ = pZ,
            rolePresent = present
        )
    }
}

/**
 * Generates smooth 2-bone anatomical weights across ALL 15 humanoid roles for unrigged GLB meshes,
 * so even static single-mesh imports animate torso, hips, head, arms, forearms, legs, and feet smoothly!
 */
object GlbAutoRigger {

    fun buildAutoRig(verts: FloatArray): GlbHumanoidRig {
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        var i = 0
        while (i < verts.size) {
            val x = verts[i]; val y = verts[i + 1]; val z = verts[i + 2]
            if (x < minX) minX = x; if (x > maxX) maxX = x
            if (y < minY) minY = y; if (y > maxY) maxY = y
            if (z < minZ) minZ = z; if (z > maxZ) maxZ = z
            i += 8
        }
        val h = (maxY - minY).coerceAtLeast(0.4f)
        val halfW = (max(abs(minX), abs(maxX))).coerceAtLeast(0.28f)
        val armX = (halfW * 0.56f).coerceIn(0.20f, 0.52f)
        val foreX = (halfW * 0.80f).coerceIn(0.28f, 0.72f)
        val legX = (halfW * 0.28f).coerceIn(0.10f, 0.24f)

        val pX = floatArrayOf(
            0f,      0f,      0f,      0f,      0f,
            -armX,   -foreX,  armX,    foreX,
            -legX,   -legX,   -legX,   legX,    legX,    legX
        )
        val pY = floatArrayOf(
            minY + h * 0.48f, minY + h * 0.57f, minY + h * 0.71f, minY + h * 0.81f, minY + h * 0.86f,
            minY + h * 0.75f, minY + h * 0.61f, minY + h * 0.75f, minY + h * 0.61f,
            minY + h * 0.47f, minY + h * 0.26f, minY + h * 0.06f,
            minY + h * 0.47f, minY + h * 0.26f, minY + h * 0.06f
        )
        val pZ = FloatArray(GlbBoneRole.COUNT) { if (it == GlbBoneRole.LEFT_FOOT.ordinal || it == GlbBoneRole.RIGHT_FOOT.ordinal) 0.04f else 0f }
        return GlbHumanoidRig(
            mode = GlbRigMode.AUTO_SKINNED,
            mappedBoneCount = GlbBoneRole.COUNT,
            pivotX = pX,
            pivotY = pY,
            pivotZ = pZ
        )
    }

    /** Compute safe, tear-free 2-bone indices and normalized weights for fused single-shell meshes. */
    fun assignWeights(
        verts: FloatArray,
        rig: GlbHumanoidRig
    ): QuadWeightData {
        val vCount = verts.size / 8
        val b0 = ByteArray(vCount)
        val b1 = ByteArray(vCount)
        val w0 = FloatArray(vCount)
        val w1 = FloatArray(vCount)

        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var maxAbsX = 0.01f
        var p = 0
        while (p < verts.size) {
            val ax = abs(verts[p])
            val y = verts[p + 1]
            if (ax > maxAbsX) maxAbsX = ax
            if (y < minY) minY = y
            if (y > maxY) maxY = y
            p += 8
        }
        val h = (maxY - minY).coerceAtLeast(0.5f)
        // Use conservative inner torso width so wide hands/fists stay cleanly on the arm bone!
        val torsoHalfW = (maxAbsX * 0.42f).coerceIn(0.18f, 0.42f)
        val armInnerX = (torsoHalfW * 0.88f).coerceAtLeast(0.16f)

        for (vi in 0 until vCount) {
            val x = verts[vi * 8]
            val y = verts[vi * 8 + 1]
            val hy = ((y - minY) / h).coerceIn(0f, 1f)
            val ax = abs(x)
            val isLeft = x < 0f

            var rA = GlbBoneRole.SPINE_TORSO.ordinal
            var rB = GlbBoneRole.CHEST.ordinal
            var t = 0f

            when {
                // Arms & hands: extend down to hy >= 0.24 so low-hanging fists/hands NEVER weld to legs!
                hy >= 0.24f && hy <= 0.86f && ax > armInnerX -> {
                    val upper = if (isLeft) GlbBoneRole.LEFT_UPPER_ARM.ordinal else GlbBoneRole.RIGHT_UPPER_ARM.ordinal
                    val lower = if (isLeft) GlbBoneRole.LEFT_FOREARM.ordinal else GlbBoneRole.RIGHT_FOREARM.ordinal
                    val elbowY = minY + h * 0.56f
                    val shoulderBlend = ((ax - armInnerX) / 0.14f).coerceIn(0f, 1f)
                    if (shoulderBlend < 1f && hy > 0.58f) {
                        rA = GlbBoneRole.CHEST.ordinal
                        rB = upper
                        t = shoulderBlend
                    } else if (y < elbowY) {
                        rA = upper
                        rB = lower
                        t = ((elbowY - y) / (h * 0.14f)).coerceIn(0f, 1f)
                    } else {
                        rA = upper
                        rB = GlbBoneRole.CHEST.ordinal
                        t = 0f
                    }
                }
                // Head & Neck
                hy >= 0.76f -> {
                    rA = GlbBoneRole.CHEST.ordinal
                    rB = GlbBoneRole.HEAD.ordinal
                    t = ((hy - 0.76f) / 0.08f).coerceIn(0f, 1f)
                }
                // Upper torso / Chest
                hy >= 0.55f -> {
                    rA = GlbBoneRole.SPINE_TORSO.ordinal
                    rB = GlbBoneRole.CHEST.ordinal
                    t = ((hy - 0.55f) / 0.12f).coerceIn(0f, 1f)
                }
                // Waist / Pelvis
                hy >= 0.44f -> {
                    rA = GlbBoneRole.ROOT_HIPS.ordinal
                    rB = GlbBoneRole.SPINE_TORSO.ordinal
                    t = ((hy - 0.44f) / 0.10f).coerceIn(0f, 1f)
                }
                // Legs & Feet (strictly inside torso width below waist!)
                else -> {
                    val thigh = if (isLeft) GlbBoneRole.LEFT_THIGH.ordinal else GlbBoneRole.RIGHT_THIGH.ordinal
                    val shin = if (isLeft) GlbBoneRole.LEFT_SHIN.ordinal else GlbBoneRole.RIGHT_SHIN.ordinal
                    val foot = if (isLeft) GlbBoneRole.LEFT_FOOT.ordinal else GlbBoneRole.RIGHT_FOOT.ordinal
                    val kneeY = minY + h * 0.24f
                    val ankleY = minY + h * 0.08f
                    when {
                        y < ankleY -> {
                            rA = shin
                            rB = foot
                            t = ((ankleY - y) / (h * 0.05f)).coerceIn(0f, 1f)
                        }
                        y < kneeY -> {
                            rA = thigh
                            rB = shin
                            t = ((kneeY - y) / (h * 0.08f)).coerceIn(0f, 1f)
                        }
                        else -> {
                            // Keep inner seam anchored softly near hips so legs don't rip apart
                            val legBlend = ((ax - 0.02f) / 0.07f).coerceIn(0f, 1f)
                            rA = GlbBoneRole.ROOT_HIPS.ordinal
                            rB = thigh
                            t = legBlend * ((0.44f - hy) / 0.08f).coerceIn(0.4f, 1f)
                        }
                    }
                }
            }

            val st = t * t * (3f - 2f * t)
            b0[vi] = rA.toByte()
            b1[vi] = rB.toByte()
            w0[vi] = 1f - st
            w1[vi] = st
        }
        return QuadWeightData(b0, b1, w0, w1)
    }
}

class QuadWeightData(
    val bone0: ByteArray,
    val bone1: ByteArray,
    val weight0: FloatArray,
    val weight1: FloatArray
)

/**
 * Zero-allocation full-body hierarchical animation solver for all 15 humanoid bone roles.
 * Produces smooth organic poses for: idle, walk, run, jump, fall, attack/combo, flight, swing & swim.
 */
class GlbAnimator {
    // Preallocated bone matrix arrays (15 bones x 16 floats) — zero GC churn per frame!
    private val localMat = FloatArray(GlbBoneRole.COUNT * 16)
    val skinMat = FloatArray(GlbBoneRole.COUNT * 16)
    // Target angles (instant state pose) + smoothed angles (fluid damped transitions!)
    private val rotX = FloatArray(GlbBoneRole.COUNT)
    private val rotY = FloatArray(GlbBoneRole.COUNT)
    private val rotZ = FloatArray(GlbBoneRole.COUNT)
    private val tRotX = FloatArray(GlbBoneRole.COUNT)
    private val tRotY = FloatArray(GlbBoneRole.COUNT)
    private val tRotZ = FloatArray(GlbBoneRole.COUNT)
    private val tmpM = FloatArray(16)
    private val tmpP = FloatArray(16)
    private var rootOffsetY = 0f
    private var rootOffsetZ = 0f
    private var tRootOffsetY = 0f
    private var tRootOffsetZ = 0f

    // Throttle CPU skinning refreshes cleanly (~45Hz max) unless state flips
    private var lastUpdateTime = -1f
    private var lastSolveTime = -1f
    private var lastStateHash = 0

    fun shouldUpdate(timeSeconds: Float, moveAmt: Float, isAirborne: Boolean, isSwimming: Boolean, isAttacking: Boolean, isSwinging: Boolean): Boolean {
        val stateHash = (if (isAirborne) 1 else 0) or
            (if (isSwimming) 2 else 0) or
            (if (isAttacking) 4 else 0) or
            (if (isSwinging) 8 else 0) or
            ((moveAmt * 4f).toInt() shl 4)
        if (lastUpdateTime < 0f || stateHash != lastStateHash) {
            lastUpdateTime = timeSeconds
            lastStateHash = stateHash
            return true
        }
        val dt = timeSeconds - lastUpdateTime
        if (dt >= 0.020f || dt < 0f) {
            lastUpdateTime = timeSeconds
            return true
        }
        return false
    }

    fun resetThrottle() {
        lastUpdateTime = -1f
        lastSolveTime = -1f
        lastStateHash = 0
        for (i in 0 until GlbBoneRole.COUNT) {
            rotX[i] = 0f; rotY[i] = 0f; rotZ[i] = 0f
            tRotX[i] = 0f; tRotY[i] = 0f; tRotZ[i] = 0f
        }
        rootOffsetY = 0f; rootOffsetZ = 0f
        tRootOffsetY = 0f; tRootOffsetZ = 0f
    }

    /** Compute smooth, fluid, ground-anchored full-body 15-bone transforms (feet, legs, arms, head, torso). */
    fun solvePose(
        rig: GlbHumanoidRig,
        timeSeconds: Float,
        runCycle: Float,
        moveAmt: Float,
        isAirborne: Boolean,
        velY: Float,
        isFlight: Boolean,
        isSwimming: Boolean,
        isSwinging: Boolean,
        punchTimer: Float,
        punchStep: Int,
        headYawDeg: Float,
        headPitchDeg: Float
    ) {
        val firstSolve = lastSolveTime < 0f
        val dt = if (firstSolve) 0.033f else (timeSeconds - lastSolveTime).coerceIn(0.004f, 0.08f)
        lastSolveTime = timeSeconds

        for (i in 0 until GlbBoneRole.COUNT) {
            tRotX[i] = 0f; tRotY[i] = 0f; tRotZ[i] = 0f
        }
        tRootOffsetY = 0f
        tRootOffsetZ = 0f

        val isRigidParts = rig.mode == GlbRigMode.PARTS
        val moving = moveAmt > 0.07f
        val runBlend = ((moveAmt - 0.28f) / 0.72f).coerceIn(0f, 1f)
        val stride = sin(runCycle)
        val strideCos = cos(runCycle)
        val breath = sin(timeSeconds * 2.4f)
        val punchActive = punchTimer > 0f
        val punchProg = if (punchActive) sin((punchTimer / 0.24f).coerceIn(0f, 1f) * PI.toFloat()) else 0f
        val punchSide = if (punchStep % 2 == 0) 1f else -1f

        val rHips = GlbBoneRole.ROOT_HIPS.ordinal
        val rSpine = GlbBoneRole.SPINE_TORSO.ordinal
        val rChest = GlbBoneRole.CHEST.ordinal
        val rNeck = GlbBoneRole.NECK.ordinal
        val rHead = GlbBoneRole.HEAD.ordinal
        val rLUA = GlbBoneRole.LEFT_UPPER_ARM.ordinal
        val rLFA = GlbBoneRole.LEFT_FOREARM.ordinal
        val rRUA = GlbBoneRole.RIGHT_UPPER_ARM.ordinal
        val rRFA = GlbBoneRole.RIGHT_FOREARM.ordinal
        val rLTh = GlbBoneRole.LEFT_THIGH.ordinal
        val rLSh = GlbBoneRole.LEFT_SHIN.ordinal
        val rLFt = GlbBoneRole.LEFT_FOOT.ordinal
        val rRTh = GlbBoneRole.RIGHT_THIGH.ordinal
        val rRSh = GlbBoneRole.RIGHT_SHIN.ordinal
        val rRFt = GlbBoneRole.RIGHT_FOOT.ordinal

        // Conservative sub-joint bend factors so skinned meshes never pinch or fold awkwardly
        val elbowMul = if (isRigidParts) 0f else 1f
        val kneeMul = if (isRigidParts) 0f else 1f

        when {
            isSwimming -> {
                val stroke = timeSeconds * 6.0f
                val kick = sin(timeSeconds * 10.5f)
                tRotX[rHips] = 66f
                tRotZ[rHips] = sin(stroke) * 10f
                tRotY[rChest] = -sin(stroke) * 10f
                tRotX[rHead] = -42f + sin(stroke) * 5f
                tRotX[rLUA] = -(stroke * 57.2958f) % 360f
                tRotX[rLFA] = -14f * elbowMul
                tRotX[rRUA] = -((stroke + PI.toFloat()) * 57.2958f) % 360f
                tRotX[rRFA] = -14f * elbowMul
                tRotZ[rLUA] = -12f
                tRotZ[rRUA] = 12f
                tRotX[rLTh] = kick * 26f
                tRotX[rLSh] = (10f + max(0f, kick) * 14f) * kneeMul
                tRotX[rLFt] = 14f * kneeMul
                tRotX[rRTh] = -kick * 26f
                tRotX[rRSh] = (10f + max(0f, -kick) * 14f) * kneeMul
                tRotX[rRFt] = 14f * kneeMul
                tRootOffsetY = 0.06f * sin(stroke * 0.5f)
            }
            isFlight -> {
                val hover = sin(timeSeconds * 2.8f)
                tRotX[rHips] = (14f + moveAmt * 34f).coerceIn(14f, 48f)
                tRotZ[rHips] = hover * 3.5f
                tRotX[rHead] = -14f - moveAmt * 18f
                tRotX[rLUA] = -24f - moveAmt * 105f
                tRotZ[rLUA] = -12f
                tRotX[rRUA] = -24f - moveAmt * 105f
                tRotZ[rRUA] = 12f
                tRotX[rLFA] = -10f * elbowMul
                tRotX[rRFA] = -10f * elbowMul
                tRotX[rLTh] = -10f + hover * 4f
                tRotX[rLSh] = 18f * kneeMul
                tRotX[rRTh] = 12f - hover * 4f
                tRotX[rRSh] = 10f * kneeMul
                tRootOffsetY = hover * 0.06f
            }
            isSwinging -> {
                tRotX[rHips] = 18f
                tRotX[rHead] = -20f
                tRotX[rRUA] = -132f
                tRotZ[rRUA] = 10f
                tRotX[rLUA] = 20f
                tRotZ[rLUA] = -14f
                tRotX[rLTh] = -28f
                tRotX[rLSh] = 28f * kneeMul
                tRotX[rRTh] = 18f
                tRotX[rRSh] = 22f * kneeMul
            }
            isAirborne -> {
                val rising = velY > 0.4f
                if (rising) {
                    // Clean heroic jump pose
                    tRotX[rSpine] = 4f
                    tRotX[rHead] = -8f
                    tRotX[rLUA] = -42f; tRotZ[rLUA] = -14f; tRotX[rLFA] = -16f * elbowMul
                    tRotX[rRUA] = -78f; tRotZ[rRUA] = 12f; tRotX[rRFA] = -14f * elbowMul
                    tRotX[rLTh] = -32f; tRotX[rLSh] = 28f * kneeMul
                    tRotX[rRTh] = 20f; tRotX[rRSh] = 16f * kneeMul
                } else {
                    // Balanced falling landing brace
                    tRotX[rSpine] = 8f
                    tRotX[rHead] = -10f
                    tRotX[rLUA] = -24f; tRotZ[rLUA] = -26f; tRotX[rLFA] = -14f * elbowMul
                    tRotX[rRUA] = -24f; tRotZ[rRUA] = 26f; tRotX[rRFA] = -14f * elbowMul
                    tRotX[rLTh] = -20f; tRotX[rLSh] = 22f * kneeMul
                    tRotX[rRTh] = 8f; tRotX[rRSh] = 14f * kneeMul
                }
            }
            moving -> {
                // Clean, grounded, unmistakable full-body walk -> run cycle!
                // Forward lean lives on SPINE/CHEST (NOT hips!), so legs pivot upright and feet NEVER sink!
                val legAmp = 34f + runBlend * 16f
                val armAmp = 38f + runBlend * 18f
                val twistAmp = 5.5f + runBlend * 5.0f

                tRotX[rHips] = 0f
                tRotY[rHips] = -stride * twistAmp * 0.6f
                tRotZ[rHips] = stride * 2.2f

                tRotX[rSpine] = 4f + runBlend * 6f
                tRotY[rSpine] = stride * twistAmp * 0.55f
                tRotX[rChest] = 2f + runBlend * 3f + breath * 1.0f
                tRotY[rChest] = stride * twistAmp * 0.7f

                tRotX[rNeck] = -(3f + runBlend * 4f)
                tRotY[rHead] = -stride * 4.5f + headYawDeg.coerceIn(-25f, 25f) * 0.4f
                tRotX[rHead] = -(3f + runBlend * 4f) + headPitchDeg.coerceIn(-18f, 18f) * 0.35f

                // Arms swing smoothly opposite legs with subtle outward clearance & gentle elbow bend
                tRotX[rLUA] = stride * armAmp
                tRotZ[rLUA] = -6f
                tRotX[rLFA] = -(12f + runBlend * 16f + max(0f, -stride) * 12f) * elbowMul

                tRotX[rRUA] = -stride * armAmp
                tRotZ[rRUA] = 6f
                tRotX[rRFA] = -(12f + runBlend * 16f + max(0f, stride) * 12f) * elbowMul

                // Legs & feet swing smoothly forward/back from hip sockets
                tRotX[rLTh] = -stride * legAmp
                tRotX[rLSh] = (max(0f, strideCos) * (16f + runBlend * 14f) + 4f) * kneeMul
                tRotX[rLFt] = (max(0f, stride) * 10f - max(0f, -stride) * 8f) * kneeMul

                tRotX[rRTh] = stride * legAmp
                tRotX[rRSh] = (max(0f, -strideCos) * (16f + runBlend * 14f) + 4f) * kneeMul
                tRotX[rRFt] = (max(0f, -stride) * 10f - max(0f, stride) * 8f) * kneeMul

                // Slight positive lift keeps swinging heels clearly above ground!
                tRootOffsetY = abs(stride) * (0.04f + runBlend * 0.055f)
            }
            else -> {
                // Alive, solid, upright idle stance: feet planted flat, natural breathing, gentle arm & head motion
                tRotX[rHips] = 0f
                tRotZ[rHips] = sin(timeSeconds * 1.2f) * 0.8f
                tRotX[rSpine] = breath * 1.4f
                tRotX[rChest] = breath * 1.8f
                tRotY[rChest] = sin(timeSeconds * 0.85f) * 2.2f
                tRotX[rHead] = -breath * 1.5f + headPitchDeg.coerceIn(-16f, 16f) * 0.4f
                tRotY[rHead] = sin(timeSeconds * 0.72f) * 7.5f + headYawDeg.coerceIn(-28f, 28f) * 0.45f

                tRotZ[rLUA] = -4.5f - breath * 1.2f
                tRotX[rLUA] = sin(timeSeconds * 1.4f) * 3.5f
                tRotX[rLFA] = -6f * elbowMul

                tRotZ[rRUA] = 4.5f + breath * 1.2f
                tRotX[rRUA] = -sin(timeSeconds * 1.4f) * 3.5f
                tRotX[rRFA] = -6f * elbowMul

                tRootOffsetY = breath * 0.012f
            }
        }

        // Layer crisp full-body attack punch whip on top of any stance!
        if (punchActive) {
            tRotY[rSpine] += 16f * punchSide * punchProg
            tRotY[rChest] += 22f * punchSide * punchProg
            tRotX[rChest] += 8f * punchProg
            tRotY[rHead] -= 18f * punchSide * punchProg
            if (punchSide >= 0f) {
                tRotX[rRUA] = -92f * punchProg
                tRotX[rRFA] = -8f * punchProg * elbowMul
                tRotX[rLUA] = 22f * punchProg
                tRotX[rLFA] = -24f * punchProg * elbowMul
            } else {
                tRotX[rLUA] = -92f * punchProg
                tRotX[rLFA] = -8f * punchProg * elbowMul
                tRotX[rRUA] = 22f * punchProg
                tRotX[rRFA] = -24f * punchProg * elbowMul
            }
            tRotX[rLTh] -= 18f * punchSide * punchProg
            tRotX[rRTh] += 18f * punchSide * punchProg
            tRootOffsetZ += 0.12f * punchProg
        }

        // Smooth exponential damping across ALL bones for buttery fluid transitions!
        val blendRate = if (punchActive) 22f else 13f
        val k = if (firstSolve) 1f else (1f - kotlin.math.exp(-blendRate * dt))
        for (b in 0 until GlbBoneRole.COUNT) {
            rotX[b] = dampAngle(rotX[b], tRotX[b], k)
            rotY[b] = dampAngle(rotY[b], tRotY[b], k)
            rotZ[b] = dampAngle(rotZ[b], tRotZ[b], k)
        }
        rootOffsetY += (tRootOffsetY - rootOffsetY) * k
        rootOffsetZ += (tRootOffsetZ - rootOffsetZ) * k

        // Build hierarchical global transforms for all 15 bones
        for (b in 0 until GlbBoneRole.COUNT) {
            val role = GlbBoneRole.ALL[b]
            val px = rig.pivotX[b]
            val py = rig.pivotY[b]
            val pz = rig.pivotZ[b]
            val o = b * 16

            Matrix.setIdentityM(tmpM, 0)
            if (b == 0) {
                Matrix.translateM(tmpM, 0, px, py + rootOffsetY, pz + rootOffsetZ)
            } else {
                Matrix.translateM(tmpM, 0, px, py, pz)
            }
            if (rotY[b] != 0f) Matrix.rotateM(tmpM, 0, rotY[b], 0f, 1f, 0f)
            if (rotX[b] != 0f) Matrix.rotateM(tmpM, 0, rotX[b], 1f, 0f, 0f)
            if (rotZ[b] != 0f) Matrix.rotateM(tmpM, 0, rotZ[b], 0f, 0f, 1f)
            Matrix.translateM(tmpM, 0, -px, -py, -pz)
            System.arraycopy(tmpM, 0, localMat, o, 16)

            val parent = role.parent
            if (parent < 0) {
                System.arraycopy(localMat, o, skinMat, o, 16)
            } else {
                Matrix.multiplyMM(tmpP, 0, skinMat, parent * 16, localMat, o)
                System.arraycopy(tmpP, 0, skinMat, o, 16)
            }
        }
    }

    private fun dampAngle(cur: Float, target: Float, k: Float): Float {
        var diff = target - cur
        while (diff > 180f) diff -= 360f
        while (diff < -180f) diff += 360f
        return cur + diff * k
    }

    /** Ultra-fast zero-allocation 2-bone Linear Blend Skinning transforming both position & normal. */
    fun skinSubMesh(
        restVerts: FloatArray,
        weights: QuadWeightData,
        outVerts: FloatArray,
        outBuffer: FloatBuffer
    ) {
        val vCount = restVerts.size / 8
        val b0Arr = weights.bone0
        val b1Arr = weights.bone1
        val w0Arr = weights.weight0
        val w1Arr = weights.weight1
        val mats = skinMat

        for (i in 0 until vCount) {
            val base = i * 8
            val px = restVerts[base]
            val py = restVerts[base + 1]
            val pz = restVerts[base + 2]
            val nx = restVerts[base + 3]
            val ny = restVerts[base + 4]
            val nz = restVerts[base + 5]

            val w0 = w0Arr[i]
            val w1 = w1Arr[i]
            val m0 = (b0Arr[i].toInt() and 0xFF) * 16

            var rx = (mats[m0] * px + mats[m0 + 4] * py + mats[m0 + 8] * pz + mats[m0 + 12]) * w0
            var ry = (mats[m0 + 1] * px + mats[m0 + 5] * py + mats[m0 + 9] * pz + mats[m0 + 13]) * w0
            var rz = (mats[m0 + 2] * px + mats[m0 + 6] * py + mats[m0 + 10] * pz + mats[m0 + 14]) * w0
            var rnx = (mats[m0] * nx + mats[m0 + 4] * ny + mats[m0 + 8] * nz) * w0
            var rny = (mats[m0 + 1] * nx + mats[m0 + 5] * ny + mats[m0 + 9] * nz) * w0
            var rnz = (mats[m0 + 2] * nx + mats[m0 + 6] * ny + mats[m0 + 10] * nz) * w0

            if (w1 > 0.001f) {
                val m1 = (b1Arr[i].toInt() and 0xFF) * 16
                rx += (mats[m1] * px + mats[m1 + 4] * py + mats[m1 + 8] * pz + mats[m1 + 12]) * w1
                ry += (mats[m1 + 1] * px + mats[m1 + 5] * py + mats[m1 + 9] * pz + mats[m1 + 13]) * w1
                rz += (mats[m1 + 2] * px + mats[m1 + 6] * py + mats[m1 + 10] * pz + mats[m1 + 14]) * w1
                rnx += (mats[m1] * nx + mats[m1 + 4] * ny + mats[m1 + 8] * nz) * w1
                rny += (mats[m1 + 1] * nx + mats[m1 + 5] * ny + mats[m1 + 9] * nz) * w1
                rnz += (mats[m1 + 2] * nx + mats[m1 + 6] * ny + mats[m1 + 10] * nz) * w1
            }

            val nLen = sqrt(rnx * rnx + rny * rny + rnz * rnz).coerceAtLeast(0.0001f)
            outVerts[base] = rx
            outVerts[base + 1] = ry
            outVerts[base + 2] = rz
            outVerts[base + 3] = rnx / nLen
            outVerts[base + 4] = rny / nLen
            outVerts[base + 5] = rnz / nLen
            outVerts[base + 6] = restVerts[base + 6]
            outVerts[base + 7] = restVerts[base + 7]
        }

        outBuffer.position(0)
        outBuffer.put(outVerts, 0, restVerts.size)
        outBuffer.position(0)
    }

    /** Create a direct reusable FloatBuffer sized for one submesh's interleaved vertices. */
    companion object {
        fun allocFloatBuffer(floatCount: Int): FloatBuffer =
            ByteBuffer.allocateDirect(floatCount * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    }
}
