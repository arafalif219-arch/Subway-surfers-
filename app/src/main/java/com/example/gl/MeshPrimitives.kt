package com.example.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex buffer mesh: [px, py, pz, nx, ny, nz, u, v] = 8 floats per vertex.
 */
class GlMesh(data: FloatArray) {
    val vertexCount: Int = data.size / 8
    val buffer: FloatBuffer = ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(data)
            position(0)
        }

    fun bindAndDraw(shader: WorldShader) {
        val stride = 8 * 4
        buffer.position(0)
        GLES20.glVertexAttribPointer(shader.aPosition, 3, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(shader.aPosition)

        buffer.position(3)
        GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(shader.aNormal)

        buffer.position(6)
        GLES20.glVertexAttribPointer(shader.aTexCoord, 2, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(shader.aTexCoord)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }
}

class MeshLibrary {
    val cube: GlMesh = buildUnitCube()
    val quadXZ: GlMesh = buildFlatQuadXZ()
    val quadXY: GlMesh = buildVerticalQuadXY()
    val ramp: GlMesh = buildRampWedge()
    val sphere: GlMesh = buildSphere(12, 8)
    val cylinder: GlMesh = buildCylinder(14)
    val cone: GlMesh = buildCone(12)
    val coinDisc: GlMesh = buildCoinDisc(18)
    val skyQuad: FloatBuffer = ByteBuffer.allocateDirect(6 * 2 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(
                floatArrayOf(
                    -1f, -1f, 1f, -1f, 1f, 1f,
                    -1f, -1f, 1f, 1f, -1f, 1f
                )
            )
            position(0)
        }
}

private class MeshBuilder {
    private val out = ArrayList<Float>(512)

    fun v(px: Float, py: Float, pz: Float, nx: Float, ny: Float, nz: Float, u: Float, w: Float) {
        out.add(px); out.add(py); out.add(pz)
        out.add(nx); out.add(ny); out.add(nz)
        out.add(u); out.add(w)
    }

    fun quad(
        x0: Float, y0: Float, z0: Float, u0: Float, w0: Float,
        x1: Float, y1: Float, z1: Float, u1: Float, w1: Float,
        x2: Float, y2: Float, z2: Float, u2: Float, w2: Float,
        x3: Float, y3: Float, z3: Float, u3: Float, w3: Float,
        nx: Float, ny: Float, nz: Float
    ) {
        v(x0, y0, z0, nx, ny, nz, u0, w0)
        v(x1, y1, z1, nx, ny, nz, u1, w1)
        v(x2, y2, z2, nx, ny, nz, u2, w2)
        v(x0, y0, z0, nx, ny, nz, u0, w0)
        v(x2, y2, z2, nx, ny, nz, u2, w2)
        v(x3, y3, z3, nx, ny, nz, u3, w3)
    }

    fun tri(
        x0: Float, y0: Float, z0: Float, u0: Float, w0: Float,
        x1: Float, y1: Float, z1: Float, u1: Float, w1: Float,
        x2: Float, y2: Float, z2: Float, u2: Float, w2: Float,
        nx: Float, ny: Float, nz: Float
    ) {
        v(x0, y0, z0, nx, ny, nz, u0, w0)
        v(x1, y1, z1, nx, ny, nz, u1, w1)
        v(x2, y2, z2, nx, ny, nz, u2, w2)
    }

    fun build(): GlMesh = GlMesh(out.toFloatArray())
}

private fun buildUnitCube(): GlMesh {
    val b = MeshBuilder()
    val h = 0.5f
    // Front (+Z)
    b.quad(-h, -h, h, 0f, 1f, h, -h, h, 1f, 1f, h, h, h, 1f, 0f, -h, h, h, 0f, 0f, 0f, 0f, 1f)
    // Back (-Z)
    b.quad(h, -h, -h, 0f, 1f, -h, -h, -h, 1f, 1f, -h, h, -h, 1f, 0f, h, h, -h, 0f, 0f, 0f, 0f, -1f)
    // Right (+X)
    b.quad(h, -h, h, 0f, 1f, h, -h, -h, 1f, 1f, h, h, -h, 1f, 0f, h, h, h, 0f, 0f, 1f, 0f, 0f)
    // Left (-X)
    b.quad(-h, -h, -h, 0f, 1f, -h, -h, h, 1f, 1f, -h, h, h, 1f, 0f, -h, h, -h, 0f, 0f, -1f, 0f, 0f)
    // Top (+Y)
    b.quad(-h, h, h, 0f, 1f, h, h, h, 1f, 1f, h, h, -h, 1f, 0f, -h, h, -h, 0f, 0f, 0f, 1f, 0f)
    // Bottom (-Y)
    b.quad(-h, -h, -h, 0f, 1f, h, -h, -h, 1f, 1f, h, -h, h, 1f, 0f, -h, -h, h, 0f, 0f, 0f, -1f, 0f)
    return b.build()
}

private fun buildFlatQuadXZ(): GlMesh {
    val b = MeshBuilder()
    val h = 0.5f
    b.quad(-h, 0f, h, 0f, 1f, h, 0f, h, 1f, 1f, h, 0f, -h, 1f, 0f, -h, 0f, -h, 0f, 0f, 0f, 1f, 0f)
    return b.build()
}

private fun buildVerticalQuadXY(): GlMesh {
    val b = MeshBuilder()
    val h = 0.5f
    b.quad(-h, -h, 0f, 0f, 1f, h, -h, 0f, 1f, 1f, h, h, 0f, 1f, 0f, -h, h, 0f, 0f, 0f, 0f, 0f, 1f)
    return b.build()
}

/**
 * Wedge ramp rising from y=0 at z=+0.5 (player side) up to y=1.0 at z=-0.5 (train roof side).
 */
private fun buildRampWedge(): GlMesh {
    val b = MeshBuilder()
    val h = 0.5f
    val slopeLen = sqrt(2f)
    val ny = 1f / slopeLen
    val nz = 1f / slopeLen
    // Sloped top deck
    b.quad(-h, 0f, h, 0f, 1f, h, 0f, h, 1f, 1f, h, 1f, -h, 1f, 0f, -h, 1f, -h, 0f, 0f, 0f, ny, nz)
    // Back vertical face (-Z)
    b.quad(h, 0f, -h, 0f, 1f, -h, 0f, -h, 1f, 1f, -h, 1f, -h, 1f, 0f, h, 1f, -h, 0f, 0f, 0f, 0f, -1f)
    // Right side triangle (+X)
    b.tri(h, 0f, h, 0f, 1f, h, 0f, -h, 1f, 1f, h, 1f, -h, 1f, 0f, 1f, 0f, 0f)
    // Left side triangle (-X)
    b.tri(-h, 0f, -h, 0f, 1f, -h, 0f, h, 1f, 1f, -h, 1f, -h, 0f, 0f, -1f, 0f, 0f)
    return b.build()
}

private fun buildSphere(slices: Int, stacks: Int): GlMesh {
    val b = MeshBuilder()
    val r = 0.5f
    for (i in 0 until stacks) {
        val phi0 = PI * i / stacks
        val phi1 = PI * (i + 1) / stacks
        val y0 = cos(phi0).toFloat() * r
        val y1 = cos(phi1).toFloat() * r
        val r0 = sin(phi0).toFloat() * r
        val r1 = sin(phi1).toFloat() * r
        val v0 = i.toFloat() / stacks
        val v1 = (i + 1).toFloat() / stacks

        for (j in 0 until slices) {
            val th0 = 2.0 * PI * j / slices
            val th1 = 2.0 * PI * (j + 1) / slices
            val c0 = cos(th0).toFloat(); val s0 = sin(th0).toFloat()
            val c1 = cos(th1).toFloat(); val s1 = sin(th1).toFloat()
            val u0 = j.toFloat() / slices
            val u1 = (j + 1).toFloat() / slices

            val x00 = c0 * r0; val z00 = s0 * r0
            val x10 = c1 * r0; val z10 = s1 * r0
            val x11 = c1 * r1; val z11 = s1 * r1
            val x01 = c0 * r1; val z01 = s0 * r1

            b.v(x00, y0, z00, x00 / r, y0 / r, z00 / r, u0, v0)
            b.v(x11, y1, z11, x11 / r, y1 / r, z11 / r, u1, v1)
            b.v(x01, y1, z01, x01 / r, y1 / r, z01 / r, u0, v1)

            b.v(x00, y0, z00, x00 / r, y0 / r, z00 / r, u0, v0)
            b.v(x10, y0, z10, x10 / r, y0 / r, z10 / r, u1, v0)
            b.v(x11, y1, z11, x11 / r, y1 / r, z11 / r, u1, v1)
        }
    }
    return b.build()
}

private fun buildCylinder(segments: Int): GlMesh {
    val b = MeshBuilder()
    val r = 0.5f
    val h = 0.5f
    for (i in 0 until segments) {
        val a0 = 2.0 * PI * i / segments
        val a1 = 2.0 * PI * (i + 1) / segments
        val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
        val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
        val u0 = i.toFloat() / segments
        val u1 = (i + 1).toFloat() / segments
        // Side (outward CCW)
        b.v(c0 * r, -h, s0 * r, c0, 0f, s0, u0, 1f)
        b.v(c1 * r, h, s1 * r, c1, 0f, s1, u1, 0f)
        b.v(c1 * r, -h, s1 * r, c1, 0f, s1, u1, 1f)
        b.v(c0 * r, -h, s0 * r, c0, 0f, s0, u0, 1f)
        b.v(c0 * r, h, s0 * r, c0, 0f, s0, u0, 0f)
        b.v(c1 * r, h, s1 * r, c1, 0f, s1, u1, 0f)
        // Top cap (+Y outward CCW)
        b.tri(0f, h, 0f, 0.5f, 0.5f, c1 * r, h, s1 * r, c1 * 0.5f + 0.5f, s1 * 0.5f + 0.5f, c0 * r, h, s0 * r, c0 * 0.5f + 0.5f, s0 * 0.5f + 0.5f, 0f, 1f, 0f)
        // Bottom cap (-Y outward CCW)
        b.tri(0f, -h, 0f, 0.5f, 0.5f, c0 * r, -h, s0 * r, c0 * 0.5f + 0.5f, s0 * 0.5f + 0.5f, c1 * r, -h, s1 * r, c1 * 0.5f + 0.5f, s1 * 0.5f + 0.5f, 0f, -1f, 0f)
    }
    return b.build()
}

private fun buildCone(segments: Int): GlMesh {
    val b = MeshBuilder()
    val r = 0.5f
    val h = 0.5f
    for (i in 0 until segments) {
        val a0 = 2.0 * PI * i / segments
        val a1 = 2.0 * PI * (i + 1) / segments
        val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
        val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
        val nx = (c0 + c1) * 0.5f
        val nz = (s0 + s1) * 0.5f
        val nLen = sqrt(nx * nx + 0.25f + nz * nz)
        // Outward CCW side
        b.tri(
            c0 * r, -h, s0 * r, 0f, 1f,
            0f, h, 0f, 0.5f, 0f,
            c1 * r, -h, s1 * r, 1f, 1f,
            nx / nLen, 0.5f / nLen, nz / nLen
        )
        // Bottom cap (-Y outward CCW)
        b.tri(
            0f, -h, 0f, 0.5f, 0.5f,
            c0 * r, -h, s0 * r, c0 * 0.5f + 0.5f, s0 * 0.5f + 0.5f,
            c1 * r, -h, s1 * r, c1 * 0.5f + 0.5f, s1 * 0.5f + 0.5f,
            0f, -1f, 0f
        )
    }
    return b.build()
}

/**
 * Standing upright coin disc facing Z axis with clean radial UVs on front/back faces.
 */
private fun buildCoinDisc(segments: Int): GlMesh {
    val b = MeshBuilder()
    val r = 0.5f
    val halfT = 0.11f
    for (i in 0 until segments) {
        val a0 = 2.0 * PI * i / segments
        val a1 = 2.0 * PI * (i + 1) / segments
        val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
        val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
        // Front face (+Z)
        b.tri(
            0f, 0f, halfT, 0.5f, 0.5f,
            c0 * r, s0 * r, halfT, c0 * 0.48f + 0.5f, -s0 * 0.48f + 0.5f,
            c1 * r, s1 * r, halfT, c1 * 0.48f + 0.5f, -s1 * 0.48f + 0.5f,
            0f, 0f, 1f
        )
        // Back face (-Z)
        b.tri(
            0f, 0f, -halfT, 0.5f, 0.5f,
            c1 * r, s1 * r, -halfT, c1 * 0.48f + 0.5f, -s1 * 0.48f + 0.5f,
            c0 * r, s0 * r, -halfT, c0 * 0.48f + 0.5f, -s0 * 0.48f + 0.5f,
            0f, 0f, -1f
        )
        // Rim edge
        b.v(c0 * r, s0 * r, -halfT, c0, s0, 0f, 0.1f, 0.1f)
        b.v(c1 * r, s1 * r, -halfT, c1, s1, 0f, 0.1f, 0.1f)
        b.v(c1 * r, s1 * r, halfT, c1, s1, 0f, 0.1f, 0.1f)
        b.v(c0 * r, s0 * r, -halfT, c0, s0, 0f, 0.1f, 0.1f)
        b.v(c1 * r, s1 * r, halfT, c1, s1, 0f, 0.1f, 0.1f)
        b.v(c0 * r, s0 * r, halfT, c0, s0, 0f, 0.1f, 0.1f)
    }
    return b.build()
}
