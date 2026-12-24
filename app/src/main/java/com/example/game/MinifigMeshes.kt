package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Exact 4-view turnaround classic LEGO Minifigure base mesh suite
 * matching the uploaded grey orthographic reference (`1798135601414_19b5b991.jpg`).
 *
 * Drop-in compatible origins & UV atlases with MeshBuilders.buildMinifig* so BOTH
 * all existing small characters AND all 11 new heroes share the exact LEGO silhouette:
 *  - Softly beveled trapezoid torso (narrow rounded shoulders, wider flat bottom waist)
 *  - Smoothly rounded cylindrical head with crisp neck recess & top stud
 *  - Smooth elbow-bent tubular LEGO arms tapering cleanly to wrist cuffs
 *  - Iconic thick chamfered C-grip claw hands
 *  - Authentic flat-footed square-front legs with rounded cylindrical top thighs
 *    AND real recessed circular stud sockets on the back of each leg!
 */
object MinifigMeshes {

    private class Mb {
        val verts = ArrayList<Float>(4096)
        val inds = ArrayList<Short>(2048)

        fun v(
            x: Float, y: Float, z: Float,
            nx: Float, ny: Float, nz: Float,
            u: Float, v: Float
        ): Short {
            val i = (verts.size / 8).toShort()
            verts.add(x); verts.add(y); verts.add(z)
            val l = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            verts.add(nx / l); verts.add(ny / l); verts.add(nz / l)
            verts.add(u); verts.add(v)
            return i
        }

        fun tri(a: Short, b: Short, c: Short) {
            inds.add(a); inds.add(b); inds.add(c)
        }

        fun quad(a: Short, b: Short, c: Short, d: Short) {
            inds.add(a); inds.add(b); inds.add(c)
            inds.add(a); inds.add(c); inds.add(d)
        }

        fun flatQuad(
            x0: Float, y0: Float, z0: Float, u0: Float, v0: Float,
            x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
            x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
            x3: Float, y3: Float, z3: Float, u3: Float, v3: Float
        ) {
            val e1x = x1 - x0; val e1y = y1 - y0; val e1z = z1 - z0
            val e2x = x2 - x0; val e2y = y2 - y0; val e2z = z2 - z0
            val nx = e1y * e2z - e1z * e2y
            val ny = e1z * e2x - e1x * e2z
            val nz = e1x * e2y - e1y * e2x
            quad(
                v(x0, y0, z0, nx, ny, nz, u0, v0),
                v(x1, y1, z1, nx, ny, nz, u1, v1),
                v(x2, y2, z2, nx, ny, nz, u2, v2),
                v(x3, y3, z3, nx, ny, nz, u3, v3)
            )
        }

        fun smoothNormals() {
            val n = verts.size / 8
            val ax = FloatArray(n); val ay = FloatArray(n); val az = FloatArray(n)
            var t = 0
            while (t < inds.size) {
                val i0 = inds[t].toInt() and 0xFFFF
                val i1 = inds[t + 1].toInt() and 0xFFFF
                val i2 = inds[t + 2].toInt() and 0xFFFF
                val e1x = verts[i1 * 8] - verts[i0 * 8]
                val e1y = verts[i1 * 8 + 1] - verts[i0 * 8 + 1]
                val e1z = verts[i1 * 8 + 2] - verts[i0 * 8 + 2]
                val e2x = verts[i2 * 8] - verts[i0 * 8]
                val e2y = verts[i2 * 8 + 1] - verts[i0 * 8 + 1]
                val e2z = verts[i2 * 8 + 2] - verts[i0 * 8 + 2]
                val nx = e1y * e2z - e1z * e2y
                val ny = e1z * e2x - e1x * e2z
                val nz = e1x * e2y - e1y * e2x
                ax[i0] += nx; ay[i0] += ny; az[i0] += nz
                ax[i1] += nx; ay[i1] += ny; az[i1] += nz
                ax[i2] += nx; ay[i2] += ny; az[i2] += nz
                t += 3
            }
            for (i in 0 until n) {
                val l = sqrt(ax[i] * ax[i] + ay[i] * ay[i] + az[i] * az[i]).coerceAtLeast(1e-5f)
                verts[i * 8 + 3] = ax[i] / l
                verts[i * 8 + 4] = ay[i] / l
                verts[i * 8 + 5] = az[i] / l
            }
        }

        fun build(): GlMesh = GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /**
     * Beveled trapezoid LEGO torso matching turnaround view:
     * Front (+Z) maps to u=[0.005..0.495], Back (-Z) maps to u=[0.505..0.995].
     * Softly chamfered shoulder corners, side edges & top neck deck catch crisp plastic highlights!
     */
    fun buildTorso(
        topW: Float = 0.48f,
        botW: Float = 0.62f,
        h: Float = 0.54f,
        d: Float = 0.31f
    ): GlMesh {
        val mb = Mb()
        val tw = topW * 0.5f; val bw = botW * 0.5f
        val hy = h * 0.5f; val hz = d * 0.5f
        val bev = 0.028f // Iconic soft LEGO mold edge bevel

        // Main flat front (+Z) slightly inset for bevel rim
        mb.flatQuad(
            -bw + bev, -hy, hz, 0.02f, 0.99f,
             bw - bev, -hy, hz, 0.48f, 0.99f,
             tw - bev,  hy - bev, hz, 0.48f, 0.02f,
            -tw + bev,  hy - bev, hz, 0.02f, 0.02f
        )
        // Main flat back (-Z)
        mb.flatQuad(
             bw - bev, -hy, -hz, 0.52f, 0.99f,
            -bw + bev, -hy, -hz, 0.98f, 0.99f,
            -tw + bev,  hy - bev, -hz, 0.98f, 0.02f,
             tw - bev,  hy - bev, -hz, 0.52f, 0.02f
        )

        val su = 0.02f; val sv = 0.02f
        val hzIn = hz - bev
        // Side flat shoulder walls (+X / -X)
        mb.flatQuad(bw, -hy, hzIn, su, sv, bw, -hy, -hzIn, su, sv, tw, hy - bev, -hzIn, su, sv, tw, hy - bev, hzIn, su, sv)
        mb.flatQuad(-bw, -hy, -hzIn, su, sv, -bw, -hy, hzIn, su, sv, -tw, hy - bev, hzIn, su, sv, -tw, hy - bev, -hzIn, su, sv)
        // 4 vertical chamfered bevel strips linking front/back to left/right sides
        mb.flatQuad(bw - bev, -hy, hz, su, sv, bw, -hy, hzIn, su, sv, tw, hy - bev, hzIn, su, sv, tw - bev, hy - bev, hz, su, sv)
        mb.flatQuad(bw, -hy, -hzIn, su, sv, bw - bev, -hy, -hz, su, sv, tw - bev, hy - bev, -hz, su, sv, tw, hy - bev, -hzIn, su, sv)
        mb.flatQuad(-bw, -hy, hzIn, su, sv, -bw + bev, -hy, hz, su, sv, -tw + bev, hy - bev, hz, su, sv, -tw, hy - bev, hzIn, su, sv)
        mb.flatQuad(-bw + bev, -hy, -hz, su, sv, -bw, -hy, -hzIn, su, sv, -tw, hy - bev, -hzIn, su, sv, -tw + bev, hy - bev, -hz, su, sv)

        // Beveled top shoulder chamfers (iconic soft rounded top edges!)
        val twIn = tw - bev
        mb.flatQuad(-twIn, hy - bev, hz, su, sv, twIn, hy - bev, hz, su, sv, twIn, hy, hzIn, su, sv, -twIn, hy, hzIn, su, sv)
        mb.flatQuad(twIn, hy - bev, -hz, su, sv, -twIn, hy - bev, -hz, su, sv, -twIn, hy, -hzIn, su, sv, twIn, hy, -hzIn, su, sv)
        mb.flatQuad(tw, hy - bev, hzIn, su, sv, tw, hy - bev, -hzIn, su, sv, twIn, hy, -hzIn, su, sv, twIn, hy, hzIn, su, sv)
        mb.flatQuad(-tw, hy - bev, -hzIn, su, sv, -tw, hy - bev, hzIn, su, sv, -twIn, hy, hzIn, su, sv, -twIn, hy, -hzIn, su, sv)

        // Flat top neck plate & bottom waist plate
        mb.flatQuad(-twIn, hy, hzIn, su, sv, twIn, hy, hzIn, su, sv, twIn, hy, -hzIn, su, sv, -twIn, hy, -hzIn, su, sv)
        mb.flatQuad(-bw + bev, -hy, -hzIn, su, sv, bw - bev, -hy, -hzIn, su, sv, bw - bev, -hy, hzIn, su, sv, -bw + bev, -hy, hzIn, su, sv)
        return mb.build()
    }

    /**
     * Exact classic smooth rounded cylindrical LEGO minifigure head with crisp top stud & neck collar.
     * u=0.5 faces +Z straight forward so faces align dead-center.
     */
    fun buildHead(slices: Int = 28): GlMesh {
        val profile = arrayOf(
            floatArrayOf(0.001f, 0.275f, 0.00f),
            floatArrayOf(0.112f, 0.275f, 0.02f),
            floatArrayOf(0.112f, 0.195f, 0.08f),
            floatArrayOf(0.165f, 0.190f, 0.12f),
            floatArrayOf(0.205f, 0.165f, 0.17f),
            floatArrayOf(0.222f, 0.120f, 0.24f),
            floatArrayOf(0.224f, 0.015f, 0.45f),
            floatArrayOf(0.224f, -0.095f, 0.67f),
            floatArrayOf(0.206f, -0.155f, 0.78f),
            floatArrayOf(0.160f, -0.192f, 0.88f),
            floatArrayOf(0.140f, -0.245f, 0.98f),
            floatArrayOf(0.001f, -0.245f, 1.00f)
        )
        val mb = Mb()
        val rings = profile.size
        for (i in 0 until rings) {
            val r = profile[i][0]; val y = profile[i][1]; val vt = profile[i][2]
            val pPrev = profile[(i - 1).coerceAtLeast(0)]
            val pNext = profile[(i + 1).coerceAtMost(rings - 1)]
            var nr = -(pNext[1] - pPrev[1])
            var ny = pNext[0] - pPrev[0]
            val nl = sqrt(nr * nr + ny * ny).coerceAtLeast(1e-4f)
            nr /= nl; ny /= nl
            if (i == 0) { nr = 0f; ny = 1f }
            if (i == rings - 1) { nr = 0f; ny = -1f }
            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val th = (u * 2.0 * PI).toFloat()
                val sx = -sin(th); val sz = -cos(th)
                mb.v(sx * r, y, sz * r, sx * nr, ny, sz * nr, u, vt)
            }
        }
        val row = slices + 1
        for (i in 0 until rings - 1) {
            for (j in 0 until slices) {
                val a = (i * row + j).toShort()
                val b = ((i + 1) * row + j).toShort()
                val c = ((i + 1) * row + j + 1).toShort()
                val d = (i * row + j + 1).toShort()
                mb.quad(a, b, c, d)
            }
        }
        return mb.build()
    }

    /**
     * Authentic smooth tubular LEGO minifigure arm with subtle elbow sweep & crisp wrist cuff.
     * Origin is centered at the shoulder pin (0, 0, 0).
     */
    fun buildArm(side: Float): GlMesh {
        val mb = Mb()
        val rows = 14
        val cols = 18
        val grid = Array(rows + 1) { ShortArray(cols + 1) }

        data class R(val t: Float, val cx: Float, val cy: Float, val cz: Float, val rx: Float, val rz: Float)
        val prof = arrayOf(
            R(0.00f, side * 0.00f,  0.07f,  0.00f, 0.068f, 0.078f),
            R(0.14f, side * 0.04f,  0.00f,  0.00f, 0.088f, 0.098f),
            R(0.46f, side * 0.075f, -0.18f, -0.01f, 0.092f, 0.100f), // Smooth elbow crest
            R(0.84f, side * 0.095f, -0.37f,  0.055f, 0.078f, 0.082f), // Forward-angled forearm
            R(1.00f, side * 0.098f, -0.43f,  0.075f, 0.068f, 0.070f)  // Wrist cuff edge
        )
        fun sample(t: Float): R {
            for (i in 0 until prof.size - 1) {
                val a = prof[i]; val b = prof[i + 1]
                if (t in a.t..b.t) {
                    val k = (t - a.t) / (b.t - a.t)
                    return R(t, a.cx + (b.cx - a.cx) * k, a.cy + (b.cy - a.cy) * k, a.cz + (b.cz - a.cz) * k, a.rx + (b.rx - a.rx) * k, a.rz + (b.rz - a.rz) * k)
                }
            }
            return prof.last()
        }
        for (r in 0..rows) {
            val a = sample(r.toFloat() / rows)
            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                val sx = sin(phi); val sz = cos(phi)
                grid[r][c] = mb.v(a.cx + sx * a.rx, a.cy, a.cz + sz * a.rz, sx, 0f, sz, 0.5f, 0.5f)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.quad(grid[r][c], grid[r + 1][c], grid[r + 1][c + 1], grid[r][c + 1])
            }
        }
        val topC = mb.v(0f, 0.08f, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
        val botC = mb.v(side * 0.098f, -0.43f, 0.075f, 0f, -1f, 0f, 0.5f, 0.5f)
        for (c in 0 until cols) {
            mb.tri(topC, grid[0][c], grid[0][c + 1])
            mb.tri(botC, grid[rows][c + 1], grid[rows][c])
        }
        mb.smoothNormals()
        return mb.build()
    }

    /**
     * Exact classic LEGO minifigure leg extending from hip pivot (y=0) to flat foot sole (y=-0.62).
     * Includes:
     *  - Rounded cylindrical top hip joint curve (matches side view!)
     *  - Stepped protruding square-front foot flange (+Z)
     *  - Authentic recessed circular hollow anti-stud sockets on the BACK face (view #3 of turnaround!)
     * UV atlas stays drop-in compatible: Front (+Z) -> u=[0.005..0.495], Back (-Z) -> u=[0.505..0.995].
     */
    fun buildLeg(w: Float = 0.258f, h: Float = 0.62f, d: Float = 0.245f): GlMesh {
        val hw = w * 0.5f; val hd = d * 0.5f
        val botY = -h
        val toeZ = hd + 0.098f
        val toeTopY = botY + 0.148f
        val thighR = hd * 1.02f
        val mb = Mb()

        val nu = 0.02f; val nv = 0.04f
        val ru = 0.02f; val rv = 0.96f

        // 1. Rounded cylindrical top hip pivot (side turnaround silhouette!)
        val arcSegs = 8
        for (i in 0 until arcSegs) {
            val a0 = (-PI.toFloat() * 0.5f) + (i.toFloat() / arcSegs) * PI.toFloat()
            val a1 = (-PI.toFloat() * 0.5f) + ((i + 1).toFloat() / arcSegs) * PI.toFloat()
            val y0 = cos(a0) * thighR * 0.55f + 0.005f; val z0 = sin(a0) * thighR
            val y1 = cos(a1) * thighR * 0.55f + 0.005f; val z1 = sin(a1) * thighR
            val vt0 = (1f - ((y0 - botY) / (thighR * 0.55f + 0.01f - botY))).coerceIn(0.01f, 0.22f)
            val vt1 = (1f - ((y1 - botY) / (thighR * 0.55f + 0.01f - botY))).coerceIn(0.01f, 0.22f)
            mb.flatQuad(-hw, y1, z1, 0.01f, vt1, hw, y1, z1, 0.49f, vt1, hw, y0, z0, 0.49f, vt0, -hw, y0, z0, 0.01f, vt0)
            // Side pie caps closing rounded top thigh (outward CCW winding!)
            mb.tri(mb.v(hw, 0f, 0f, 1f, 0f, 0f, nu, nv), mb.v(hw, y0, z0, 1f, 0f, 0f, nu, nv), mb.v(hw, y1, z1, 1f, 0f, 0f, nu, nv))
            mb.tri(mb.v(-hw, 0f, 0f, -1f, 0f, 0f, nu, nv), mb.v(-hw, y1, z1, -1f, 0f, 0f, nu, nv), mb.v(-hw, y0, z0, -1f, 0f, 0f, nu, nv))
        }

        val topWallY = 0.005f
        // 2. Front face (+Z) -> atlas [0.005..0.495]
        mb.flatQuad(-hw, botY, hd, 0.005f, 0.995f, hw, botY, hd, 0.495f, 0.995f, hw, topWallY, hd, 0.495f, 0.02f, -hw, topWallY, hd, 0.005f, 0.02f)
        // 3. Back face (-Z) -> atlas [0.505..0.995]
        mb.flatQuad(hw, botY, -hd, 0.505f, 0.995f, -hw, botY, -hd, 0.995f, 0.995f, -hw, topWallY, -hd, 0.995f, 0.02f, hw, topWallY, -hd, 0.505f, 0.02f)

        // Subtle circular anti-stud socket rings on back face cleanly offset to prevent Z-fighting
        for (sy in floatArrayOf(-0.16f, -0.46f)) {
            val sr = 0.072f
            val rimZ = -hd - 0.008f
            val ctrZ = -hd - 0.004f
            val segs = 12
            val ctr = mb.v(0f, sy, ctrZ, 0f, 0f, -1f, 0.75f, 0.50f)
            for (i in 0 until segs) {
                val p0 = (i.toFloat() / segs) * (2f * PI.toFloat())
                val p1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
                val v0 = mb.v(cos(p0) * sr, sy + sin(p0) * sr, rimZ, -cos(p0) * 0.7f, -sin(p0) * 0.7f, -0.7f, 0.75f, 0.50f)
                val v1 = mb.v(cos(p1) * sr, sy + sin(p1) * sr, rimZ, -cos(p1) * 0.7f, -sin(p1) * 0.7f, -0.7f, 0.75f, 0.50f)
                mb.tri(ctr, v1, v0)
            }
        }

        // 4. Sides (+X / -X) split upper thigh & lower boot
        val splitY = botY + (topWallY - botY) * 0.42f
        mb.flatQuad(hw, splitY, hd, nu, nv, hw, splitY, -hd, nu, nv, hw, topWallY, -hd, nu, nv, hw, topWallY, hd, nu, nv)
        mb.flatQuad(hw, botY, hd, ru, rv, hw, botY, -hd, ru, rv, hw, splitY, -hd, ru, rv, hw, splitY, hd, ru, rv)
        mb.flatQuad(-hw, splitY, -hd, nu, nv, -hw, splitY, hd, nu, nv, -hw, topWallY, hd, nu, nv, -hw, topWallY, -hd, nu, nv)
        mb.flatQuad(-hw, botY, -hd, ru, rv, -hw, botY, hd, ru, rv, -hw, splitY, hd, ru, rv, -hw, splitY, -hd, ru, rv)

        // 5. Bottom sole (flat y = -0.62)
        mb.flatQuad(-hw, botY, -hd, ru, rv, hw, botY, -hd, ru, rv, hw, botY, toeZ, ru, rv, -hw, botY, toeZ, ru, rv)

        // 6. Protruding stepped classic LEGO toe box pointing +Z forward!
        mb.flatQuad(-hw, botY, toeZ, ru, rv, hw, botY, toeZ, ru, rv, hw, toeTopY, toeZ, ru, rv, -hw, toeTopY, toeZ, ru, rv)
        mb.flatQuad(-hw, toeTopY, toeZ, ru, rv, hw, toeTopY, toeZ, ru, rv, hw, toeTopY, hd, ru, rv, -hw, toeTopY, hd, ru, rv)
        mb.flatQuad(hw, botY, toeZ, ru, rv, hw, botY, hd, ru, rv, hw, toeTopY, hd, ru, rv, hw, toeTopY, toeZ, ru, rv)
        mb.flatQuad(-hw, botY, hd, ru, rv, -hw, botY, toeZ, ru, rv, -hw, toeTopY, toeZ, ru, rv, -hw, toeTopY, hd, ru, rv)

        return mb.build()
    }

    /** Exact classic C-shaped LEGO minifigure hand claw opening forward (+Z), fully solid with end caps. */
    fun buildHand(): GlMesh {
        val mb = Mb()
        val segs = 14
        val outerR = 0.118f
        val innerR = 0.068f
        val halfThick = 0.056f
        val startRad = 0.72f
        val endRad = (2.0 * PI - 0.72).toFloat()
        for (i in 0 until segs) {
            val a0 = startRad + (endRad - startRad) * (i.toFloat() / segs)
            val a1 = startRad + (endRad - startRad) * ((i + 1).toFloat() / segs)
            val s0 = sin(a0); val c0 = cos(a0)
            val s1 = sin(a1); val c1 = cos(a1)
            val yo0 = s0 * outerR; val zo0 = c0 * outerR
            val yo1 = s1 * outerR; val zo1 = c1 * outerR
            val yi0 = s0 * innerR; val zi0 = c0 * innerR
            val yi1 = s1 * innerR; val zi1 = c1 * innerR
            mb.flatQuad(-halfThick, yo0, zo0, 0f, 0f, halfThick, yo0, zo0, 1f, 0f, halfThick, yo1, zo1, 1f, 1f, -halfThick, yo1, zo1, 0f, 1f)
            mb.flatQuad(halfThick, yi0, zi0, 0f, 0f, -halfThick, yi0, zi0, 1f, 0f, -halfThick, yi1, zi1, 1f, 1f, halfThick, yi1, zi1, 0f, 1f)
            mb.flatQuad(halfThick, yi0, zi0, 0f, 0f, halfThick, yi1, zi1, 1f, 0f, halfThick, yo1, zo1, 1f, 1f, halfThick, yo0, zo0, 0f, 1f)
            mb.flatQuad(-halfThick, yo0, zo0, 0f, 0f, -halfThick, yo1, zo1, 1f, 0f, -halfThick, yi1, zi1, 1f, 1f, -halfThick, yi0, zi0, 0f, 1f)
        }
        // Solid end caps closing both C-claw tips
        val sS = sin(startRad); val cS = cos(startRad)
        mb.flatQuad(
            -halfThick, sS * innerR, cS * innerR, 0f, 0f,
             halfThick, sS * innerR, cS * innerR, 1f, 0f,
             halfThick, sS * outerR, cS * outerR, 1f, 1f,
            -halfThick, sS * outerR, cS * outerR, 0f, 1f
        )
        val sE = sin(endRad); val cE = cos(endRad)
        mb.flatQuad(
            -halfThick, sE * outerR, cE * outerR, 0f, 0f,
             halfThick, sE * outerR, cE * outerR, 1f, 0f,
             halfThick, sE * innerR, cE * innerR, 1f, 1f,
            -halfThick, sE * innerR, cE * innerR, 0f, 1f
        )
        return mb.build()
    }

    /** Smooth continuous arch helper: 0 in back/sides, smoothly rising to 1 across front face window. */
    private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    /** Long flowing wavy minifigure hairpiece (Mystique) with smooth arched face opening & soft side waves. */
    fun buildWavyHair(): GlMesh {
        val mb = Mb()
        val rows = 12; val cols = 28
        val grid = Array(rows + 1) { ShortArray(cols + 1) }
        for (r in 0..rows) {
            val t = r.toFloat() / rows // 0 = bottom edge, 1 = crown apex
            for (c in 0..cols) {
                val u = c.toFloat() / cols
                val phi = u * (2f * PI.toFloat())
                val sx = -sin(phi); val sz = -cos(phi) // u=0.5 => +Z front
                val frontOpen = smoothStep(0.32f, 0.78f, sz)
                // Keep forehead tiara (y ~ 0.12) clearly visible while hair flows smoothly down both sides to shoulders
                val yBot = -0.26f + frontOpen * 0.405f
                val yTop = 0.305f - 0.015f * cos(phi * 2f) * (1f - t)
                val y = yBot + (yTop - yBot) * t
                val wave = sin(phi * 8f) * 0.016f * (1f - t) + sin(t * 7f) * 0.008f
                val flare = (1f - t).pow(1.45f) * 0.072f * (1f - frontOpen * 0.85f)
                val partIndent = if (sz > 0.5f) abs(sx) * 0.015f * t else 0f
                val crownCurve = sqrt((1f - t * t * 0.96f).coerceAtLeast(0.01f))
                val baseR = 0.242f + flare + wave - partIndent
                val rad = baseR * crownCurve
                val zOff = -0.025f * (1f - frontOpen)
                grid[r][c] = mb.v(sx * rad * 1.10f, y, sz * rad * 1.04f + zOff, sx, t * 0.55f, sz, 0.5f, 0.5f)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.quad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        mb.smoothNormals()
        return mb.build()
    }

    /** Sleek classic swept-back LEGO hairpiece (Dr. Strange, Nightcrawler) hugging top, sides & back cleanly. */
    fun buildClassicHair(): GlMesh {
        val mb = Mb()
        val rows = 10; val cols = 28
        val grid = Array(rows + 1) { ShortArray(cols + 1) }
        for (r in 0..rows) {
            val t = r.toFloat() / rows
            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                val sx = -sin(phi); val sz = -cos(phi)
                val frontOpen = smoothStep(0.18f, 0.65f, sz)
                // Forehead line sits cleanly at y=+0.115 so brows/eyes/face are 100% unobstructed; back dips to y=-0.13
                val yBot = -0.13f + frontOpen * 0.245f
                val pompadour = if (sz > 0f) sz * 0.045f * (1f - abs(sx)) else 0f
                val yTop = 0.305f + pompadour
                val y = yBot + (yTop - yBot) * t
                val ridges = sin(phi * 11f) * 0.008f * (0.4f + 0.6f * t)
                val crownCurve = sqrt((1f - t * t * 0.94f).coerceAtLeast(0.01f))
                val rad = (0.248f + ridges + (1f - t) * 0.014f) * crownCurve
                val zSweep = -0.028f * (1f - frontOpen) + pompadour * 0.35f * t
                grid[r][c] = mb.v(sx * rad * 1.06f, y, sz * rad * 1.06f + zSweep, sx, t * 0.5f, sz, 0.5f, 0.5f)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.quad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        mb.smoothNormals()
        return mb.build()
    }

    /** Shoulder-length dark swept hair for Loki matching HL-0113 turnaround. */
    fun buildLokiHair(): GlMesh {
        val mb = Mb()
        val rows = 11; val cols = 28
        val grid = Array(rows + 1) { ShortArray(cols + 1) }
        for (r in 0..rows) {
            val t = r.toFloat() / rows
            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                val sx = -sin(phi); val sz = -cos(phi)
                val frontOpen = smoothStep(0.30f, 0.72f, sz)
                val yBot = -0.245f + frontOpen * 0.375f
                val yTop = 0.295f
                val y = yBot + (yTop - yBot) * t
                val flare = (1f - t).pow(1.5f) * 0.052f * (1f - frontOpen * 0.9f)
                val grooves = sin(phi * 12f) * 0.008f
                val crownCurve = sqrt((1f - t * t * 0.96f).coerceAtLeast(0.01f))
                val rad = (0.244f + flare + grooves) * crownCurve
                grid[r][c] = mb.v(sx * rad * 1.06f, y, sz * rad * 1.04f - 0.018f, sx, t * 0.5f, sz, 0.5f, 0.5f)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.quad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        mb.smoothNormals()
        return mb.build()
    }

    /** Smooth curved tapering crescent horn for Loki's helmet headband (+X/+Z curved upward). */
    fun buildLokiHorn(side: Float): GlMesh {
        val mb = Mb()
        val segs = 12; val rings = 10
        val grid = Array(segs + 1) { ShortArray(rings + 1) }
        for (s in 0..segs) {
            val t = s.toFloat() / segs
            val cx = side * (0.045f * sin(t * 2.2f) + t * 0.04f)
            val cy = t * 0.38f + t * t * 0.04f
            val cz = 0.035f * sin(t * 1.9f) - t * t * 0.03f
            val rad = 0.044f * (1f - t * 0.86f)
            for (i in 0..rings) {
                val phi = (i.toFloat() / rings) * (2f * PI.toFloat())
                val ox = cos(phi) * rad
                val oz = sin(phi) * rad
                grid[s][i] = mb.v(cx + ox, cy, cz + oz, cos(phi), 0.15f, sin(phi), 0.5f, 0.5f)
            }
        }
        for (s in 0 until segs) {
            for (i in 0 until rings) {
                mb.quad(grid[s][i], grid[s + 1][i], grid[s + 1][i + 1], grid[s][i + 1])
            }
        }
        mb.smoothNormals()
        return mb.build()
    }

    /** Sculpted pointed Moon Knight hood enclosing sides/back/top with smooth rounded face opening. */
    fun buildHood(): GlMesh {
        val mb = Mb()
        val rows = 12; val cols = 28
        val grid = Array(rows + 1) { ShortArray(cols + 1) }
        for (r in 0..rows) {
            val t = r.toFloat() / rows
            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                val sx = -sin(phi); val sz = -cos(phi)
                val frontOpen = smoothStep(0.38f, 0.82f, sz)
                val yBot = -0.22f + frontOpen * 0.335f
                val browPeak = if (sz > 0f) sz * sz * 0.065f * t else 0f
                val yTop = 0.315f + browPeak
                val y = yBot + (yTop - yBot) * t
                val crownCurve = sqrt((1f - t * t * 0.94f).coerceAtLeast(0.01f))
                val rad = (0.282f - t * 0.020f) * crownCurve + 0.008f
                val zFrontPull = frontOpen * 0.035f * (1f - t * 0.35f)
                grid[r][c] = mb.v(sx * rad * 1.07f, y, sz * rad * 1.08f + zFrontPull - 0.018f, sx, t * 0.45f, sz, 0.5f, 0.5f)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.quad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        mb.smoothNormals()
        return mb.build()
    }

    /**
     * Sculpted inner golden-yellow blazing core for Ghost Rider's flame head (`sh267.original.jpeg`).
     * Wraps the ENTIRE crown, back, and sides tightly from jawline (-0.18) up to tall flames (+0.37),
     * leaving ONLY the white skull face cleanly framed straight forward (+Z).
     */
    fun buildGhostRiderFlamesInner(): GlMesh {
        val mb = Mb()
        val rows = 14; val cols = 32
        val grid = Array(rows + 1) { ShortArray(cols + 1) }
        for (r in 0..rows) {
            val t = r.toFloat() / rows
            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                val sx = -sin(phi); val sz = -cos(phi)
                val frontFace = smoothStep(0.38f, 0.80f, sz)
                // Side flames hug cheeks & jawline down to -0.18; front edge curves tightly across forehead (+0.13)
                val yBot = -0.185f + frontFace * 0.315f
                val lick =
                    0.048f * abs(sin(phi * 3.5f + 0.4f)) +
                    0.030f * abs(cos(phi * 7.0f - 0.8f))
                val centerPeak = if (t > 0.4f) 0.07f * (1f - abs(sx) * 0.7f) else 0f
                val yTop = 0.34f + lick + centerPeak
                val y = yBot + (yTop - yBot) * t
                val swirl = sin(phi * 6f + t * 5.2f) * 0.022f * (0.25f + 0.75f * t)
                val crownTaper = (1f - t.pow(1.65f) * 0.78f).coerceAtLeast(0.06f)
                val rad = (0.246f + 0.032f * sin(t * PI.toFloat()) + swirl) * crownTaper
                grid[r][c] = mb.v(
                    sx * rad * 1.07f,
                    y,
                    sz * rad * 1.06f - 0.015f,
                    sx, t * 0.55f, sz, 0.5f, 0.5f
                )
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.quad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        // Solid cap closing very top apex so zero pinhole shows from above
        val apex = mb.v(0f, 0.44f, -0.02f, 0f, 1f, 0f, 0.5f, 0.5f)
        for (c in 0 until cols) {
            mb.tri(grid[rows][c], grid[rows][c + 1], apex)
        }
        mb.smoothNormals()
        return mb.build()
    }

    /**
     * Translucent blazing orange sculpted outer flame mane for Ghost Rider (`sh267.original.jpeg`).
     * Encloses the ENTIRE top dome, back, and side cheeks down to jawline with swirling jagged tongues
     * rising gracefully into a central crown crest while framing ONLY the white skull face!
     */
    fun buildGhostRiderFlamesOuter(): GlMesh {
        val mb = Mb()
        val rows = 16; val cols = 36
        val grid = Array(rows + 1) { ShortArray(cols + 1) }
        for (r in 0..rows) {
            val t = r.toFloat() / rows
            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                val sx = -sin(phi); val sz = -cos(phi)
                val frontFace = smoothStep(0.36f, 0.78f, sz)
                // Cheek flames taper nicely down to chin corner (-0.205), arching tightly right above brow (+0.12)
                val yBot = -0.205f + frontFace * 0.325f
                // Dynamic swirling flame silhouette matching the molded translucent LEGO orange piece
                val wave1 = sin(phi * 5f + 0.3f) * 0.042f
                val wave2 = abs(sin(phi * 4.5f - 0.5f)) * 0.055f
                val wave3 = cos(phi * 9f + t * 4f) * 0.020f
                val mainCrest = (1f - abs(sx)).pow(1.4f) * 0.095f * (0.4f + 0.6f * (1f - frontFace * 0.3f))
                val yTop = 0.365f + wave1 + wave2 + mainCrest
                val y = yBot + (yTop - yBot) * t
                val swirl = sin(phi * 7f - t * 4.8f) * 0.026f + wave3
                val sideFlameBulge = (1f - frontFace * 0.65f) * 0.036f * sin(t * PI.toFloat())
                val crownTaper = (1f - t.pow(1.45f) * 0.84f).coerceAtLeast(0.05f)
                val rad = (0.268f + sideFlameBulge + swirl * (0.35f + 0.65f * t)) * crownTaper
                val zShift = -0.022f - t * 0.015f
                grid[r][c] = mb.v(
                    sx * rad * 1.12f,
                    y,
                    sz * rad * 1.10f + zShift,
                    sx, t * 0.65f, sz, 0.5f, 0.5f
                )
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.quad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        val apex = mb.v(0f, 0.495f, -0.035f, 0f, 1f, 0f, 0.5f, 0.5f)
        for (c in 0 until cols) {
            mb.tri(grid[rows][c], grid[rows][c + 1], apex)
        }
        mb.smoothNormals()
        return mb.build()
    }

    /** Rounded sculpted magenta helmet shell for Kang matching Kang_%283%29.webp reference. */
    fun buildKangHelmet(): GlMesh {
        val mb = Mb()
        val rows = 10; val cols = 28
        val grid = Array(rows + 1) { ShortArray(cols + 1) }
        for (r in 0..rows) {
            val t = r.toFloat() / rows
            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                val sx = -sin(phi); val sz = -cos(phi)
                val frontOpen = smoothStep(0.36f, 0.78f, sz)
                val yBot = -0.22f + frontOpen * 0.345f
                val yTop = 0.255f
                val y = yBot + (yTop - yBot) * t
                val crownCurve = sqrt((1f - t * t * 0.88f).coerceAtLeast(0.08f))
                val rad = (0.262f) * crownCurve
                grid[r][c] = mb.v(sx * rad * 1.05f, y, sz * rad * 1.06f - 0.01f, sx, t * 0.5f, sz, 0.5f, 0.5f)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.quad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        mb.smoothNormals()
        return mb.build()
    }

    /** Flared sculpted high collar for Doctor Strange's Cloak of Levitation. */
    fun buildHighCollar(): GlMesh {
        val mb = Mb()
        val rows = 5; val cols = 20
        val grid = Array(rows + 1) { ShortArray(cols + 1) }
        val startPhi = -PI.toFloat() * 0.68f
        val endPhi = PI.toFloat() * 0.68f
        for (r in 0..rows) {
            val t = r.toFloat() / rows
            for (c in 0..cols) {
                val phi = startPhi + (endPhi - startPhi) * (c.toFloat() / cols)
                // Centered around -Z back wrapping neatly to sides (+X/-X cheeks)
                val sx = sin(phi)
                val sz = -cos(phi)
                val sideRise = (1f - abs(sx) * 0.25f)
                val rad = 0.21f + t * 0.145f
                val y = t * 0.34f * sideRise - 0.02f
                grid[r][c] = mb.v(sx * rad * 1.15f, y, sz * rad * 0.92f - 0.02f, sx, 0.25f, sz, 0.5f, 0.5f)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.quad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        mb.smoothNormals()
        return mb.build()
    }

    /** Graceful curved trapezoidal LEGO minifigure cape hanging from neck back (y=0, z=0) down to calves. */
    fun buildCape(height: Float = 1.06f, topW: Float = 0.44f, botW: Float = 0.96f): GlMesh {
        val mb = Mb()
        val rows = 8; val cols = 8
        val grid = Array(rows + 1) { ShortArray(cols + 1) }
        for (r in 0..rows) {
            val t = r.toFloat() / rows // 0 = neck shoulders, 1 = bottom hem
            val y = -t * height
            val z = -0.02f - t * 0.26f - sin(t * PI.toFloat()) * 0.04f
            val hw = (topW + (botW - topW) * t) * 0.5f
            for (c in 0..cols) {
                val u = (c.toFloat() / cols) * 2f - 1f
                val x = u * hw
                val zCurve = z + u * u * (0.04f + t * 0.06f)
                mb.v(x, y, zCurve, u * 0.2f, 0.1f, -1f, c.toFloat() / cols, t).also { grid[r][c] = it }
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.quad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        mb.smoothNormals()
        return mb.build()
    }

    /** True sculpted crescent moon crest for Moon Knight's white hood forehead (faces +Z). */
    fun buildCrescent(): GlMesh {
        val mb = Mb()
        val segs = 16
        val outerR = 0.068f
        val innerOffY = 0.022f
        val hz = 0.014f
        for (i in 0 until segs) {
            val t0 = i.toFloat() / segs
            val t1 = (i + 1).toFloat() / segs
            val a0 = (-PI * 1.15 + t0 * (PI * 1.30)).toFloat()
            val a1 = (-PI * 1.15 + t1 * (PI * 1.30)).toFloat()
            val ox0 = cos(a0) * outerR; val oy0 = sin(a0) * outerR
            val ox1 = cos(a1) * outerR; val oy1 = sin(a1) * outerR
            val tip0 = sin(t0 * PI.toFloat())
            val tip1 = sin(t1 * PI.toFloat())
            val ix0 = ox0 * (1f - 0.14f * tip0); val iy0 = oy0 + innerOffY * tip0
            val ix1 = ox1 * (1f - 0.14f * tip1); val iy1 = oy1 + innerOffY * tip1
            // Front face (+Z)
            mb.flatQuad(ox0, oy0, hz, 0f, 0f, ox1, oy1, hz, 1f, 0f, ix1, iy1, hz, 1f, 1f, ix0, iy0, hz, 0f, 1f)
            // Back face (-Z)
            mb.flatQuad(ox1, oy1, -hz, 0f, 0f, ox0, oy0, -hz, 1f, 0f, ix0, iy0, -hz, 1f, 1f, ix1, iy1, -hz, 0f, 1f)
        }
        return mb.build()
    }

    /** Backwards bright yellow LEGO baseball cap for the Yellow Cap Girl citizen (`fort024.jpg`). */
    fun buildBackwardCap(): GlMesh {
        val mb = Mb()
        val rows = 8; val cols = 24
        val grid = Array(rows + 1) { ShortArray(cols + 1) }
        for (r in 0..rows) {
            val t = r.toFloat() / rows
            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                val sx = -sin(phi); val sz = -cos(phi)
                val crownCurve = sqrt((1f - t * t * 0.94f).coerceAtLeast(0.02f))
                val rad = 0.256f * crownCurve
                val y = 0.115f + t * 0.195f
                grid[r][c] = mb.v(sx * rad * 1.05f, y, sz * rad * 1.07f, sx, t * 0.55f, sz, 0.5f, 0.5f)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.quad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        // Backwards visor brim pointing straight back (-Z)
        val bw = 0.19f
        val yB = 0.120f
        val z0 = -0.20f; val z1 = -0.44f
        mb.flatQuad(-bw, yB, z0, 0f, 0f, bw, yB, z0, 1f, 0f, bw * 0.85f, yB - 0.025f, z1, 1f, 1f, -bw * 0.85f, yB - 0.025f, z1, 0f, 1f)
        mb.flatQuad(bw, yB - 0.022f, z0, 0f, 0f, -bw, yB - 0.022f, z0, 1f, 0f, -bw * 0.85f, yB - 0.045f, z1, 1f, 1f, bw * 0.85f, yB - 0.045f, z1, 0f, 1f)
        mb.smoothNormals()
        return mb.build()
    }

    /** Flowing sculpted brown braided pigtail draped forward over chest (`fort024.jpg`). */
    fun buildBraidedPigtail(side: Float): GlMesh {
        val mb = Mb()
        val segs = 12; val rings = 8
        val grid = Array(segs + 1) { ShortArray(rings + 1) }
        for (s in 0..segs) {
            val t = s.toFloat() / segs // 0 = ear temple, 1 = chest tip
            val cx = side * (0.21f + sin(t * PI.toFloat()) * 0.045f)
            val cy = 0.05f - t * 0.44f
            val cz = 0.02f + t * 0.14f + sin(t * 6f) * 0.012f
            val braidBump = 1f + 0.18f * abs(sin(t * 14f))
            val rad = (0.068f * (1f - t * 0.35f)) * braidBump
            for (i in 0..rings) {
                val phi = (i.toFloat() / rings) * (2f * PI.toFloat())
                grid[s][i] = mb.v(cx + cos(phi) * rad, cy, cz + sin(phi) * rad, cos(phi), 0f, sin(phi), 0.5f, 0.5f)
            }
        }
        for (s in 0 until segs) {
            for (i in 0 until rings) {
                mb.quad(grid[s][i], grid[s + 1][i], grid[s + 1][i + 1], grid[s][i + 1])
            }
        }
        mb.smoothNormals()
        return mb.build()
    }
}



