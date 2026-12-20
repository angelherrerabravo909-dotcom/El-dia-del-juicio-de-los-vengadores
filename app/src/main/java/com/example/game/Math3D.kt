package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    fun set(nx: Float, ny: Float, nz: Float): Vec3 {
        x = nx; y = ny; z = nz
        return this
    }

    fun copyFrom(o: Vec3): Vec3 {
        x = o.x; y = o.y; z = o.z
        return this
    }

    fun lengthSq(): Float = x * x + y * y + z * z

    fun length(): Float = sqrt(lengthSq())

    fun normalize(): Vec3 {
        val l = length()
        if (l > 1e-5f) {
            x /= l; y /= l; z /= l
        }
        return this
    }
}

object Math3D {
    const val DEG_TO_RAD = (PI / 180.0).toFloat()
    const val RAD_TO_DEG = (180.0 / PI).toFloat()

    fun clamp(v: Float, minV: Float, maxV: Float): Float =
        when {
            v < minV -> minV
            v > maxV -> maxV
            else -> v
        }

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun damp(a: Float, b: Float, lambda: Float, dt: Float): Float =
        lerp(a, b, 1f - exp(-lambda * dt))

    fun normalizeAngleDeg(angle: Float): Float {
        var a = angle % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }

    fun lerpAngleDeg(a: Float, b: Float, t: Float): Float {
        val diff = normalizeAngleDeg(b - a)
        return a + diff * t
    }

    fun distSq(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float): Float {
        val dx = ax - bx
        val dy = ay - by
        val dz = az - bz
        return dx * dx + dy * dy + dz * dz
    }

    fun dist(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float): Float =
        sqrt(distSq(ax, ay, az, bx, by, bz))

    fun distXZ(ax: Float, az: Float, bx: Float, bz: Float): Float {
        val dx = ax - bx
        val dz = az - bz
        return sqrt(dx * dx + dz * dz)
    }

    fun yawFromDir(dx: Float, dz: Float): Float =
        atan2(dx, dz) * RAD_TO_DEG

    fun sinD(deg: Float): Float = sin(deg * DEG_TO_RAD)
    fun cosD(deg: Float): Float = cos(deg * DEG_TO_RAD)

    fun aabbIntersectsPoint(
        px: Float, py: Float, pz: Float,
        cx: Float, cy: Float, cz: Float,
        hx: Float, hy: Float, hz: Float,
        pad: Float = 0f
    ): Boolean = abs(px - cx) <= hx + pad &&
        abs(py - cy) <= hy + pad &&
        abs(pz - cz) <= hz + pad

    /**
     * Checks ray-AABB intersection for camera push-in so buildings don't block view.
     * Returns t in [0..1] or 1f if no hit.
     */
    fun rayAabbHitT(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float
    ): Float {
        var tMin = 0f
        var tMax = 1f

        val pairs = arrayOf(
            floatArrayOf(ox, dx, minX, maxX),
            floatArrayOf(oy, dy, minY, maxY),
            floatArrayOf(oz, dz, minZ, maxZ)
        )
        for (p in pairs) {
            val o = p[0]; val d = p[1]; val lo = p[2]; val hi = p[3]
            if (abs(d) < 1e-6f) {
                if (o < lo || o > hi) return 1f
            } else {
                val inv = 1f / d
                var t1 = (lo - o) * inv
                var t2 = (hi - o) * inv
                if (t1 > t2) {
                    val tmp = t1; t1 = t2; t2 = tmp
                }
                if (t1 > tMin) tMin = t1
                if (t2 < tMax) tMax = t2
                if (tMin > tMax) return 1f
            }
        }
        return tMin
    }
}
