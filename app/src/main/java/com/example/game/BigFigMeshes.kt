package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Exact orthographic-turnaround sculpted LEGO BigFig base mesh suite.
 * Coordinates: +Y up (feet soles flat on y = 0.0), +Z forward, +X character left/right.
 * Total bare height ~1.84 units (hair cap rises to ~1.95).
 *
 * Key silhouette features matching the 4-view reference turnaround:
 *  - Massive hunched forward-leaning upper back & trapezius hump behind the recessed head
 *  - Crisp V-tapered torso with sculpted beveled pecs, 6-pack abs, spine trench & scapula ridges
 *  - Flat vertical shoulder pin-joint planes where the thick rounded arms sit flush
 *  - Wide sculpted pelvis with bold rounded rear glutes & diagonal front fold
 *  - Rigid crouched heroic stance legs (thighs forward, calves swept back, jagged torn cuffs)
 *  - Huge flat square-front blocky feet with 5 sculpted individual toes & 4 toe grooves
 *  - Huge curved muscular arms with crisp wrist seam & chunky octagonal C-grip LEGO hands
 *  - Layered shaggy sculpted BigFig hair cap with overlapping bangs and ragged back fringe
 */
object BigFigMeshes {

    private class MeshBuilder {
        val verts = ArrayList<Float>(8192)
        val inds = ArrayList<Short>(4096)

        fun addVert(
            x: Float, y: Float, z: Float,
            nx: Float, ny: Float, nz: Float,
            u: Float, v: Float
        ): Short {
            val idx = (verts.size / 8).toShort()
            verts.add(x); verts.add(y); verts.add(z)
            val l = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            verts.add(nx / l); verts.add(ny / l); verts.add(nz / l)
            verts.add(u); verts.add(v)
            return idx
        }

        fun addTri(a: Short, b: Short, c: Short) {
            inds.add(a); inds.add(b); inds.add(c)
        }

        fun addQuad(a: Short, b: Short, c: Short, d: Short) {
            inds.add(a); inds.add(b); inds.add(c)
            inds.add(a); inds.add(c); inds.add(d)
        }

        fun addFlatQuad(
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
            val a = addVert(x0, y0, z0, nx, ny, nz, u0, v0)
            val b = addVert(x1, y1, z1, nx, ny, nz, u1, v1)
            val c = addVert(x2, y2, z2, nx, ny, nz, u2, v2)
            val d = addVert(x3, y3, z3, nx, ny, nz, u3, v3)
            addQuad(a, b, c, d)
        }

        /** Recomputes smooth vertex normals across shared triangles (CCW winding outward). */
        fun recomputeNormals() {
            val vCount = verts.size / 8
            val accX = FloatArray(vCount)
            val accY = FloatArray(vCount)
            val accZ = FloatArray(vCount)
            var t = 0
            while (t < inds.size) {
                val ia = inds[t].toInt() and 0xFFFF
                val ib = inds[t + 1].toInt() and 0xFFFF
                val ic = inds[t + 2].toInt() and 0xFFFF
                val ax = verts[ia * 8]; val ay = verts[ia * 8 + 1]; val az = verts[ia * 8 + 2]
                val bx = verts[ib * 8]; val by = verts[ib * 8 + 1]; val bz = verts[ib * 8 + 2]
                val cx = verts[ic * 8]; val cy = verts[ic * 8 + 1]; val cz = verts[ic * 8 + 2]
                val e1x = bx - ax; val e1y = by - ay; val e1z = bz - az
                val e2x = cx - ax; val e2y = cy - ay; val e2z = cz - az
                val nx = e1y * e2z - e1z * e2y
                val ny = e1z * e2x - e1x * e2z
                val nz = e1x * e2y - e1y * e2x
                accX[ia] += nx; accY[ia] += ny; accZ[ia] += nz
                accX[ib] += nx; accY[ib] += ny; accZ[ib] += nz
                accX[ic] += nx; accY[ic] += ny; accZ[ic] += nz
                t += 3
            }
            for (i in 0 until vCount) {
                val l = sqrt(accX[i] * accX[i] + accY[i] * accY[i] + accZ[i] * accZ[i]).coerceAtLeast(1e-5f)
                verts[i * 8 + 3] = accX[i] / l
                verts[i * 8 + 4] = accY[i] / l
                verts[i * 8 + 5] = accZ[i] / l
            }
        }

        fun build(): GlMesh = GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    private fun clamp(v: Float, lo: Float, hi: Float): Float = max(lo, min(hi, v))
    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
    private fun smooth(edge0: Float, edge1: Float, x: Float): Float {
        val t = clamp((x - edge0) / (edge1 - edge0), 0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun bump(x: Float, cx: Float, rx: Float): Float {
        val d = abs(x - cx) / rx
        return if (d >= 1f) 0f else (1f - d * d).pow(1.4f)
    }

    /**
     * Sculpted BigFig torso in body space (y = 0.78 waist -> y = 1.56 trapezius collar).
     * Features massive hunched upper back, beveled flat pec slabs, 6-pack abs, spine furrow,
     * shoulder-blade diamond ridges, and flat vertical shoulder joint walls at x ≈ ±0.49.
     */
    fun buildTorso(): GlMesh {
        val mb = MeshBuilder()
        val rows = 26
        val cols = 40
        val yBot = 0.78f
        val yTop = 1.58f

        data class Profile(val t: Float, val halfW: Float, val zFront: Float, val zBack: Float, val flatSide: Float)
        val profs = arrayOf(
            Profile(0.00f, 0.305f, 0.21f, -0.22f, 0.15f), // Waist seam
            Profile(0.14f, 0.335f, 0.24f, -0.25f, 0.18f), // Lower abs
            Profile(0.32f, 0.405f, 0.29f, -0.32f, 0.35f), // Mid abs / lats sweep out
            Profile(0.54f, 0.485f, 0.34f, -0.40f, 0.85f), // Lower pecs / flat shoulder seat starts
            Profile(0.74f, 0.495f, 0.33f, -0.42f, 0.96f), // Full chest / shoulder pin zone
            Profile(0.88f, 0.420f, 0.25f, -0.37f, 0.60f), // Trapezius slope / hunched hump
            Profile(0.95f, 0.300f, 0.18f, -0.29f, 0.25f), // Collar ridge framing neck
            Profile(1.00f, 0.205f, 0.12f, -0.20f, 0.05f)  // Neck base seat
        )

        fun sampleProf(t: Float): Profile {
            for (i in 0 until profs.size - 1) {
                val a = profs[i]; val b = profs[i + 1]
                if (t in a.t..b.t) {
                    val k = smooth(a.t, b.t, t)
                    return Profile(
                        t,
                        lerp(a.halfW, b.halfW, k),
                        lerp(a.zFront, b.zFront, k),
                        lerp(a.zBack, b.zBack, k),
                        lerp(a.flatSide, b.flatSide, k)
                    )
                }
            }
            return profs.last()
        }

        val grid = Array(rows + 1) { ShortArray(cols + 1) }
        for (r in 0..rows) {
            val t = r.toFloat() / rows
            val p = sampleProf(t)
            val y = lerp(yBot, yTop, t)
            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                // phi=0 => +Z front, PI/2 => +X, PI => -Z back
                val sx = sin(phi)
                val sz = cos(phi)
                // Superellipse exponent flattens the shoulder sides slightly like real LEGO BigFig pin walls
                val sideExp = lerp(0.82f, 0.48f, p.flatSide)
                val signX = if (sx < 0f) -1f else 1f
                val signZ = if (sz < 0f) -1f else 1f
                val ex = signX * abs(sx).pow(sideExp)
                val ez = signZ * abs(sz).pow(0.72f)

                var x = ex * p.halfW
                val zMid = 0.5f * (p.zFront + p.zBack)
                val zRad = 0.5f * (p.zFront - p.zBack)
                var z = zMid + ez * zRad

                // Crisp flat vertical LEGO shoulder pin-joint cut walls on upper sides
                val shoulderMask = smooth(0.45f, 0.62f, t) * (1f - smooth(0.82f, 0.94f, t))
                if (abs(ex) > 0.88f && shoulderMask > 0.01f) {
                    x = lerp(x, signX * 0.495f, shoulderMask * 0.85f)
                }

                // === FRONT ANATOMY: crisp beveled pectorals + sternum + 6-pack abs ===
                if (sz > 0.15f) {
                    val fMask = smooth(0.15f, 0.50f, sz)
                    // Twin broad flat-beveled pectoral slabs
                    val pecY = smooth(0.46f, 0.56f, t) * (1f - smooth(0.78f, 0.89f, t))
                    val pecX = smooth(0.03f, 0.10f, abs(x)) * (1f - smooth(0.32f, 0.44f, abs(x)))
                    val pecRelief = pecX * pecY * 0.052f
                    // Deep sternum vertical trench
                    val sternum = bump(x, 0f, 0.048f) * smooth(0.44f, 0.52f, t) * (1f - smooth(0.80f, 0.90f, t)) * 0.034f
                    // 3 rows of sculpted 6-pack abs
                    val abMaskX = smooth(0.025f, 0.075f, abs(x)) * (1f - smooth(0.19f, 0.27f, abs(x)))
                    val abBands = bump(t, 0.14f, 0.07f) + bump(t, 0.28f, 0.07f) + bump(t, 0.41f, 0.07f)
                    val abRelief = abMaskX * abBands * 0.028f
                    val lineaAlba = bump(x, 0f, 0.035f) * smooth(0.04f, 0.12f, t) * (1f - smooth(0.42f, 0.50f, t)) * 0.016f
                    // Horizontal cut beneath pecs
                    val underPec = bump(t, 0.47f, 0.032f) * smooth(0.03f, 0.09f, abs(x)) * (1f - smooth(0.35f, 0.45f, abs(x))) * 0.024f

                    z += fMask * (pecRelief + abRelief - sternum - lineaAlba - underPec)
                }

                // === BACK ANATOMY: deep spine trench + V-shaped shoulder-blade facets + lats ===
                if (sz < -0.15f) {
                    val bMask = smooth(-0.15f, -0.52f, sz)
                    val spineTrench = bump(x, 0f, 0.065f) * smooth(0.06f, 0.20f, t) * (1f - smooth(0.82f, 0.96f, t)) * 0.048f
                    // Prominent upper angled scapula ridges (iconic from the back turnaround!)
                    val scapY = bump(t, 0.68f, 0.18f)
                    val scapX = bump(abs(x), 0.26f, 0.15f)
                    val scapRidge = scapX * scapY * 0.048f
                    // Lower V-shaped lat flare ridges sweeping down into waist
                    val latCenter = lerp(0.11f, 0.30f, clamp(t, 0f, 0.65f) / 0.65f)
                    val latRidge = bump(abs(x), latCenter, 0.10f) * smooth(0.12f, 0.28f, t) * (1f - smooth(0.62f, 0.78f, t)) * 0.028f

                    z -= bMask * (scapRidge + latRidge - spineTrench)
                }

                // Subtle neck hollow at top center front so recessed BigFig head nestles cleanly
                val neckHollow = smooth(0.84f, 1.0f, t) * smooth(-0.10f, 0.60f, sz) * bump(x, 0f, 0.24f)
                val finalY = y - neckHollow * 0.042f

                // UVs: map front panel cleanly across u=[0..1], v=[0..1]; back/sides sample safe edge corner (0.02, 0.96)
                val u: Float
                val v: Float
                if (sz > 0.28f && t < 0.92f) {
                    u = clamp(0.5f + x / 0.98f, 0.02f, 0.98f)
                    v = clamp(1f - t / 0.92f, 0.02f, 0.98f)
                } else {
                    u = 0.02f
                    v = 0.96f
                }
                grid[r][c] = mb.addVert(x, finalY, z, sx, 0f, sz, u, v)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val a = grid[r][c]
                val b = grid[r][c + 1]
                val d = grid[r + 1][c]
                val e = grid[r + 1][c + 1]
                mb.addQuad(a, b, e, d)
            }
        }
        // Bottom waist cap & top neck socket cap
        val botCenter = mb.addVert(0f, yBot, -0.01f, 0f, -1f, 0f, 0.02f, 0.96f)
        val topCenter = mb.addVert(0f, yTop - 0.05f, 0.02f, 0f, 1f, 0f, 0.02f, 0.96f)
        for (c in 0 until cols) {
            mb.addTri(botCenter, grid[0][c + 1], grid[0][c])
            mb.addTri(topCenter, grid[rows][c], grid[rows][c + 1])
        }
        mb.recomputeNormals()
        return mb.build()
    }

    /**
     * Sculpted BigFig pelvis/shorts block (y = 0.50 crouch V -> y = 0.80 waistband).
     * Features the iconic bold protruding rear glute curve & angled diagonal waist crease.
     */
    fun buildPelvis(): GlMesh {
        val mb = MeshBuilder()
        val rows = 14
        val cols = 32
        val yBot = 0.52f
        val yTop = 0.82f
        val grid = Array(rows + 1) { ShortArray(cols + 1) }

        for (r in 0..rows) {
            val t = r.toFloat() / rows
            val baseY = lerp(yBot, yTop, t)
            // Dramatic glute curve bulging backward around mid-pelvis (matches side turnaround!)
            val zBack = lerp(-0.22f, -0.36f, smooth(0.0f, 0.45f, t)) +
                smooth(0.55f, 1.0f, t) * 0.13f
            val zFront = lerp(0.14f, 0.23f, smooth(0.0f, 0.55f, t)) -
                smooth(0.75f, 1.0f, t) * 0.01f
            val halfW = lerp(0.16f, 0.335f, smooth(0.0f, 0.52f, t)) +
                smooth(0.52f, 1.0f, t) * 0.01f

            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                val sx = sin(phi)
                val sz = cos(phi)
                val signX = if (sx < 0f) -1f else 1f
                val signZ = if (sz < 0f) -1f else 1f
                val x = signX * abs(sx).pow(0.74f) * halfW
                val zMid = 0.5f * (zFront + zBack)
                val zRad = 0.5f * (zFront - zBack)
                var z = zMid + signZ * abs(sz).pow(0.74f) * zRad

                // Front diagonal fabric fold crease just under waistband
                val frontCrease = if (sz > 0.2f) {
                    bump(t, 0.62f - x * 0.26f, 0.12f) * smooth(0.2f, 0.6f, sz) * 0.022f
                } else 0f
                z += frontCrease

                // Subtle raised waistband lip
                val band = bump(t, 0.96f, 0.09f) * 0.016f
                z += signZ * band * abs(sz)

                val u = if (sz > 0.25f) clamp(0.5f + x / 0.72f, 0.04f, 0.96f) else 0.04f
                val v = if (sz > 0.25f) clamp(1f - t, 0.04f, 0.74f) else 0.50f
                grid[r][c] = mb.addVert(x, baseY, z, sx, 0f, sz, u, v)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.addQuad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        val botC = mb.addVert(0f, yBot, -0.02f, 0f, -1f, 0f, 0.04f, 0.50f)
        val topC = mb.addVert(0f, yTop, -0.01f, 0f, 1f, 0f, 0.04f, 0.50f)
        for (c in 0 until cols) {
            mb.addTri(botC, grid[0][c + 1], grid[0][c])
            mb.addTri(topC, grid[rows][c], grid[rows][c + 1])
        }
        mb.recomputeNormals()
        return mb.build()
    }

    /**
     * Upper sculpted shorts thigh with authentic jagged torn cuff lip!
     * Pivot is at hip center (0, 0, 0) in leg-local space (placed at x = side * 0.23, y = 0.68, z = -0.03).
     */
    fun buildLegShorts(side: Float): GlMesh {
        val mb = MeshBuilder()
        val rows = 10
        val cols = 24
        val grid = Array(rows + 1) { ShortArray(cols + 1) }

        for (r in 0..rows) {
            val t = r.toFloat() / rows // 0 = torn cuff bottom, 1 = hip socket top
            // Strong heroic crouch: thigh angles OUTWARD and FORWARD (exact side view!)
            val cx = side * lerp(0.18f, 0.01f, t)
            val cz = lerp(0.13f, -0.03f, t)
            val baseY = lerp(-0.31f, 0.08f, t)
            val rx = lerp(0.155f, 0.195f, smooth(0.0f, 0.7f, t))
            val rz = lerp(0.175f, 0.225f, smooth(0.0f, 0.7f, t))
            val cuffFlare = if (r == 0) 0.018f else if (r == 1) 0.022f else 0f

            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                val sx = sin(phi)
                val sz = cos(phi)
                val signX = if (sx < 0f) -1f else 1f
                val signZ = if (sz < 0f) -1f else 1f
                val ex = signX * abs(sx).pow(0.76f)
                val ez = signZ * abs(sz).pow(0.76f)

                // Jagged triangular torn cuff notches wrapping around bottom hem!
                val toothWave = abs(((c.toFloat() / cols * 6f) % 1f) * 2f - 1f) - 0.5f
                val tearDrop = (1f - smooth(0.0f, 0.45f, t)) * toothWave * 0.075f

                // Front knee-cap facet ridge protruding subtly
                val quadBulge = if (sz > 0.3f) smooth(0.3f, 0.8f, sz) * bump(t, 0.25f, 0.35f) * 0.032f else 0f
                val x = cx + ex * (rx + cuffFlare)
                val y = baseY + tearDrop
                val z = cz + ez * (rz + cuffFlare) + quadBulge

                val u = if (sz > 0.25f) {
                    val normX = (x * side) * 0.5f
                    if (side < 0f) clamp(0.18f + (0.2f - normX), 0.04f, 0.46f)
                    else clamp(0.82f - (0.2f - normX), 0.54f, 0.96f)
                } else 0.04f
                val v = if (sz > 0.25f) clamp(1f - t, 0.18f, 0.74f) else 0.50f
                grid[r][c] = mb.addVert(x, y, z, sx, 0f, sz, u, v)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.addQuad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        val botC = mb.addVert(side * 0.18f, -0.28f, 0.13f, 0f, -1f, 0f, 0.04f, 0.50f)
        val topC = mb.addVert(side * 0.01f, 0.08f, -0.03f, 0f, 1f, 0f, 0.04f, 0.50f)
        for (c in 0 until cols) {
            mb.addTri(botC, grid[0][c + 1], grid[0][c])
            mb.addTri(topC, grid[rows][c], grid[rows][c + 1])
        }
        mb.recomputeNormals()
        return mb.build()
    }

    /**
     * Lower bare rigid leg (knee/calf sweeping BACKWARD to heel) + HUGE flat square-front
     * blocky BigFig foot with 5 sculpted individual rounded toes & 4 real 3D toe grooves!
     * Pivot at hip center (0, 0, 0) in leg-local space; flat foot sole sits at y_local = -0.68.
     */
    fun buildLegLowerAndFoot(side: Float): GlMesh {
        val mb = MeshBuilder()
        // Part A: Curved muscular knee & backward-swept calf/ankle
        val rows = 10
        val cols = 22
        val grid = Array(rows + 1) { ShortArray(cols + 1) }
        for (r in 0..rows) {
            val t = r.toFloat() / rows // 0 = ankle top of foot (y=-0.56), 1 = inside shorts cuff (y=-0.20)
            val y = lerp(-0.56f, -0.20f, t)
            val cx = side * lerp(0.20f, 0.17f, t)
            // Dramatic S-curve: calf sweeps backward sharply from knee (z=+0.11) to heel (z=-0.06)!
            val cz = lerp(-0.07f, 0.11f, smooth(0.0f, 0.85f, t))
            val rx = lerp(0.145f, 0.142f, t)
            val rz = lerp(0.145f, 0.160f, t)

            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                val sx = sin(phi)
                val sz = cos(phi)
                val signX = if (sx < 0f) -1f else 1f
                val signZ = if (sz < 0f) -1f else 1f
                val x = cx + signX * abs(sx).pow(0.75f) * rx
                val z = cz + signZ * abs(sz).pow(0.75f) * rz
                grid[r][c] = mb.addVert(x, y, z, sx, 0f, sz, 0.5f, 0.5f)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.addQuad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        val topCap = mb.addVert(side * 0.17f, -0.20f, 0.11f, 0f, 1f, 0f, 0.5f, 0.5f)
        for (c in 0 until cols) {
            mb.addTri(topCap, grid[rows][c], grid[rows][c + 1])
        }
        mb.recomputeNormals()

        // Part B: Huge chunky flat square-front BigFig foot block (y = -0.68 sole -> y = -0.51 instep)
        val fx = side * 0.21f
        val hw = 0.185f
        val zBack = -0.22f
        val zMid = 0.13f
        val zToe = 0.34f
        val ySole = -0.68f
        val yBackTop = -0.52f
        val yToeTop = -0.585f

        val xL = fx - hw
        val xR = fx + hw

        // Main heel-to-arch block (flat crisp beveled brick silhouette matching turnaround!)
        // Bottom sole (flat y = -0.68)
        mb.addFlatQuad(xL, ySole, zBack, 0f, 0f, xR, ySole, zBack, 1f, 0f, xR, ySole, zToe, 1f, 1f, xL, ySole, zToe, 0f, 1f)
        // Rear heel face
        mb.addFlatQuad(xR, ySole, zBack, 0f, 0f, xL, ySole, zBack, 1f, 0f, xL, yBackTop, zBack, 1f, 1f, xR, yBackTop, zBack, 0f, 1f)
        // Left & right side walls (sloped instep profile!)
        mb.addFlatQuad(xL, ySole, zBack, 0f, 0f, xL, ySole, zToe, 1f, 0f, xL, yToeTop, zToe, 1f, 1f, xL, yBackTop, zBack, 0f, 1f)
        mb.addFlatQuad(xR, ySole, zToe, 0f, 0f, xR, ySole, zBack, 1f, 0f, xR, yBackTop, zBack, 1f, 1f, xR, yToeTop, zToe, 0f, 1f)
        // Sloped top instep bridge (normal +Y/+Z)
        mb.addFlatQuad(xL, yToeTop, zMid, 0f, 0f, xR, yToeTop, zMid, 1f, 0f, xR, yBackTop, zBack, 1f, 1f, xL, yBackTop, zBack, 0f, 1f)

        // 5 sculpted individual chunky rounded toes with real recessed vertical grooves across the front!
        val toeCount = 5
        val gap = 0.009f
        val fullW = hw * 2f
        val toeW = (fullW - gap * (toeCount - 1)) / toeCount
        val zRecess = zToe - 0.022f
        for (i in 0 until toeCount) {
            val tx0 = xL + i * (toeW + gap)
            val tx1 = tx0 + toeW
            val tTop = yToeTop - (if (i == 0 || i == 4) 0.008f else 0f)
            val tFront = zToe + (if (i == 2) 0.006f else 0f)
            // Toe front vertical face (+Z)
            mb.addFlatQuad(tx0, ySole, tFront, 0f, 0f, tx1, ySole, tFront, 1f, 0f, tx1, tTop, tFront, 1f, 1f, tx0, tTop, tFront, 0f, 1f)
            // Toe top flat-beveled pad (+Y)
            mb.addFlatQuad(tx0, tTop - 0.01f, tFront, 0f, 0f, tx1, tTop - 0.01f, tFront, 1f, 0f, tx1, tTop, zMid, 1f, 1f, tx0, tTop, zMid, 0f, 1f)
            // Left/right inner groove walls so shadow defines all 5 toes!
            mb.addFlatQuad(tx0, ySole, zRecess, 0f, 0f, tx0, ySole, tFront, 1f, 0f, tx0, tTop, tFront, 1f, 1f, tx0, tTop, zRecess, 0f, 1f)
            mb.addFlatQuad(tx1, ySole, tFront, 0f, 0f, tx1, ySole, zRecess, 1f, 0f, tx1, tTop, zRecess, 1f, 1f, tx1, tTop, tFront, 0f, 1f)
            // Darkened vertical slot floor between toes
            if (i < toeCount - 1) {
                val gx1 = tx1 + gap
                mb.addFlatQuad(tx1, ySole, zRecess, 0f, 0f, gx1, ySole, zRecess, 1f, 0f, gx1, tTop, zRecess, 1f, 1f, tx1, tTop, zRecess, 0f, 1f)
            }
        }
        return mb.build()
    }

    /**
     * Huge sculpted muscular BigFig arm with FLAT vertical inner shoulder pin cut face,
     * sweeping deltoid cap, heavy bicep/tricep, elbow chamfer, and crisp wrist seam at (side*0.24, -0.74, 0.22).
     */
    fun buildArm(side: Float): GlMesh {
        val mb = MeshBuilder()
        val rows = 20
        val cols = 26
        val grid = Array(rows + 1) { ShortArray(cols + 1) }

        data class ArmRing(val t: Float, val cx: Float, val cy: Float, val cz: Float, val rx: Float, val rz: Float)
        val rings = arrayOf(
            ArmRing(0.00f, side * 0.08f,  0.14f, -0.04f, 0.135f, 0.155f), // High deltoid top cap
            ArmRing(0.14f, side * 0.12f,  0.04f, -0.05f, 0.190f, 0.225f), // Upper shoulder dome
            ArmRing(0.32f, side * 0.16f, -0.14f, -0.04f, 0.200f, 0.240f), // Huge rounded bicep/tricep
            ArmRing(0.54f, side * 0.21f, -0.36f,  0.00f, 0.175f, 0.205f), // Lower bicep narrowing slightly at elbow
            ArmRing(0.76f, side * 0.24f, -0.56f,  0.09f, 0.195f, 0.220f), // Thick flared muscular forearm
            ArmRing(1.00f, side * 0.23f, -0.74f,  0.22f, 0.150f, 0.162f)  // Crisp circular wrist joint seam
        )

        fun sampleArm(t: Float): ArmRing {
            for (i in 0 until rings.size - 1) {
                val a = rings[i]; val b = rings[i + 1]
                if (t in a.t..b.t) {
                    val k = smooth(a.t, b.t, t)
                    return ArmRing(
                        t,
                        lerp(a.cx, b.cx, k), lerp(a.cy, b.cy, k), lerp(a.cz, b.cz, k),
                        lerp(a.rx, b.rx, k), lerp(a.rz, b.rz, k)
                    )
                }
            }
            return rings.last()
        }

        for (r in 0..rows) {
            val t = r.toFloat() / rows
            val a = sampleArm(t)
            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                val sx = sin(phi)
                val sz = cos(phi)
                val signX = if (sx < 0f) -1f else 1f
                val signZ = if (sz < 0f) -1f else 1f

                var x = a.cx + signX * abs(sx).pow(0.72f) * a.rx
                var z = a.cz + signZ * abs(sz).pow(0.72f) * a.rz

                // Flat vertical inner shoulder cut seam (exact flush LEGO pin joint!)
                val innerWall = smooth(0.0f, 0.55f, t) * (1f - smooth(0.55f, 0.72f, t))
                if (x * side < 0.01f && innerWall > 0.01f) {
                    x = lerp(x, side * 0.01f, innerWall * 0.96f)
                }

                // Slight elbow outer chamfer notch at rear
                if (sz < -0.25f) {
                    val elbowCut = bump(t, 0.55f, 0.08f) * smooth(-0.25f, -0.75f, sz) * 0.028f
                    z += elbowCut
                }

                grid[r][c] = mb.addVert(x, a.cy, z, sx, 0f, sz, 0.5f, 0.5f)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.addQuad(grid[r][c], grid[r + 1][c], grid[r + 1][c + 1], grid[r][c + 1])
            }
        }
        val topC = mb.addVert(side * 0.08f, 0.16f, -0.04f, 0f, 1f, 0f, 0.5f, 0.5f)
        val botC = mb.addVert(side * 0.23f, -0.74f, 0.22f, 0f, -1f, 0f, 0.5f, 0.5f)
        for (c in 0 until cols) {
            mb.addTri(topC, grid[0][c], grid[0][c + 1])
            mb.addTri(botC, grid[rows][c + 1], grid[rows][c])
        }
        mb.recomputeNormals()
        return mb.build()
    }

    /**
     * Massive chunky octagonal beveled LEGO BigFig C-grip hand with 4 distinct finger knuckles,
     * wrist collar bevel, and blocky inner thumb forming the classic C tool cavity.
     * Local origin sits directly at the wrist seam (0, 0, 0).
     */
    fun buildHand(side: Float): GlMesh {
        val mb = MeshBuilder()

        // 1. Thick octagonal beveled wrist collar cuff
        val wCols = 16
        val rTop = 0.145f; val rBot = 0.168f
        val y0 = 0.02f; val y1 = -0.10f
        val topRing = ShortArray(wCols + 1)
        val botRing = ShortArray(wCols + 1)
        for (i in 0..wCols) {
            val a = (i.toFloat() / wCols) * (2f * PI.toFloat())
            val sx = sin(a); val sz = cos(a)
            topRing[i] = mb.addVert(sx * rTop, y0, sz * rTop, sx, 0.2f, sz, 0.5f, 0.5f)
            botRing[i] = mb.addVert(sx * rBot, y1, sz * rBot, sx, 0f, sz, 0.5f, 0.5f)
        }
        val wCap = mb.addVert(0f, y0, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
        for (i in 0 until wCols) {
            mb.addQuad(topRing[i], botRing[i], botRing[i + 1], topRing[i + 1])
            mb.addTri(wCap, topRing[i], topRing[i + 1])
        }

        // 2. Chunky curved outer back-of-hand + 4 thick blocky curled knuckles opening INWARD (-side X)
        // Outer shell segments along C-arc in X-Y plane rotated slightly forward (+Z)
        val arcPts = arrayOf(
            // (x_rel_outer, y_rel) forming the big unmistakable LEGO BigFig C-fist
            floatArrayOf( 0.12f, -0.06f), // Wrist top outer
            floatArrayOf( 0.21f, -0.15f), // Knuckle back upper
            floatArrayOf( 0.22f, -0.29f), // Knuckle front ridge
            floatArrayOf( 0.12f, -0.41f), // Lower fingers outer
            floatArrayOf(-0.07f, -0.43f), // Bottom fingertips flat
            floatArrayOf(-0.14f, -0.34f), // Fingertip inner lip
            floatArrayOf(-0.01f, -0.32f), // Inner grip cavity bottom
            floatArrayOf( 0.08f, -0.26f), // Inner grip cavity back
            floatArrayOf( 0.06f, -0.15f), // Inner grip cavity top
            floatArrayOf(-0.07f, -0.13f), // Thumb inner tip
            floatArrayOf(-0.11f, -0.07f), // Thumb top lip
            floatArrayOf( 0.02f, -0.04f)  // Thumb base
        )
        val halfD = 0.175f
        val n = arcPts.size
        // Build 3 slightly spaced knuckle bands across Z with crisp shallow grooves between fingers!
        val bandZ = arrayOf(
            floatArrayOf(-halfD, -0.062f),
            floatArrayOf(-0.052f, 0.052f),
            floatArrayOf(0.062f, halfD)
        )
        for (bi in bandZ.indices) {
            val z0 = bandZ[bi][0]
            val z1 = bandZ[bi][1]
            for (i in 0 until n) {
                val p0 = arcPts[i]
                val p1 = arcPts[(i + 1) % n]
                val x0 = side * p0[0]; val y0p = p0[1]
                val x1 = side * p1[0]; val y1p = p1[1]
                if (side > 0f) {
                    mb.addFlatQuad(x0, y0p, z1, 0f, 0f, x1, y1p, z1, 1f, 0f, x1, y1p, z0, 1f, 1f, x0, y0p, z0, 0f, 1f)
                } else {
                    mb.addFlatQuad(x0, y0p, z0, 0f, 0f, x1, y1p, z0, 1f, 0f, x1, y1p, z1, 1f, 1f, x0, y0p, z1, 0f, 1f)
                }
            }
            // Side caps for crisp beveled finger walls
            val cx = side * 0.05f
            val cy = -0.24f
            for (zSide in 0..1) {
                val zs = if (zSide == 0) z0 else z1
                val nz = if (zSide == 0) -1f else 1f
                val ctr = mb.addVert(cx, cy, zs, 0f, 0f, nz, 0.5f, 0.5f)
                for (i in 0 until n) {
                    val a = arcPts[i]
                    val b = arcPts[(i + 1) % n]
                    val va = mb.addVert(side * a[0], a[1], zs, 0f, 0f, nz, 0.5f, 0.5f)
                    val vb = mb.addVert(side * b[0], b[1], zs, 0f, 0f, nz, 0.5f, 0.5f)
                    if ((side > 0f) xor (zSide == 1)) mb.addTri(ctr, va, vb) else mb.addTri(ctr, vb, va)
                }
            }
        }
        // Solid inner palm bridge filling the grooves slightly inside so no see-through slots appear
        val pxMin = min(side * 0.02f, side * 0.16f)
        val pxMax = max(side * 0.02f, side * 0.16f)
        // Back face (-Z)
        mb.addFlatQuad(pxMax, -0.39f, -halfD + 0.01f, 0f, 0f, pxMin, -0.39f, -halfD + 0.01f, 1f, 0f, pxMin, -0.09f, -halfD + 0.01f, 1f, 1f, pxMax, -0.09f, -halfD + 0.01f, 0f, 1f)
        // Front face (+Z)
        mb.addFlatQuad(pxMin, -0.39f, halfD - 0.01f, 0f, 0f, pxMax, -0.39f, halfD - 0.01f, 1f, 0f, pxMax, -0.09f, halfD - 0.01f, 1f, 1f, pxMin, -0.09f, halfD - 0.01f, 0f, 1f)

        return mb.build()
    }

    /**
     * Squat recessed rounded-cylinder LEGO BigFig head with crisp planar-projected front UVs
     * so face textures stay 100% centered and undistorted! Origin sits at head center.
     */
    fun buildHead(): GlMesh {
        val mb = MeshBuilder()
        val rows = 14
        val cols = 28
        val prof = arrayOf(
            floatArrayOf(0.00f, -0.195f, 0.01f),
            floatArrayOf(0.14f, -0.185f, 0.15f),
            floatArrayOf(0.28f, -0.145f, 0.21f),
            floatArrayOf(0.45f, -0.050f, 0.222f),
            floatArrayOf(0.68f,  0.070f, 0.222f),
            floatArrayOf(0.86f,  0.165f, 0.205f),
            floatArrayOf(0.95f,  0.205f, 0.15f),
            floatArrayOf(1.00f,  0.215f, 0.01f)
        )
        fun sampleR(t: Float): Pair<Float, Float> {
            for (i in 0 until prof.size - 1) {
                val a = prof[i]; val b = prof[i + 1]
                if (t in a[0]..b[0]) {
                    val k = smooth(a[0], b[0], t)
                    return Pair(lerp(a[1], b[1], k), lerp(a[2], b[2], k))
                }
            }
            return Pair(0.215f, 0.01f)
        }

        val grid = Array(rows + 1) { ShortArray(cols + 1) }
        for (r in 0..rows) {
            val t = r.toFloat() / rows
            val (y, rad) = sampleR(t)
            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                val sx = sin(phi)
                val sz = cos(phi)
                val x = sx * rad
                val z = sz * rad
                val u: Float
                val v: Float
                if (sz > 0.18f && r in 1 until rows) {
                    u = clamp(0.5f + x / (0.222f * 1.92f), 0.03f, 0.97f)
                    v = clamp(1f - (y + 0.175f) / 0.365f, 0.03f, 0.97f)
                } else {
                    u = 0.03f
                    v = 0.50f
                }
                grid[r][c] = mb.addVert(x, y, z, sx, 0f, sz, u, v)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.addQuad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        mb.recomputeNormals()
        return mb.build()
    }

    /**
     * Exact sculpted shaggy layered LEGO BigFig hair cap from the 4-view turnaround!
     * Smooth dome crown with overlapping carved spiky fringe bangs across the forehead,
     * tapered side locks, and jagged layered back nape fringe.
     */
    fun buildHair(): GlMesh {
        val mb = MeshBuilder()
        val rows = 14
        val cols = 34
        val grid = Array(rows + 1) { ShortArray(cols + 1) }

        for (r in 0..rows) {
            val t = r.toFloat() / rows // 0 = hanging ragged tips, 1 = top crown
            for (c in 0..cols) {
                val phi = (c.toFloat() / cols) * (2f * PI.toFloat())
                val sx = sin(phi)
                val sz = cos(phi)
                val isFront = sz > 0.35f
                // High crown dome tapering slightly toward back neck
                val baseRad = lerp(0.258f, 0.01f, t.pow(1.65f))
                val lockWave = abs(sin(phi * 9f)) * 0.55f + abs(cos(phi * 5f + 0.4f)) * 0.45f
                // Strands carve crisp sculpted vertical locks around the whole hairpiece!
                val lockRelief = (1f - smooth(0.45f, 0.96f, t)) * (lockWave - 0.35f) * 0.036f
                // Longer draping fringe over sides & back; higher forehead bangs opening in front
                val edgeDrop = if (isFront) {
                    0.075f + (1f - lockWave) * 0.065f
                } else {
                    -0.065f + (1f - lockWave) * 0.055f
                }
                val yLow = lerp(0.0f, edgeDrop, 1f)
                val y = lerp(yLow, 0.31f, smooth(0.0f, 1.0f, t).pow(0.85f))
                val rad = baseRad + lockRelief + (if (r in 1..4) 0.018f else 0f)
                val x = sx * rad * 1.04f
                val z = sz * rad * 1.06f - 0.025f
                grid[r][c] = mb.addVert(x, y, z, sx, t, sz, 0.5f, 0.5f)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                mb.addQuad(grid[r][c], grid[r][c + 1], grid[r + 1][c + 1], grid[r + 1][c])
            }
        }
        // Darkened interior base cap so looking slightly up never reveals gaps
        val baseC = mb.addVert(0f, 0.08f, -0.02f, 0f, -1f, 0f, 0.5f, 0.5f)
        for (c in 0 until cols) {
            mb.addTri(baseC, grid[0][c + 1], grid[0][c])
        }
        mb.recomputeNormals()
        return mb.build()
    }
}
