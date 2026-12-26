package org.polyfrost.polydium.client

import org.joml.Matrix4f
import java.nio.FloatBuffer
import java.nio.IntBuffer
import kotlin.math.sqrt

object GlStateMirror {
    const val MODELVIEW = 0x1700
    const val PROJECTION = 0x1701
    const val MODELVIEW_MATRIX = 0xBA6
    const val PROJECTION_MATRIX = 0xBA7

    @JvmField
    val VERIFY: Boolean = java.lang.Boolean.getBoolean("polydium.verifyGlMirror")

    private const val DEPTH = 64
    private val STACKS = Array(2) { Array(DEPTH) { Matrix4f() } }
    private val TOP = IntArray(2)
    private val SCRATCH = Matrix4f()
    private val VIEWPORT = IntArray(4)

    private var current = 0
    private var mode = MODELVIEW
    private var viewportKnown = false

    @JvmStatic
    fun matrixMode(newMode: Int) {
        mode = newMode
        current = if (newMode == MODELVIEW) 0 else if (newMode == PROJECTION) 1 else -1
    }

    @JvmStatic
    fun matrixMode(): Int = mode

    @JvmStatic
    private fun top(): Matrix4f? = if (current < 0) null else STACKS[current][TOP[current]]

    @JvmStatic
    fun loadIdentity() {
        top()?.identity()
    }

    @JvmStatic
    fun push() {
        if (current < 0 || TOP[current] + 1 >= DEPTH) return
        val stack = STACKS[current]
        stack[TOP[current] + 1].set(stack[TOP[current]])
        TOP[current]++
    }

    @JvmStatic
    fun pop() {
        if (current >= 0 && TOP[current] > 0) TOP[current]--
    }

    @JvmStatic
    fun translate(x: Double, y: Double, z: Double) {
        top()?.translate(x.toFloat(), y.toFloat(), z.toFloat())
    }

    @JvmStatic
    fun scale(x: Double, y: Double, z: Double) {
        top()?.scale(x.toFloat(), y.toFloat(), z.toFloat())
    }

    @JvmStatic
    fun rotate(degrees: Float, x: Float, y: Float, z: Float) {
        val m = top() ?: return
        val length = sqrt(x * x + y * y + z * z)
        if (length == 0.0F) return
        m.rotate(Math.toRadians(degrees.toDouble()).toFloat(), x / length, y / length, z / length)
    }

    @JvmStatic
    fun ortho(l: Double, r: Double, b: Double, t: Double, n: Double, f: Double) {
        top()?.ortho(l.toFloat(), r.toFloat(), b.toFloat(), t.toFloat(), n.toFloat(), f.toFloat())
    }

    @JvmStatic
    fun perspective(fovDegrees: Float, aspect: Float, near: Float, far: Float) {
        top()?.perspective(Math.toRadians(fovDegrees.toDouble()).toFloat(), aspect, near, far)
    }

    @JvmStatic
    fun multiply(matrix: FloatBuffer) {
        top()?.mul(SCRATCH.set(matrix))
    }

    @JvmStatic
    fun viewport(x: Int, y: Int, width: Int, height: Int) {
        VIEWPORT[0] = x
        VIEWPORT[1] = y
        VIEWPORT[2] = width
        VIEWPORT[3] = height
        viewportKnown = true
    }

    @JvmStatic
    fun readMatrix(parameter: Int, out: FloatBuffer): Boolean {
        val stack = if (parameter == MODELVIEW_MATRIX) 0 else if (parameter == PROJECTION_MATRIX) 1 else -1
        if (stack < 0) return false
        STACKS[stack][TOP[stack]].get(out.position(), out)
        return true
    }

    @JvmStatic
    fun readViewport(out: IntBuffer): Boolean {
        if (!viewportKnown) return false
        val p = out.position()
        for (i in 0 until 4) out.put(p + i, VIEWPORT[i])
        return true
    }

    @JvmStatic
    fun matrix(parameter: Int): Matrix4f {
        val stack = if (parameter == MODELVIEW_MATRIX) 0 else 1
        return STACKS[stack][TOP[stack]]
    }
}
