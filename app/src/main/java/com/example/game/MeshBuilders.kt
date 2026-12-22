package com.example.game

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GlMesh(
    vertices: FloatArray,
    indices: ShortArray,
    dynamic: Boolean = false
) {
    val vertexCount: Int = vertices.size / 8
    val indexCount: Int = indices.size
    val vboId: Int
    val iboId: Int

    init {
        val vBuf: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(vertices); position(0)
            }
        val iBuf: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                put(indices); position(0)
            }
        val buffers = IntArray(2)
        GLES20.glGenBuffers(2, buffers, 0)
        vboId = buffers[0]
        iboId = buffers[1]
        val usage = if (dynamic) GLES20.GL_DYNAMIC_DRAW else GLES20.GL_STATIC_DRAW
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, usage)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, iBuf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    /** Fast zero-allocation GPU vertex buffer update for skinned/animated GLB submeshes. */
    fun updateVertices(vBuf: FloatBuffer, floatCount: Int) {
        vBuf.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, floatCount * 4, vBuf)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun drawLit(aPos: Int, aNorm: Int, aUv: Int) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        val stride = 8 * 4
        if (aPos >= 0) {
            GLES20.glEnableVertexAttribArray(aPos)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, 0)
        }
        if (aNorm >= 0) {
            GLES20.glEnableVertexAttribArray(aNorm)
            GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)
        }
        if (aUv >= 0) {
            GLES20.glEnableVertexAttribArray(aUv)
            GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, stride, 6 * 4)
        }
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun drawPosUv(aPos: Int, aUv: Int) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        val stride = 8 * 4
        if (aPos >= 0) {
            GLES20.glEnableVertexAttribArray(aPos)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, 0)
        }
        if (aUv >= 0) {
            GLES20.glEnableVertexAttribArray(aUv)
            GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, stride, 6 * 4)
        }
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun release() {
        val b = intArrayOf(vboId, iboId)
        GLES20.glDeleteBuffers(2, b, 0)
    }
}

object MeshBuilders {

    /** Unit cube centered at origin (-0.5..0.5) with per-face normals & clean UVs */
    fun buildBox(): GlMesh {
        val v = floatArrayOf(
            // Front (+Z)
            -0.5f, -0.5f,  0.5f,  0f,  0f,  1f,  0f, 1f,
             0.5f, -0.5f,  0.5f,  0f,  0f,  1f,  1f, 1f,
             0.5f,  0.5f,  0.5f,  0f,  0f,  1f,  1f, 0f,
            -0.5f,  0.5f,  0.5f,  0f,  0f,  1f,  0f, 0f,
            // Back (-Z)
             0.5f, -0.5f, -0.5f,  0f,  0f, -1f,  0f, 1f,
            -0.5f, -0.5f, -0.5f,  0f,  0f, -1f,  1f, 1f,
            -0.5f,  0.5f, -0.5f,  0f,  0f, -1f,  1f, 0f,
             0.5f,  0.5f, -0.5f,  0f,  0f, -1f,  0f, 0f,
            // Right (+X)
             0.5f, -0.5f,  0.5f,  1f,  0f,  0f,  0f, 1f,
             0.5f, -0.5f, -0.5f,  1f,  0f,  0f,  1f, 1f,
             0.5f,  0.5f, -0.5f,  1f,  0f,  0f,  1f, 0f,
             0.5f,  0.5f,  0.5f,  1f,  0f,  0f,  0f, 0f,
            // Left (-X)
            -0.5f, -0.5f, -0.5f, -1f,  0f,  0f,  0f, 1f,
            -0.5f, -0.5f,  0.5f, -1f,  0f,  0f,  1f, 1f,
            -0.5f,  0.5f,  0.5f, -1f,  0f,  0f,  1f, 0f,
            -0.5f,  0.5f, -0.5f, -1f,  0f,  0f,  0f, 0f,
            // Top (+Y)
            -0.5f,  0.5f,  0.5f,  0f,  1f,  0f,  0f, 1f,
             0.5f,  0.5f,  0.5f,  0f,  1f,  0f,  1f, 1f,
             0.5f,  0.5f, -0.5f,  0f,  1f,  0f,  1f, 0f,
            -0.5f,  0.5f, -0.5f,  0f,  1f,  0f,  0f, 0f,
            // Bottom (-Y)
            -0.5f, -0.5f, -0.5f,  0f, -1f,  0f,  0f, 1f,
             0.5f, -0.5f, -0.5f,  0f, -1f,  0f,  1f, 1f,
             0.5f, -0.5f,  0.5f,  0f, -1f,  0f,  1f, 0f,
            -0.5f, -0.5f,  0.5f,  0f, -1f,  0f,  0f, 0f
        )
        val idx = ShortArray(36)
        for (f in 0 until 6) {
            val base = (f * 4).toShort()
            val o = f * 6
            idx[o] = base
            idx[o + 1] = (base + 1).toShort()
            idx[o + 2] = (base + 2).toShort()
            idx[o + 3] = base
            idx[o + 4] = (base + 2).toShort()
            idx[o + 5] = (base + 3).toShort()
        }
        return GlMesh(v, idx)
    }

    /** Flat XZ quad on Y=0, size 1x1 centered at origin */
    fun buildGroundQuad(): GlMesh {
        val v = floatArrayOf(
            -0.5f, 0f,  0.5f, 0f, 1f, 0f, 0f, 1f,
             0.5f, 0f,  0.5f, 0f, 1f, 0f, 1f, 1f,
             0.5f, 0f, -0.5f, 0f, 1f, 0f, 1f, 0f,
            -0.5f, 0f, -0.5f, 0f, 1f, 0f, 0f, 0f
        )
        val idx = shortArrayOf(0, 1, 2, 0, 2, 3)
        return GlMesh(v, idx)
    }

    /** Vertical XY quad facing +Z, size 1x1 centered at origin (billboards & halos) */
    fun buildBillboardQuad(): GlMesh {
        val v = floatArrayOf(
            -0.5f, -0.5f, 0f, 0f, 0f, 1f, 0f, 1f,
             0.5f, -0.5f, 0f, 0f, 0f, 1f, 1f, 1f,
             0.5f,  0.5f, 0f, 0f, 0f, 1f, 1f, 0f,
            -0.5f,  0.5f, 0f, 0f, 0f, 1f, 0f, 0f
        )
        val idx = shortArrayOf(0, 1, 2, 0, 2, 3)
        return GlMesh(v, idx)
    }

    /** Smooth UV sphere of radius 1 (used for colliding planet, Spider-Man head/joints, rifts, sky dome) */
    fun buildSphere(stacks: Int, slices: Int, invertNormals: Boolean = false): GlMesh {
        val verts = ArrayList<Float>((stacks + 1) * (slices + 1) * 8)
        val inds = ArrayList<Short>(stacks * slices * 6)
        for (i in 0..stacks) {
            val v = i.toFloat() / stacks
            val phi = v * PI
            val y = cos(phi).toFloat()
            val r = sin(phi).toFloat()
            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val theta = u * 2.0 * PI
                val x = (r * sin(theta)).toFloat()
                val z = (r * cos(theta)).toFloat()
                val nSign = if (invertNormals) -1f else 1f
                verts.add(x); verts.add(y); verts.add(z)
                verts.add(x * nSign); verts.add(y * nSign); verts.add(z * nSign)
                verts.add(u); verts.add(v)
            }
        }
        val row = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * row + j).toShort()
                val b = ((i + 1) * row + j).toShort()
                val c = ((i + 1) * row + j + 1).toShort()
                val d = (i * row + j + 1).toShort()
                if (invertNormals) {
                    inds.add(a); inds.add(c); inds.add(b)
                    inds.add(a); inds.add(d); inds.add(c)
                } else {
                    inds.add(a); inds.add(b); inds.add(c)
                    inds.add(a); inds.add(c); inds.add(d)
                }
            }
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /** Vertical tapered cylinder aligned along Y in [-0.5..0.5], useful for limbs, web strands, pillars */
    fun buildCylinder(slices: Int = 12, topRadius: Float = 0.5f, bottomRadius: Float = 0.5f): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        for (ring in 0..1) {
            val y = if (ring == 0) -0.5f else 0.5f
            val r = if (ring == 0) bottomRadius else topRadius
            val v = if (ring == 0) 1f else 0f
            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val theta = u * 2.0 * PI
                val cx = sin(theta).toFloat()
                val cz = cos(theta).toFloat()
                verts.add(cx * r); verts.add(y); verts.add(cz * r)
                verts.add(cx); verts.add(0f); verts.add(cz)
                verts.add(u); verts.add(v)
            }
        }
        val row = slices + 1
        for (j in 0 until slices) {
            val a = j.toShort()
            val b = (row + j).toShort()
            val c = (row + j + 1).toShort()
            val d = (j + 1).toShort()
            inds.add(a); inds.add(d); inds.add(c)
            inds.add(a); inds.add(c); inds.add(b)
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /** Solid hexagonal prism aligned on Y in [-0.5..0.5], used for the hexagonal Doomsday bomb */
    fun buildHexPrism(): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        val sides = 6
        // Side faces
        for (i in 0 until sides) {
            val a0 = (i * 2.0 * PI / sides).toFloat()
            val a1 = ((i + 1) * 2.0 * PI / sides).toFloat()
            val x0 = sin(a0) * 0.5f; val z0 = cos(a0) * 0.5f
            val x1 = sin(a1) * 0.5f; val z1 = cos(a1) * 0.5f
            val nx = sin((a0 + a1) * 0.5f)
            val nz = cos((a0 + a1) * 0.5f)
            val base = (verts.size / 8).toShort()
            verts.addAll(listOf(x0, -0.5f, z0, nx, 0f, nz, 0f, 1f))
            verts.addAll(listOf(x1, -0.5f, z1, nx, 0f, nz, 1f, 1f))
            verts.addAll(listOf(x1,  0.5f, z1, nx, 0f, nz, 1f, 0f))
            verts.addAll(listOf(x0,  0.5f, z0, nx, 0f, nz, 0f, 0f))
            inds.addAll(listOf(base, (base + 1).toShort(), (base + 2).toShort(), base, (base + 2).toShort(), (base + 3).toShort()))
        }
        // Top cap (+Y)
        val topCenter = (verts.size / 8).toShort()
        verts.addAll(listOf(0f, 0.5f, 0f, 0f, 1f, 0f, 0.5f, 0.5f))
        for (i in 0..sides) {
            val a = (i * 2.0 * PI / sides).toFloat()
            verts.addAll(listOf(sin(a) * 0.5f, 0.5f, cos(a) * 0.5f, 0f, 1f, 0f, 0.5f, 0.5f))
        }
        for (i in 0 until sides) {
            inds.addAll(listOf(topCenter, (topCenter + 1 + i).toShort(), (topCenter + 2 + i).toShort()))
        }
        // Bottom cap (-Y)
        val botCenter = (verts.size / 8).toShort()
        verts.addAll(listOf(0f, -0.5f, 0f, 0f, -1f, 0f, 0.5f, 0.5f))
        for (i in 0..sides) {
            val a = (i * 2.0 * PI / sides).toFloat()
            verts.addAll(listOf(sin(a) * 0.5f, -0.5f, cos(a) * 0.5f, 0f, -1f, 0f, 0.5f, 0.5f))
        }
        for (i in 0 until sides) {
            inds.addAll(listOf(botCenter, (botCenter + 2 + i).toShort(), (botCenter + 1 + i).toShort()))
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /**
     * Minifigure trapezoidal torso centered vertically at Y in [-h/2..+h/2].
     * Front (+Z) maps to atlas u=[0..0.5], Back (-Z) maps to atlas u=[0.5..1.0],
     * sides/top/bottom sample the solid crimson corner at (0.02, 0.02).
     */
    fun buildMinifigTorso(
        topW: Float = 0.48f,
        botW: Float = 0.62f,
        h: Float = 0.54f,
        d: Float = 0.30f
    ): GlMesh {
        val tw = topW * 0.5f; val bw = botW * 0.5f
        val hy = h * 0.5f; val hz = d * 0.5f
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()

        fun addQuad(
            x0: Float, y0: Float, z0: Float, u0: Float, v0: Float,
            x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
            x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
            x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            val base = (verts.size / 8).toShort()
            verts.addAll(listOf(x0, y0, z0, nx, ny, nz, u0, v0))
            verts.addAll(listOf(x1, y1, z1, nx, ny, nz, u1, v1))
            verts.addAll(listOf(x2, y2, z2, nx, ny, nz, u2, v2))
            verts.addAll(listOf(x3, y3, z3, nx, ny, nz, u3, v3))
            inds.addAll(listOf(base, (base + 1).toShort(), (base + 2).toShort(), base, (base + 2).toShort(), (base + 3).toShort()))
        }

        // Front (+Z) -> u in [0.005..0.495]
        addQuad(
            -bw, -hy, hz, 0.005f, 0.995f,
             bw, -hy, hz, 0.495f, 0.995f,
             tw,  hy, hz, 0.495f, 0.005f,
            -tw,  hy, hz, 0.005f, 0.005f,
            0f, 0f, 1f
        )
        // Back (-Z) -> u in [0.505..0.995]
        addQuad(
             bw, -hy, -hz, 0.505f, 0.995f,
            -bw, -hy, -hz, 0.995f, 0.995f,
            -tw,  hy, -hz, 0.995f, 0.005f,
             tw,  hy, -hz, 0.505f, 0.005f,
            0f, 0f, -1f
        )
        // Solid crimson sample for side/top/bottom faces
        val su = 0.02f; val sv = 0.02f
        val slopeX = hy; val slopeY = (bw - tw)
        val sl = kotlin.math.sqrt(slopeX * slopeX + slopeY * slopeY).coerceAtLeast(0.01f)
        val snx = slopeX / sl; val sny = slopeY / sl
        // Right (+X)
        addQuad(
            bw, -hy,  hz, su, sv,
            bw, -hy, -hz, su, sv,
            tw,  hy, -hz, su, sv,
            tw,  hy,  hz, su, sv,
            snx, sny, 0f
        )
        // Left (-X)
        addQuad(
            -bw, -hy, -hz, su, sv,
            -bw, -hy,  hz, su, sv,
            -tw,  hy,  hz, su, sv,
            -tw,  hy, -hz, su, sv,
            -snx, sny, 0f
        )
        // Top (+Y)
        addQuad(
            -tw, hy,  hz, su, sv,
             tw, hy,  hz, su, sv,
             tw, hy, -hz, su, sv,
            -tw, hy, -hz, su, sv,
            0f, 1f, 0f
        )
        // Bottom (-Y)
        addQuad(
            -bw, -hy, -hz, su, sv,
             bw, -hy, -hz, su, sv,
             bw, -hy,  hz, su, sv,
            -bw, -hy,  hz, su, sv,
            0f, -1f, 0f
        )
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /**
     * Iconic minifigure cylindrical head with chamfered top/bottom shoulders, neck ring, and top stud.
     * UV center (u=0.5) faces +Z straight forward so eyes land cleanly on the front face.
     */
    fun buildMinifigHead(slices: Int = 22): GlMesh {
        // Profile rings: (radius, y, vTex) from top stud down to bottom neck
        val profile = arrayOf(
            floatArrayOf(0.001f, 0.27f, 0.00f),
            floatArrayOf(0.115f, 0.27f, 0.02f),
            floatArrayOf(0.115f, 0.19f, 0.08f),
            floatArrayOf(0.165f, 0.185f, 0.12f),
            floatArrayOf(0.215f, 0.145f, 0.19f),
            floatArrayOf(0.220f, 0.02f, 0.44f),
            floatArrayOf(0.220f, -0.105f, 0.69f),
            floatArrayOf(0.205f, -0.160f, 0.80f),
            floatArrayOf(0.155f, -0.195f, 0.90f),
            floatArrayOf(0.140f, -0.245f, 0.98f),
            floatArrayOf(0.001f, -0.245f, 1.00f)
        )
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        val rings = profile.size
        for (i in 0 until rings) {
            val r = profile[i][0]
            val y = profile[i][1]
            val v = profile[i][2]
            // Approximate outward radial/vertical normal
            val pPrev = profile[(i - 1).coerceAtLeast(0)]
            val pNext = profile[(i + 1).coerceAtMost(rings - 1)]
            val dr = pNext[0] - pPrev[0]
            val dy = pNext[1] - pPrev[1]
            // Normal perpendicular to profile tangent (pointing outward)
            var nr = -dy
            var ny = dr
            val nLen = kotlin.math.sqrt(nr * nr + ny * ny).coerceAtLeast(0.0001f)
            nr /= nLen; ny /= nLen
            if (i == 0) { nr = 0f; ny = 1f }
            if (i == rings - 1) { nr = 0f; ny = -1f }

            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val theta = (u * 2.0 * PI).toFloat()
                // u=0.5 => theta=PI => (0, +r) = +Z front face!
                val sx = -sin(theta)
                val sz = -cos(theta)
                verts.add(sx * r); verts.add(y); verts.add(sz * r)
                verts.add(sx * nr); verts.add(ny); verts.add(sz * nr)
                verts.add(u); verts.add(v)
            }
        }
        val row = slices + 1
        for (i in 0 until rings - 1) {
            for (j in 0 until slices) {
                val a = (i * row + j).toShort()
                val b = ((i + 1) * row + j).toShort()
                val c = ((i + 1) * row + j + 1).toShort()
                val d = (i * row + j + 1).toShort()
                inds.add(a); inds.add(b); inds.add(c)
                inds.add(a); inds.add(c); inds.add(d)
            }
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /** C-shaped extruded minifigure gripping claw centered at wrist top, opening forward (+Z) */
    fun buildMinifigHand(): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        val segs = 12
        val outerR = 0.115f
        val innerR = 0.068f
        val halfThick = 0.055f
        // Arc from +55° around back to +305° (leaving crisp open C facing +Y/+Z!)
        val startA = (55.0 * PI / 180.0).toFloat()
        val endA = (305.0 * PI / 180.0).toFloat()

        fun addQuad(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            val base = (verts.size / 8).toShort()
            verts.addAll(listOf(x0, y0, z0, nx, ny, nz, 0.5f, 0.5f))
            verts.addAll(listOf(x1, y1, z1, nx, ny, nz, 0.5f, 0.5f))
            verts.addAll(listOf(x2, y2, z2, nx, ny, nz, 0.5f, 0.5f))
            verts.addAll(listOf(x3, y3, z3, nx, ny, nz, 0.5f, 0.5f))
            inds.addAll(listOf(base, (base + 1).toShort(), (base + 2).toShort(), base, (base + 2).toShort(), (base + 3).toShort()))
        }

        for (i in 0 until segs) {
            val a0 = startA + (endA - startA) * (i.toFloat() / segs)
            val a1 = startA + (endA - startA) * ((i + 1).toFloat() / segs)
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val cm = cos((a0 + a1) * 0.5f); val sm = sin((a0 + a1) * 0.5f)
            // C ring lies in YZ plane, thickness along X
            val yo0 = s0 * outerR; val zo0 = c0 * outerR
            val yo1 = s1 * outerR; val zo1 = c1 * outerR
            val yi0 = s0 * innerR; val zi0 = c0 * innerR
            val yi1 = s1 * innerR; val zi1 = c1 * innerR

            // Outer rim
            addQuad(-halfThick, yo0, zo0, halfThick, yo0, zo0, halfThick, yo1, zo1, -halfThick, yo1, zo1, 0f, sm, cm)
            // Inner rim
            addQuad(halfThick, yi0, zi0, -halfThick, yi0, zi0, -halfThick, yi1, zi1, halfThick, yi1, zi1, 0f, -sm, -cm)
            // +X side cap
            addQuad(halfThick, yi0, zi0, halfThick, yi1, zi1, halfThick, yo1, zo1, halfThick, yo0, zo0, 1f, 0f, 0f)
            // -X side cap
            addQuad(-halfThick, yo0, zo0, -halfThick, yo1, zo1, -halfThick, yi1, zi1, -halfThick, yi0, zi0, -1f, 0f, 0f)
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /**
     * Articulated minifigure single leg extending down from hip pivot (y=0) to foot sole (y=-0.62).
     * Uses a 512x256 atlas: Front (+Z) maps to u=[0..0.5], Back (-Z) maps to u=[0.5..1.0].
     * Solid crimson toe/sole samples (0.02, 0.96); solid dark navy hip/sides sample (0.02, 0.04).
     */
    fun buildMinifigLeg(w: Float = 0.255f, h: Float = 0.62f, d: Float = 0.24f): GlMesh {
        val hw = w * 0.5f; val hd = d * 0.5f
        val topY = 0.04f; val botY = -h
        val toeZ = hd + 0.095f; val toeTopY = botY + 0.145f
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()

        fun addQuad(
            x0: Float, y0: Float, z0: Float, u0: Float, v0: Float,
            x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
            x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
            x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            val base = (verts.size / 8).toShort()
            verts.addAll(listOf(x0, y0, z0, nx, ny, nz, u0, v0))
            verts.addAll(listOf(x1, y1, z1, nx, ny, nz, u1, v1))
            verts.addAll(listOf(x2, y2, z2, nx, ny, nz, u2, v2))
            verts.addAll(listOf(x3, y3, z3, nx, ny, nz, u3, v3))
            inds.addAll(listOf(base, (base + 1).toShort(), (base + 2).toShort(), base, (base + 2).toShort(), (base + 3).toShort()))
        }

        // Front (+Z) -> atlas [0.005..0.495]
        addQuad(
            -hw, botY, hd, 0.005f, 0.995f,
             hw, botY, hd, 0.495f, 0.995f,
             hw, topY, hd, 0.495f, 0.005f,
            -hw, topY, hd, 0.005f, 0.005f,
            0f, 0f, 1f
        )
        // Back (-Z) -> atlas [0.505..0.995]
        addQuad(
             hw, botY, -hd, 0.505f, 0.995f,
            -hw, botY, -hd, 0.995f, 0.995f,
            -hw, topY, -hd, 0.995f, 0.005f,
             hw, topY, -hd, 0.505f, 0.005f,
            0f, 0f, -1f
        )
        // Sides (+X / -X) split navy upper thigh & red lower boot
        val splitY = botY + (topY - botY) * 0.42f
        val nu = 0.02f; val nv = 0.04f
        val ru = 0.02f; val rv = 0.96f
        // Right upper navy / lower red
        addQuad(hw, splitY, hd, nu, nv, hw, splitY, -hd, nu, nv, hw, topY, -hd, nu, nv, hw, topY, hd, nu, nv, 1f, 0f, 0f)
        addQuad(hw, botY, hd, ru, rv, hw, botY, -hd, ru, rv, hw, splitY, -hd, ru, rv, hw, splitY, hd, ru, rv, 1f, 0f, 0f)
        // Left upper navy / lower red
        addQuad(-hw, splitY, -hd, nu, nv, -hw, splitY, hd, nu, nv, -hw, topY, hd, nu, nv, -hw, topY, -hd, nu, nv, -1f, 0f, 0f)
        addQuad(-hw, botY, -hd, ru, rv, -hw, botY, hd, ru, rv, -hw, splitY, hd, ru, rv, -hw, splitY, -hd, ru, rv, -1f, 0f, 0f)
        // Top navy cap
        addQuad(-hw, topY, hd, nu, nv, hw, topY, hd, nu, nv, hw, topY, -hd, nu, nv, -hw, topY, -hd, nu, nv, 0f, 1f, 0f)
        // Bottom sole (red)
        addQuad(-hw, botY, -hd, ru, rv, hw, botY, -hd, ru, rv, hw, botY, toeZ, ru, rv, -hw, botY, toeZ, ru, rv, 0f, -1f, 0f)

        // Protruding red minifigure toe box pointing +Z forward!
        addQuad(-hw, botY, toeZ, ru, rv, hw, botY, toeZ, ru, rv, hw, toeTopY, toeZ, ru, rv, -hw, toeTopY, toeZ, ru, rv, 0f, 0f, 1f)
        addQuad(-hw, toeTopY, toeZ, ru, rv, hw, toeTopY, toeZ, ru, rv, hw, toeTopY, hd, ru, rv, -hw, toeTopY, hd, ru, rv, 0f, 1f, 0f)
        addQuad(hw, botY, toeZ, ru, rv, hw, botY, hd, ru, rv, hw, toeTopY, hd, ru, rv, hw, toeTopY, toeZ, ru, rv, 1f, 0f, 0f)
        addQuad(-hw, botY, hd, ru, rv, -hw, botY, toeZ, ru, rv, -hw, toeTopY, toeZ, ru, rv, -hw, toeTopY, hd, ru, rv, -1f, 0f, 0f)

        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /**
     * Sculpted jet-black Wolverine minifigure hairpiece:
     * Full rounded crown wrapping around the back & sides, widow's-peak brow ridge on +Z,
     * and sharp flared upward/outward winged side tufts matching the 4-angle reference.
     * Local origin aligns directly with buildMinifigHead() origin (y=0 center).
     */
    fun buildWolverineHair(): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        val stacks = 9
        val slices = 22

        for (i in 0..stacks) {
            val v = i.toFloat() / stacks // 0 = top crown, 1 = bottom rim
            val phi = v * (PI.toFloat() * 0.62f)
            val baseY = 0.04f + cos(phi) * 0.27f
            val baseR = 0.01f + sin(phi) * 0.245f

            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val theta = (u * 2.0 * PI).toFloat()
                // u=0.5 => theta=PI => +Z front face!
                val sx = -sin(theta)
                val sz = -cos(theta)

                // Sculpted iconic flared winged horns peaking high on left (-X) and right (+X)
                val sideFactor = kotlin.math.abs(sx) // 1 at sides, 0 at front/back
                val topBand = (1f - v * 1.45f).coerceIn(0f, 1f)
                val frontFlare = ((sz + 0.55f) / 1.55f).coerceIn(0.25f, 1f)
                val wingR = sideFactor * sideFactor * topBand * 0.145f * frontFlare
                val wingY = sideFactor * topBand * 0.095f * frontFlare

                // Ridged comb texture along upper crown (subtle horizontal hair grooves)
                val ridge = kotlin.math.sin(u * 24f * PI.toFloat()) * 0.008f * topBand * (0.4f + sideFactor * 0.6f)

                var r = baseR + wingR + ridge
                var y = baseY + wingY

                // Keep front face completely open for eyes/nose/stubble while forming a sharp widow's peak
                if (sz > 0.35f) {
                    val fMask = ((sz - 0.35f) / 0.65f).coerceIn(0f, 1f)
                    val widowPeak = (1f - kotlin.math.abs(sx) * 2.5f).coerceIn(0f, 1f)
                    val minFrontY = 0.105f - widowPeak * 0.068f
                    if (y < minFrontY) {
                        y = minFrontY
                        r *= 1f - fMask * 0.08f
                    }
                    // Flatten front forehead overhang slightly forward
                    r += fMask * 0.015f
                }

                // Sweep lower back hair cleanly down behind the head nape
                if (sz < -0.1f && v > 0.55f) {
                    val bDrop = ((v - 0.55f) / 0.45f) * ((-sz - 0.1f) / 0.9f).coerceIn(0f, 1f)
                    y -= bDrop * 0.13f
                    r += bDrop * 0.015f
                }

                // Tuck side hair slightly inward above the ears/sideburns so face stays clear
                if (v > 0.65f && sz > -0.2f && sz <= 0.35f) {
                    r -= (v - 0.65f) * 0.06f
                }

                val px = sx * r
                val pz = sz * r
                // Approximate smooth outward normal
                var nx = sx * 0.92f
                var ny = (cos(phi) * 0.85f + wingY * 2.2f)
                var nz = sz * 0.92f
                val nl = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
                nx /= nl; ny /= nl; nz /= nl

                verts.add(px); verts.add(y); verts.add(pz)
                verts.add(nx); verts.add(ny); verts.add(nz)
                verts.add(u); verts.add(v)
            }
        }
        val row = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * row + j).toShort()
                val b = ((i + 1) * row + j).toShort()
                val c = ((i + 1) * row + j + 1).toShort()
                val d = (i * row + j + 1).toShort()
                inds.add(a); inds.add(b); inds.add(c)
                inds.add(a); inds.add(c); inds.add(d)
            }
        }

        // Solid inner underside cap so low-angle shots never see inside the hair shell
        val bottomRingStart = stacks * row
        val centerIdx = (verts.size / 8).toShort()
        verts.addAll(listOf(0f, 0.02f, -0.02f, 0f, -1f, 0f, 0.5f, 0.5f))
        for (j in 0 until slices) {
            val b0 = (bottomRingStart + j).toShort()
            val b1 = (bottomRingStart + j + 1).toShort()
            inds.add(centerIdx); inds.add(b1); inds.add(b0)
        }

        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /**
     * Thick slightly curved metallic adamantium claw blade extending forward (+Z) and slightly down (-Y).
     * Mirrors the chunky curved rake-claw silhouette visible in the Wolverine side screenshots.
     */
    fun buildWolverineClaw(): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        val segs = 5
        // Spine points: (z, y, halfHeight, halfThick) curving smoothly forward & downward
        val spine = arrayOf(
            floatArrayOf(0.00f,  0.03f, 0.026f, 0.017f),
            floatArrayOf(0.11f,  0.01f, 0.025f, 0.016f),
            floatArrayOf(0.24f, -0.05f, 0.023f, 0.014f),
            floatArrayOf(0.36f, -0.15f, 0.020f, 0.012f),
            floatArrayOf(0.46f, -0.27f, 0.015f, 0.009f),
            floatArrayOf(0.53f, -0.37f, 0.005f, 0.004f)
        )

        fun addQuad(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            val base = (verts.size / 8).toShort()
            verts.addAll(listOf(x0, y0, z0, nx, ny, nz, 0.5f, 0.5f))
            verts.addAll(listOf(x1, y1, z1, nx, ny, nz, 0.5f, 0.5f))
            verts.addAll(listOf(x2, y2, z2, nx, ny, nz, 0.5f, 0.5f))
            verts.addAll(listOf(x3, y3, z3, nx, ny, nz, 0.5f, 0.5f))
            inds.addAll(listOf(base, (base + 1).toShort(), (base + 2).toShort(), base, (base + 2).toShort(), (base + 3).toShort()))
        }

        for (i in 0 until segs) {
            val p0 = spine[i]; val p1 = spine[i + 1]
            val z0 = p0[0]; val y0 = p0[1]; val hh0 = p0[2]; val ht0 = p0[3]
            val z1 = p1[0]; val y1 = p1[1]; val hh1 = p1[2]; val ht1 = p1[3]

            // Top spine edge (+Y/+Z outward)
            addQuad( ht0, y0 + hh0, z0, -ht0, y0 + hh0, z0, -ht1, y1 + hh1, z1,  ht1, y1 + hh1, z1,  0f, 0.85f, 0.52f)
            // Bottom inner blade edge (-Y/-Z outward)
            addQuad(-ht0, y0 - hh0, z0,  ht0, y0 - hh0, z0,  ht1, y1 - hh1, z1, -ht1, y1 - hh1, z1,  0f, -0.85f, -0.52f)
            // Right flat metallic side (+X outward)
            addQuad( ht0, y0 + hh0, z0,  ht1, y1 + hh1, z1,  ht1, y1 - hh1, z1,  ht0, y0 - hh0, z0,  1f, 0f, 0f)
            // Left flat metallic side (-X outward)
            addQuad(-ht0, y0 - hh0, z0, -ht1, y1 - hh1, z1, -ht1, y1 + hh1, z1, -ht0, y0 + hh0, z0, -1f, 0f, 0f)
        }
        // Back base cap (-Z outward)
        val b = spine[0]
        addQuad( b[3], b[1] - b[2], b[0], -b[3], b[1] - b[2], b[0], -b[3], b[1] + b[2], b[0],  b[3], b[1] + b[2], b[0], 0f, 0f, -1f)
        // Sharp tip cap (+Z outward)
        val t = spine[segs]
        addQuad(-t[3], t[1] - t[2], t[0],  t[3], t[1] - t[2], t[0],  t[3], t[1] + t[2], t[0], -t[3], t[1] + t[2], t[0], 0f, -0.6f, 0.8f)

        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /**
     * Sculpted silver-white swept-back Magneto minifigure hairpiece matching the 2-angle reference:
     * Wide wavy crown rising in sculpted ribs, horizontal swept grooves on both temples,
     * open brow framing the stern older face on +Z, and full ribbed vertical sweep down the back.
     */
    fun buildMagnetoHair(): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        val stacks = 10
        val slices = 24

        for (i in 0..stacks) {
            val v = i.toFloat() / stacks // 0 = crown center, 1 = bottom rim
            val phi = v * (PI.toFloat() * 0.62f)
            val baseY = 0.04f + cos(phi) * 0.255f
            val baseR = 0.01f + sin(phi) * 0.242f

            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val theta = (u * 2.0 * PI).toFloat()
                // u=0.5 => theta=PI => +Z front face!
                val sx = -sin(theta)
                val sz = -cos(theta)

                val sideFactor = kotlin.math.abs(sx)
                val topBand = (1f - v * 1.15f).coerceIn(0f, 1f)
                // Flared wide silver mane at upper sides and swept volume
                val wingR = sideFactor * (0.045f + 0.068f * topBand) * (1f - v * 0.35f)
                val wingY = topBand * (0.045f + sideFactor * 0.032f)

                // Deep horizontal swept-back temple ridges (iconic Magneto hair grooves!)
                val templeWave = kotlin.math.sin(v * 20f) * 0.016f * sideFactor * (if (v in 0.20f..0.88f) 1f else 0f)
                // Soft vertical sculpted locks along crown & back
                val crownLocks = kotlin.math.cos(u * 18f * PI.toFloat()) * 0.009f * (0.4f + (1f - sideFactor) * 0.6f) * topBand

                var r = baseR + wingR + templeWave + crownLocks
                var y = baseY + wingY

                // Keep front face completely open above forehead wrinkles
                if (sz > 0.32f) {
                    val fMask = ((sz - 0.32f) / 0.68f).coerceIn(0f, 1f)
                    val minFrontY = 0.115f
                    if (y < minFrontY) {
                        y = minFrontY
                        r *= 1f - fMask * 0.08f
                    }
                    r += fMask * 0.018f
                }

                // Sweep lower back hair cleanly down behind head nape
                if (sz < -0.15f && v > 0.55f) {
                    val bDrop = ((v - 0.55f) / 0.45f) * ((-sz - 0.15f) / 0.85f).coerceIn(0f, 1f)
                    y -= bDrop * 0.11f
                    r += bDrop * 0.012f
                }

                val px = sx * r
                val pz = sz * r
                var nx = sx * 0.92f
                var ny = cos(phi) * 0.85f + wingY * 2f
                var nz = sz * 0.92f
                val nl = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
                nx /= nl; ny /= nl; nz /= nl

                verts.add(px); verts.add(y); verts.add(pz)
                verts.add(nx); verts.add(ny); verts.add(nz)
                verts.add(u); verts.add(v)
            }
        }
        val row = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * row + j).toShort()
                val b = ((i + 1) * row + j).toShort()
                val c = ((i + 1) * row + j + 1).toShort()
                val d = (i * row + j + 1).toShort()
                inds.add(a); inds.add(b); inds.add(c)
                inds.add(a); inds.add(c); inds.add(d)
            }
        }
        val bottomRingStart = stacks * row
        val centerIdx = (verts.size / 8).toShort()
        verts.addAll(listOf(0f, 0.02f, -0.02f, 0f, -1f, 0f, 0.5f, 0.5f))
        for (j in 0 until slices) {
            val b0 = (bottomRingStart + j).toShort()
            val b1 = (bottomRingStart + j + 1).toShort()
            inds.add(centerIdx); inds.add(b1); inds.add(b0)
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /**
     * Wide dramatic flared bell-shaped Magneto minifigure cape attached at collar (y=0 top).
     * Gently wraps forward around both shoulders and curves dramatically downward/outward behind the figure!
     * Double-sided solid thin shell so both front inner view and back outer view shade cleanly with culling enabled.
     */
    fun buildMagnetoCape(): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        val rows = 8
        val cols = 12
        val halfThick = 0.018f

        fun samplePoint(rFrac: Float, cFrac: Float): FloatArray {
            // cFrac in [-1..+1] across width, rFrac in [0..1] from collar down past knees
            val halfW = 0.34f + rFrac * 0.56f
            val x = cFrac * halfW
            val y = -rFrac * 1.18f + (1f - cFrac * cFrac) * 0.03f * (1f - rFrac)
            // Dramatic curved bell arch wrapping lightly forward around shoulders, billowing backward below
            val archZ = (cFrac * cFrac) * (0.14f + rFrac * 0.16f)
            val sweepZ = -0.15f - rFrac * 0.18f - (1f - cFrac * cFrac) * rFrac * 0.06f
            val z = sweepZ + archZ
            return floatArrayOf(x, y, z)
        }

        val stride = cols + 1
        // Outer back shell (-Z outward)
        for (r in 0..rows) {
            val rf = r.toFloat() / rows
            for (c in 0..cols) {
                val cf = (c.toFloat() / cols) * 2f - 1f
                val p = samplePoint(rf, cf)
                val nx = cf * 0.42f
                val ny = 0.18f
                val nz = -0.89f
                verts.addAll(listOf(p[0], p[1], p[2] - halfThick, nx, ny, nz, (cf + 1f) * 0.5f, rf))
            }
        }
        // Inner front shell (+Z outward)
        val innerOffset = ((rows + 1) * stride).toShort()
        for (r in 0..rows) {
            val rf = r.toFloat() / rows
            for (c in 0..cols) {
                val cf = (c.toFloat() / cols) * 2f - 1f
                val p = samplePoint(rf, cf)
                val nx = -cf * 0.42f
                val ny = -0.10f
                val nz = 0.90f
                verts.addAll(listOf(p[0], p[1], p[2] + halfThick, nx, ny, nz, (cf + 1f) * 0.5f, rf))
            }
        }

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                // Outer back (-Z facing): going down then +X should yield -Z normal
                val a = (r * stride + c).toShort()
                val b = ((r + 1) * stride + c).toShort()
                val d = (r * stride + c + 1).toShort()
                val e = ((r + 1) * stride + c + 1).toShort()
                inds.addAll(listOf(a, d, e, a, e, b))

                // Inner front (+Z facing): reverse winding
                val ia = (innerOffset + a).toShort()
                val ib = (innerOffset + b).toShort()
                val id = (innerOffset + d).toShort()
                val ie = (innerOffset + e).toShort()
                inds.addAll(listOf(ia, ib, ie, ia, ie, id))
            }
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /**
     * Iconic hyperbolic concave-tapered Baxter Building glass shaft (Image 2).
     * Local y spans [0..1] scaled by tower height, with clean UVs for cerulean glass grid.
     * Supports lower shaft & upper crown bands so the open sky-deck cutout stays genuinely open!
     */
    fun buildBaxterSection(y0: Float, y1: Float, halfWidthAt: (Float) -> Float, halfDepthAt: (Float) -> Float, segs: Int = 10): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()

        fun addQuad(
            x0: Float, py0: Float, z0: Float, u0: Float, v0: Float,
            x1: Float, py1: Float, z1: Float, u1: Float, v1: Float,
            x2: Float, py2: Float, z2: Float, u2: Float, v2: Float,
            x3: Float, py3: Float, z3: Float, u3: Float, v3: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            val b = (verts.size / 8).toShort()
            verts.addAll(listOf(x0, py0, z0, nx, ny, nz, u0, v0))
            verts.addAll(listOf(x1, py1, z1, nx, ny, nz, u1, v1))
            verts.addAll(listOf(x2, py2, z2, nx, ny, nz, u2, v2))
            verts.addAll(listOf(x3, py3, z3, nx, ny, nz, u3, v3))
            inds.addAll(listOf(b, (b + 1).toShort(), (b + 2).toShort(), b, (b + 2).toShort(), (b + 3).toShort()))
        }

        for (i in 0 until segs) {
            val t0 = y0 + (y1 - y0) * (i.toFloat() / segs)
            val t1 = y0 + (y1 - y0) * ((i + 1).toFloat() / segs)
            val w0 = halfWidthAt(t0); val w1 = halfWidthAt(t1)
            val d0 = halfDepthAt(t0); val d1 = halfDepthAt(t1)
            val v0 = 1f - t0; val v1 = 1f - t1
            val slopeX = (w0 - w1) * 0.45f
            val slopeZ = (d0 - d1) * 0.45f
            val nl = kotlin.math.sqrt(1f + slopeX * slopeX + slopeZ * slopeZ)

            // Front (+Z)
            addQuad(-w0, t0, d0, 0f, v0, w0, t0, d0, 1f, v0, w1, t1, d1, 1f, v1, -w1, t1, d1, 0f, v1, 0f, slopeZ / nl, 1f / nl)
            // Back (-Z)
            addQuad(w0, t0, -d0, 0f, v0, -w0, t0, -d0, 1f, v0, -w1, t1, -d1, 1f, v1, w1, t1, -d1, 0f, v1, 0f, slopeZ / nl, -1f / nl)
            // Right (+X)
            addQuad(w0, t0, d0, 0f, v0, w0, t0, -d0, 0.5f, v0, w1, t1, -d1, 0.5f, v1, w1, t1, d1, 0f, v1, 1f / nl, slopeX / nl, 0f)
            // Left (-X)
            addQuad(-w0, t0, -d0, 0f, v0, -w0, t0, d0, 0.5f, v0, -w1, t1, d1, 0.5f, v1, -w1, t1, -d1, 0f, v1, -1f / nl, slopeX / nl, 0f)
        }
        // Top & bottom caps
        val wt = halfWidthAt(y1); val dt = halfDepthAt(y1)
        val wb = halfWidthAt(y0); val db = halfDepthAt(y0)
        addQuad(-wt, y1, dt, 0f, 1f, wt, y1, dt, 1f, 1f, wt, y1, -dt, 1f, 0f, -wt, y1, -dt, 0f, 0f, 0f, 1f, 0f)
        addQuad(-wb, y0, -db, 0f, 1f, wb, y0, -db, 1f, 1f, wb, y0, db, 1f, 0f, -wb, y0, db, 0f, 0f, 0f, -1f, 0f)
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /** Sleek curved metallic silver outer wing fin running full height along +X (mirror X=-1 for left fin) */
    fun buildBaxterSideFin(halfWidthAt: (Float) -> Float, halfDepthAt: (Float) -> Float, segs: Int = 18): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()

        fun addQuad(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            val b = (verts.size / 8).toShort()
            verts.addAll(listOf(x0, y0, z0, nx, ny, nz, 0.5f, 0.5f))
            verts.addAll(listOf(x1, y1, z1, nx, ny, nz, 0.5f, 0.5f))
            verts.addAll(listOf(x2, y2, z2, nx, ny, nz, 0.5f, 0.5f))
            verts.addAll(listOf(x3, y3, z3, nx, ny, nz, 0.5f, 0.5f))
            inds.addAll(listOf(b, (b + 1).toShort(), (b + 2).toShort(), b, (b + 2).toShort(), (b + 3).toShort()))
        }

        for (i in 0 until segs) {
            val t0 = i.toFloat() / segs
            val t1 = (i + 1).toFloat() / segs
            val in0 = halfWidthAt(t0) - 0.008f; val in1 = halfWidthAt(t1) - 0.008f
            val thick0 = 0.068f * (1f - t0 * 0.68f); val thick1 = 0.068f * (1f - t1 * 0.68f)
            val out0 = in0 + thick0; val out1 = in1 + thick1
            val d0 = halfDepthAt(t0) + 0.016f; val d1 = halfDepthAt(t1) + 0.016f
            // Upper tip gracefully tapers higher than the curved glass crown!
            val y0 = t0; val y1 = t1

            // Front (+Z)
            addQuad(in0, y0, d0, out0, y0, d0, out1, y1, d1, in1, y1, d1, 0f, 0f, 1f)
            // Back (-Z)
            addQuad(out0, y0, -d0, in0, y0, -d0, in1, y1, -d1, out1, y1, -d1, 0f, 0f, -1f)
            // Outer (+X)
            addQuad(out0, y0, d0, out0, y0, -d0, out1, y1, -d1, out1, y1, d1, 1f, 0.1f, 0f)
            // Inner (-X)
            addQuad(in0, y0, -d0, in0, y0, d0, in1, y1, d1, in1, y1, -d1, -1f, 0f, 0f)
        }
        // Pointed upper spire tip cap
        val topX = halfWidthAt(1f)
        val topD = halfDepthAt(1f) + 0.01f
        addQuad(topX - 0.008f, 1f, topD, topX + 0.022f, 1f, topD, topX + 0.006f, 1.075f, 0f, topX - 0.008f, 1.075f, 0f, 0f, 0.4f, 0.9f)
        addQuad(topX + 0.022f, 1f, -topD, topX - 0.008f, 1f, -topD, topX - 0.008f, 1.075f, 0f, topX + 0.006f, 1.075f, 0f, 0f, 0.4f, -0.9f)
        addQuad(topX + 0.022f, 1f, topD, topX + 0.022f, 1f, -topD, topX + 0.006f, 1.075f, 0f, topX + 0.006f, 1.075f, 0f, 0.9f, 0.4f, 0f)
        addQuad(topX - 0.008f, 1f, -topD, topX - 0.008f, 1f, topD, topX - 0.008f, 1.075f, 0f, topX - 0.008f, 1.075f, 0f, -1f, 0f, 0f)
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /** Full 360-degree torus ring lying in XY plane (for Baxter Building circular "4" logo frame) */
    fun buildTorusRing(majorR: Float = 0.88f, minorR: Float = 0.085f, majorSegs: Int = 24, minorSegs: Int = 10): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        for (i in 0..majorSegs) {
            val u = (i.toFloat() / majorSegs) * 2f * PI.toFloat()
            val cu = cos(u); val su = sin(u)
            for (j in 0..minorSegs) {
                val v = (j.toFloat() / minorSegs) * 2f * PI.toFloat()
                val cv = cos(v); val sv = sin(v)
                val r = majorR + minorR * cv
                val x = r * cu
                val y = r * su
                val z = minorR * sv
                val nx = cv * cu
                val ny = cv * su
                val nz = sv
                verts.addAll(listOf(x, y, z, nx, ny, nz, i.toFloat() / majorSegs, j.toFloat() / minorSegs))
            }
        }
        val stride = minorSegs + 1
        for (i in 0 until majorSegs) {
            for (j in 0 until minorSegs) {
                val a = (i * stride + j).toShort()
                val b = ((i + 1) * stride + j).toShort()
                val c = ((i + 1) * stride + j + 1).toShort()
                val d = (i * stride + j + 1).toShort()
                inds.addAll(listOf(a, b, c, a, c, d))
            }
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /**
     * Iconic mid-century suspended white funnel fireplace hood (Image 1).
     * Local y=0 sits flush on top of the walnut drum base, sweeping gracefully up into a narrow chimney tube at y=1.
     */
    fun buildFunnelFireplace(slices: Int = 24, stacks: Int = 10): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        for (i in 0..stacks) {
            val t = i.toFloat() / stacks // 0 = wide bottom hood, 1 = narrow ceiling pipe
            val r = 0.22f + 0.78f * Math.pow((1f - t).toDouble(), 2.35).toFloat()
            val y = t
            val dr = -0.78f * 2.35f * Math.pow((1f - t).toDouble(), 1.35).toFloat()
            val ny = (-dr).coerceAtLeast(0.08f)
            val nl = kotlin.math.sqrt(1f + ny * ny)
            for (j in 0..slices) {
                val a = (j.toFloat() / slices) * 2f * PI.toFloat()
                val ca = cos(a); val sa = sin(a)
                verts.addAll(listOf(ca * r, y, sa * r, ca / nl, ny / nl, sa / nl, j.toFloat() / slices, 1f - t))
            }
        }
        val stride = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * stride + j).toShort()
                val b = ((i + 1) * stride + j).toShort()
                val c = ((i + 1) * stride + j + 1).toShort()
                val d = (i * stride + j + 1).toShort()
                inds.addAll(listOf(a, d, c, a, c, b))
            }
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /** Sleek curved mid-century sectional arc segment (used for Baxter Penthouse sofa & vaulted wood ceiling) */
    fun buildCurvedWallArc(
        innerR: Float,
        outerR: Float,
        startDeg: Float,
        endDeg: Float,
        height: Float,
        segs: Int = 18
    ): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        fun addQuad(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            val b = (verts.size / 8).toShort()
            verts.addAll(listOf(x0, y0, z0, nx, ny, nz, 0f, 1f))
            verts.addAll(listOf(x1, y1, z1, nx, ny, nz, 1f, 1f))
            verts.addAll(listOf(x2, y2, z2, nx, ny, nz, 1f, 0f))
            verts.addAll(listOf(x3, y3, z3, nx, ny, nz, 0f, 0f))
            inds.addAll(listOf(b, (b + 1).toShort(), (b + 2).toShort(), b, (b + 2).toShort(), (b + 3).toShort()))
        }

        for (i in 0 until segs) {
            val a0 = (startDeg + (endDeg - startDeg) * (i.toFloat() / segs)) * (PI.toFloat() / 180f)
            val a1 = (startDeg + (endDeg - startDeg) * ((i + 1).toFloat() / segs)) * (PI.toFloat() / 180f)
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val cm = cos((a0 + a1) * 0.5f); val sm = sin((a0 + a1) * 0.5f)
            // Outer face
            addQuad(c0 * outerR, 0f, s0 * outerR, c1 * outerR, 0f, s1 * outerR, c1 * outerR, height, s1 * outerR, c0 * outerR, height, s0 * outerR, cm, 0f, sm)
            // Inner face
            addQuad(c1 * innerR, 0f, s1 * innerR, c0 * innerR, 0f, s0 * innerR, c0 * innerR, height, s0 * innerR, c1 * innerR, height, s1 * innerR, -cm, 0f, -sm)
            // Top cap
            addQuad(c0 * innerR, height, s0 * innerR, c1 * innerR, height, s1 * innerR, c1 * outerR, height, s1 * outerR, c0 * outerR, height, s0 * outerR, 0f, 1f, 0f)
        }
        // End caps
        val sa = startDeg * (PI.toFloat() / 180f)
        val ea = endDeg * (PI.toFloat() / 180f)
        addQuad(cos(sa) * innerR, 0f, sin(sa) * innerR, cos(sa) * outerR, 0f, sin(sa) * outerR, cos(sa) * outerR, height, sin(sa) * outerR, cos(sa) * innerR, height, sin(sa) * innerR, sin(sa), 0f, -cos(sa))
        addQuad(cos(ea) * outerR, 0f, sin(ea) * outerR, cos(ea) * innerR, 0f, sin(ea) * innerR, cos(ea) * innerR, height, sin(ea) * innerR, cos(ea) * outerR, height, sin(ea) * outerR, -sin(ea), 0f, cos(ea))
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /** Crisp unit cone (base y=0 radius 0.5, tip y=1) for Castle Doom conical slate roofs, spires & pine trees */
    fun buildCone(slices: Int = 14): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        val r = 0.5f
        val slopeY = 0.45f
        for (i in 0 until slices) {
            val a0 = (i.toFloat() / slices) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / slices) * 2f * PI.toFloat()
            val am = (a0 + a1) * 0.5f
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val nx = cos(am); val nz = sin(am)
            val nl = kotlin.math.sqrt(nx * nx + slopeY * slopeY + nz * nz)
            val b = (verts.size / 8).toShort()
            verts.addAll(listOf(c0 * r, 0f, s0 * r, nx / nl, slopeY / nl, nz / nl, i.toFloat() / slices, 1f))
            verts.addAll(listOf(c1 * r, 0f, s1 * r, nx / nl, slopeY / nl, nz / nl, (i + 1).toFloat() / slices, 1f))
            verts.addAll(listOf(0f, 1f, 0f, nx / nl, slopeY / nl, nz / nl, (i + 0.5f) / slices, 0f))
            inds.addAll(listOf(b, (b + 2).toShort(), (b + 1).toShort()))
            // Base cap triangle (-Y outward normal)
            val cb = (verts.size / 8).toShort()
            verts.addAll(listOf(0f, 0f, 0f, 0f, -1f, 0f, 0.5f, 0.5f))
            verts.addAll(listOf(c1 * r, 0f, s1 * r, 0f, -1f, 0f, 1f, 0f))
            verts.addAll(listOf(c0 * r, 0f, s0 * r, 0f, -1f, 0f, 0f, 0f))
            inds.addAll(listOf(cb, (cb + 2).toShort(), (cb + 1).toShort()))
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /** Crisp pitched gable roof prism (width 1 along X, depth 1 along Z, base y=0, ridge y=1 along X) */
    fun buildGableRoof(): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        fun addTri(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            val b = (verts.size / 8).toShort()
            verts.addAll(listOf(x0, y0, z0, nx, ny, nz, 0f, 1f))
            verts.addAll(listOf(x1, y1, z1, nx, ny, nz, 1f, 1f))
            verts.addAll(listOf(x2, y2, z2, nx, ny, nz, 0.5f, 0f))
            inds.addAll(listOf(b, (b + 1).toShort(), (b + 2).toShort()))
        }
        fun addQuad(
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            val b = (verts.size / 8).toShort()
            verts.addAll(listOf(x0, y0, z0, nx, ny, nz, 0f, 1f))
            verts.addAll(listOf(x1, y1, z1, nx, ny, nz, 1f, 1f))
            verts.addAll(listOf(x2, y2, z2, nx, ny, nz, 1f, 0f))
            verts.addAll(listOf(x3, y3, z3, nx, ny, nz, 0f, 0f))
            inds.addAll(listOf(b, (b + 1).toShort(), (b + 2).toShort(), b, (b + 2).toShort(), (b + 3).toShort()))
        }
        val hw = 0.56f // slight overhang
        val hd = 0.56f
        // Front slope (+Z)
        addQuad(-hw, 0f, hd, hw, 0f, hd, hw, 1f, 0f, -hw, 1f, 0f, 0f, 0.45f, 0.89f)
        // Back slope (-Z)
        addQuad(hw, 0f, -hd, -hw, 0f, -hd, -hw, 1f, 0f, hw, 1f, 0f, 0f, 0.45f, -0.89f)
        // East gable (+X)
        addTri(hw, 0f, hd, hw, 0f, -hd, hw, 1f, 0f, 1f, 0f, 0f)
        // West gable (-X)
        addTri(-hw, 0f, -hd, -hw, 0f, hd, -hw, 1f, 0f, -1f, 0f, 0f)
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /** Large seamless panoramic horizon ring cylinder (radius=1, y in [0..1], mirrored U wrap avoids seam!) */
    fun buildHorizonCylinder(slices: Int = 32): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        for (ring in 0..1) {
            val y = ring.toFloat()
            val v = if (ring == 0) 1f else 0f
            for (j in 0..slices) {
                val frac = j.toFloat() / slices
                val theta = frac * 2.0 * PI
                val cx = sin(theta).toFloat()
                val cz = cos(theta).toFloat()
                // Ping-pong U across [0..1..0..1] twice around 360 deg so panoramic image has ZERO hard seams
                val t = frac * 4f
                val u = if (t % 2f <= 1f) t % 1f else 1f - (t % 1f)
                verts.add(cx); verts.add(y); verts.add(cz)
                verts.add(-cx); verts.add(0f); verts.add(-cz)
                verts.add(u); verts.add(v)
            }
        }
        val row = slices + 1
        for (j in 0 until slices) {
            val a = j.toShort()
            val b = (row + j).toShort()
            val c = (row + j + 1).toShort()
            val d = (j + 1).toShort()
            // Inverted winding so inside faces point toward the camera
            inds.add(a); inds.add(c); inds.add(d)
            inds.add(a); inds.add(b); inds.add(c)
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /** Helper to compute smooth per-vertex normals from a (rings+1) x (slices+1) grid of positions */
    private fun computeGridNormals(px: FloatArray, py: FloatArray, pz: FloatArray, rings: Int, slices: Int, wrapX: Boolean): FloatArray {
        val row = slices + 1
        val normals = FloatArray(px.size * 3)
        for (i in 0..rings) {
            for (j in 0..slices) {
                val idx = i * row + j
                val jL = if (j > 0) j - 1 else if (wrapX) slices - 1 else 0
                val jR = if (j < slices) j + 1 else if (wrapX) 1 else slices
                val iD = if (i > 0) i - 1 else 0
                val iU = if (i < rings) i + 1 else rings

                val dxU = px[i * row + jR] - px[i * row + jL]
                val dyU = py[i * row + jR] - py[i * row + jL]
                val dzU = pz[i * row + jR] - pz[i * row + jL]

                val dxV = px[iU * row + j] - px[iD * row + j]
                val dyV = py[iU * row + j] - py[iD * row + j]
                val dzV = pz[iU * row + j] - pz[iD * row + j]

                // Outward normal: tangent_V cross tangent_U (for rings going bottom->top, theta CCW)
                var nx = dyV * dzU - dzV * dyU
                var ny = dzV * dxU - dxV * dzU
                var nz = dxV * dyU - dyV * dxU
                val len = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz)
                if (len > 1e-5f) {
                    nx /= len; ny /= len; nz /= len
                } else {
                    nx = 0f; ny = 1f; nz = 0f
                }
                normals[idx * 3] = nx
                normals[idx * 3 + 1] = ny
                normals[idx * 3 + 2] = nz
            }
        }
        return normals
    }

    /**
     * High-resolution sculpted natural mountain peak (base y=0 radius ~0.55, peak y=1)
     * variant 0 = Green Alpine ridged peak (sweeping concave flanks + sharp arêtes)
     * variant 1 = Desert Spitzkoppe granite dome (rounded steep summit + layered buttresses & diagonal gullies)
     * variant 2 = Jagged twin-ridged snow massif
     */
    fun buildSculptedMountain(rings: Int = 22, slices: Int = 40, variant: Int = 0): GlMesh {
        val row = slices + 1
        val count = (rings + 1) * row
        val px = FloatArray(count)
        val py = FloatArray(count)
        val pz = FloatArray(count)
        val pu = FloatArray(count)
        val pv = FloatArray(count)

        val peakShiftX = when (variant) { 1 -> 0.03f; 2 -> -0.04f; else -> 0.02f }
        val peakShiftZ = when (variant) { 1 -> -0.02f; 2 -> 0.03f; else -> -0.02f }

        for (i in 0..rings) {
            val t = i.toFloat() / rings // 0 = base apron, 1 = summit
            for (j in 0..slices) {
                val frac = j.toFloat() / slices
                val theta = (if (j == slices) 0f else frac) * 2f * PI.toFloat()
                val cT = cos(theta)
                val sT = sin(theta)

                // Sculpted radial ridges & natural asymmetry
                val rBase: Float
                var hVal: Float
                when (variant) {
                    1 -> {
                        // Spitzkoppe Desert Granite Dome: broad rocky base rising steeply into rounded sculpted peak + flanking sub-domes
                        val dome = Math.pow((1.0 - t * 0.90), 1.35).toFloat()
                        val subDome1 = kotlin.math.max(0f, cos(theta - 0.8f)) * (1f - t) * t * 0.95f
                        val subDome2 = kotlin.math.max(0f, cos(theta - 3.6f)) * (1f - t) * t * 0.85f
                        val diagGully = kotlin.math.abs(sin(theta * 5f + t * 5.2f))
                        val ridgeBoost = Math.pow(diagGully.toDouble(), 0.7).toFloat() * 0.14f * (1f - t * 0.45f)
                        val rough = sin(theta * 9f + t * 8f) * 0.035f * (1f - t * 0.35f) +
                            cos(theta * 14f - t * 11f) * 0.02f * (1f - t * 0.2f)
                        rBase = (0.04f + dome * 0.56f + subDome1 * 0.22f + subDome2 * 0.18f + ridgeBoost + rough).coerceAtLeast(0.015f)
                        // Rounded summit shoulder profile
                        hVal = Math.pow(t.toDouble(), 0.82).toFloat()
                        hVal += kotlin.math.max(0f, cos(theta - 0.8f)) * sin(t * PI.toFloat()) * 0.06f
                        hVal -= (1f - diagGully) * 0.04f * (1f - t) * t * 2.2f
                    }
                    2 -> {
                        // Jagged Snow-Capped Alpine Massif: dramatic sharp arêtes & carved couloirs
                        val arete1 = kotlin.math.abs(cos(theta * 2.5f + 0.4f))
                        val arete2 = kotlin.math.abs(sin(theta * 4f - t * 2.2f))
                        val flare = Math.pow((1.0 - t), 1.38).toFloat()
                        val rough = sin(theta * 11f + t * 9f) * 0.042f * (1f - t * 0.4f) +
                            cos(theta * 17f + t * 13f) * 0.02f
                        rBase = (0.02f + flare * (0.48f + arete1 * 0.24f + arete2 * 0.09f) + rough).coerceAtLeast(0.01f)
                        hVal = t + arete1 * 0.08f * (1f - t) * t * 2f - (1f - arete2) * 0.045f * sin(t * PI.toFloat())
                    }
                    else -> {
                        // Green Alpine Ridged Peak (matching Image 1: graceful concave foothills + sharp sweeping ridges!)
                        val arete = kotlin.math.abs(cos(theta * 2.5f - 0.25f))
                        val secondary = kotlin.math.abs(sin(theta * 5f + t * 1.4f))
                        val flare = Math.pow((1.0 - t), 1.50).toFloat()
                        val gully = (1f - secondary) * 0.055f * sin(t * PI.toFloat())
                        val rough = sin(theta * 8f + t * 6.5f) * 0.026f * (1f - t * 0.5f) +
                            cos(theta * 13f - t * 8f) * 0.014f * (1f - t * 0.3f)
                        rBase = (0.022f + flare * (0.48f + arete * 0.25f) - gully * 0.65f + rough).coerceAtLeast(0.012f)
                        hVal = t + arete * 0.05f * sin(t * PI.toFloat()) - gully * 0.55f
                    }
                }

                // Force airtight closed apex at top ring & deep solid ground skirt at bottom ring
                val finalR = if (i == rings) 0f else if (i == 0) rBase * 1.12f else rBase
                val finalY = if (i == 0) -0.16f else if (i == rings) 1.0f else hVal.coerceIn(0f, 0.99f)

                val idx = i * row + j
                px[idx] = cT * finalR + peakShiftX * t
                pz[idx] = sT * finalR + peakShiftZ * t
                py[idx] = finalY
                // Ping-pong U wrap so texture has zero seam around the mountain!
                val uWrap = frac * 2f
                pu[idx] = if (uWrap <= 1f) uWrap else 2f - uWrap
                pv[idx] = (1f - finalY.coerceIn(0f, 1f))
            }
        }

        val normals = computeGridNormals(px, py, pz, rings, slices, wrapX = true)
        val verts = FloatArray(count * 8)
        for (idx in 0 until count) {
            verts[idx * 8] = px[idx]
            verts[idx * 8 + 1] = py[idx]
            verts[idx * 8 + 2] = pz[idx]
            verts[idx * 8 + 3] = normals[idx * 3]
            verts[idx * 8 + 4] = normals[idx * 3 + 1]
            verts[idx * 8 + 5] = normals[idx * 3 + 2]
            verts[idx * 8 + 6] = pu[idx]
            verts[idx * 8 + 7] = pv[idx]
        }

        val inds = ShortArray(rings * slices * 6)
        var k = 0
        for (i in 0 until rings) {
            for (j in 0 until slices) {
                val a = (i * row + j).toShort()
                val b = ((i + 1) * row + j).toShort()
                val c = ((i + 1) * row + j + 1).toShort()
                val d = (i * row + j + 1).toShort()
                inds[k++] = a; inds[k++] = b; inds[k++] = c
                inds[k++] = a; inds[k++] = c; inds[k++] = d
            }
        }
        return GlMesh(verts, inds)
    }

    /** Organic rolling meadow hill mound (base radius ~1.0 at y=0, crest y=1.0) with soft sculpted undulations */
    fun buildSculptedHill(rings: Int = 14, slices: Int = 28): GlMesh {
        val row = slices + 1
        val count = (rings + 1) * row
        val px = FloatArray(count)
        val py = FloatArray(count)
        val pz = FloatArray(count)
        val pu = FloatArray(count)
        val pv = FloatArray(count)

        for (i in 0..rings) {
            val t = i.toFloat() / rings // 0 = outer rim, 1 = summit
            val rad = (1f - t).coerceAtLeast(0.001f)
            for (j in 0..slices) {
                val frac = j.toFloat() / slices
                val theta = (if (j == slices) 0f else frac) * 2f * PI.toFloat()
                val lump = 1f + sin(theta * 3f + 0.5f) * 0.14f + cos(theta * 5f - 1.1f) * 0.08f
                val r = rad * lump
                // Cosine bell curve matches rolling hills + gentle organic ripples
                val baseH = (1f - rad * rad).coerceAtLeast(0f)
                val ripple = sin(theta * 4f + t * 5f) * 0.06f * rad * (1f - rad)
                val y = if (i == 0) -0.04f else (baseH + ripple).coerceAtLeast(0f)
                val idx = i * row + j
                px[idx] = cos(theta) * r
                pz[idx] = sin(theta) * r
                py[idx] = y
                pu[idx] = px[idx] * 0.5f + 0.5f
                pv[idx] = pz[idx] * 0.5f + 0.5f
            }
        }

        val normals = computeGridNormals(px, py, pz, rings, slices, wrapX = true)
        val verts = FloatArray(count * 8)
        for (idx in 0 until count) {
            verts[idx * 8] = px[idx]
            verts[idx * 8 + 1] = py[idx]
            verts[idx * 8 + 2] = pz[idx]
            verts[idx * 8 + 3] = normals[idx * 3]
            verts[idx * 8 + 4] = normals[idx * 3 + 1]
            verts[idx * 8 + 5] = normals[idx * 3 + 2]
            verts[idx * 8 + 6] = pu[idx]
            verts[idx * 8 + 7] = pv[idx]
        }

        val inds = ShortArray(rings * slices * 6)
        var k = 0
        for (i in 0 until rings) {
            for (j in 0 until slices) {
                val a = (i * row + j).toShort()
                val b = ((i + 1) * row + j).toShort()
                val c = ((i + 1) * row + j + 1).toShort()
                val d = (i * row + j + 1).toShort()
                inds[k++] = a; inds[k++] = b; inds[k++] = c
                inds[k++] = a; inds[k++] = c; inds[k++] = d
            }
        }
        return GlMesh(verts, inds)
    }

    /** Weathered sculpted granite boulder (flat bottom seated near y=0, radius ~0.55) */
    fun buildSculptedRock(stacks: Int = 10, slices: Int = 18, seed: Int = 1): GlMesh {
        val row = slices + 1
        val count = (stacks + 1) * row
        val px = FloatArray(count)
        val py = FloatArray(count)
        val pz = FloatArray(count)
        val pu = FloatArray(count)
        val pv = FloatArray(count)

        for (i in 0..stacks) {
            val v = i.toFloat() / stacks
            val phi = (1f - v) * PI.toFloat() // bottom (PI) -> top (0)
            val sP = sin(phi)
            val cP = cos(phi)
            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val theta = (if (j == slices) 0f else u) * 2f * PI.toFloat()
                val d1 = sin(theta * 3f + seed * 1.7f) * cos(phi * 2.4f + seed) * 0.16f
                val d2 = cos(theta * 5f - phi * 3.8f + seed * 2.3f) * 0.09f
                val rad = (0.52f + d1 + d2).coerceAtLeast(0.32f)
                val idx = i * row + j
                px[idx] = cos(theta) * sP * rad * 1.15f
                pz[idx] = sin(theta) * sP * rad
                // Flatten underside slightly so boulder seats naturally into dirt/grass
                val rawY = cP * rad * 0.80f + 0.34f
                py[idx] = rawY.coerceAtLeast(-0.04f)
                pu[idx] = u
                pv[idx] = 1f - v
            }
        }

        val normals = computeGridNormals(px, py, pz, stacks, slices, wrapX = true)
        val verts = FloatArray(count * 8)
        for (idx in 0 until count) {
            verts[idx * 8] = px[idx]
            verts[idx * 8 + 1] = py[idx]
            verts[idx * 8 + 2] = pz[idx]
            verts[idx * 8 + 3] = normals[idx * 3]
            verts[idx * 8 + 4] = normals[idx * 3 + 1]
            verts[idx * 8 + 5] = normals[idx * 3 + 2]
            verts[idx * 8 + 6] = pu[idx]
            verts[idx * 8 + 7] = pv[idx]
        }

        val inds = ShortArray(stacks * slices * 6)
        var k = 0
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * row + j).toShort()
                val b = ((i + 1) * row + j).toShort()
                val c = ((i + 1) * row + j + 1).toShort()
                val d = (i * row + j + 1).toShort()
                inds[k++] = a; inds[k++] = b; inds[k++] = c
                inds[k++] = a; inds[k++] = c; inds[k++] = d
            }
        }
        return GlMesh(verts, inds)
    }

    /** High-resolution rounded organic island slab (replaces blocky 6-sided hexMesh!). Base y=-0.5, flat top y=+0.5 */
    fun buildOrganicIsland(slices: Int = 44): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        fun coastR(theta: Float): Float =
            0.50f + sin(theta * 3f + 0.4f) * 0.024f + cos(theta * 5f - 1.2f) * 0.015f + sin(theta * 9f) * 0.008f

        // Top center vertex
        verts.addAll(listOf(0f, 0.5f, 0f, 0f, 1f, 0f, 0.5f, 0.5f))
        // Top rim ring
        for (j in 0..slices) {
            val theta = (j.toFloat() / slices) * 2f * PI.toFloat()
            val r = coastR(theta)
            val cx = cos(theta) * r; val cz = sin(theta) * r
            verts.addAll(listOf(cx, 0.5f, cz, 0f, 1f, 0f, cx + 0.5f, cz + 0.5f))
        }
        for (j in 0 until slices) {
            inds.addAll(listOf(0, (j + 2).toShort(), (j + 1).toShort()))
        }

        // Smooth bevelled shoreline cliff wall (top rim -> flared submerged shelf)
        val wallBase = (verts.size / 8)
        for (ring in 0..1) {
            val y = if (ring == 0) 0.5f else -0.5f
            val rMul = if (ring == 0) 1.0f else 1.08f
            val v = ring.toFloat()
            for (j in 0..slices) {
                val frac = j.toFloat() / slices
                val theta = frac * 2f * PI.toFloat()
                val r = coastR(theta) * rMul
                val cx = cos(theta) * r; val cz = sin(theta) * r
                val nx = cos(theta); val nz = sin(theta)
                verts.addAll(listOf(cx, y, cz, nx * 0.92f, 0.38f, nz * 0.92f, frac * 4f, v))
            }
        }
        val wRow = slices + 1
        for (j in 0 until slices) {
            val a = (wallBase + j).toShort()
            val b = (wallBase + wRow + j).toShort()
            val c = (wallBase + wRow + j + 1).toShort()
            val d = (wallBase + j + 1).toShort()
            inds.addAll(listOf(a, d, c, a, c, b))
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }

    /** Crisp smooth 28-slice cylinder (base y=0, top y=1, radius=0.5f) for realistic round castle towers */
    fun buildSmoothCylinder(slices: Int = 28): GlMesh {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        val r = 0.5f
        for (ring in 0..1) {
            val y = ring.toFloat()
            val v = 1f - ring.toFloat()
            for (j in 0..slices) {
                val frac = j.toFloat() / slices
                val theta = frac * 2f * PI.toFloat()
                val nx = cos(theta); val nz = sin(theta)
                verts.addAll(listOf(nx * r, y, nz * r, nx, 0f, nz, frac * 2f, v))
            }
        }
        val row = slices + 1
        for (j in 0 until slices) {
            val a = j.toShort()
            val b = (row + j).toShort()
            val c = (row + j + 1).toShort()
            val d = (j + 1).toShort()
            inds.addAll(listOf(a, b, c, a, c, d))
        }
        // Top cap
        val topCenter = (verts.size / 8).toShort()
        verts.addAll(listOf(0f, 1f, 0f, 0f, 1f, 0f, 0.5f, 0.5f))
        for (j in 0..slices) {
            val theta = (j.toFloat() / slices) * 2f * PI.toFloat()
            verts.addAll(listOf(cos(theta) * r, 1f, sin(theta) * r, 0f, 1f, 0f, cos(theta) * 0.5f + 0.5f, sin(theta) * 0.5f + 0.5f))
        }
        for (j in 0 until slices) {
            inds.addAll(listOf(topCenter, (topCenter + j + 2).toShort(), (topCenter + j + 1).toShort()))
        }
        return GlMesh(verts.toFloatArray(), inds.toShortArray())
    }
}
