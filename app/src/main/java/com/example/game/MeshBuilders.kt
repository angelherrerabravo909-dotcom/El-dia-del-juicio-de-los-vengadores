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
    indices: ShortArray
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
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, iBuf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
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
}
