package org.polyfrost.polydium.client

import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.platform.GlStateManager
import net.minecraft.client.render.vertex.DefaultVertexFormat
import net.minecraft.client.render.vertex.Tesselator
import org.apache.logging.log4j.LogManager
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL13
import org.lwjgl.opengl.GL15
import org.lwjgl.opengl.GL20
import org.lwjgl.opengl.GLContext

internal object HudTiles {
    const val BELOW = 0
    const val ABOVE = 1

    private const val FIRST_STEP = 8
    private const val SECOND_STEP = 4
    private const val TILE = FIRST_STEP * SECOND_STEP

    private const val REDUCE_VERTEX = """
        #version 120
        void main() { gl_Position = gl_Vertex; }

    """.trimIndent()
    private const val COMPOSITE_VERTEX = """
        #version 120
        uniform sampler2D mask;
        uniform vec2 tiles;
        uniform vec2 scale;
        void main() {
            vec2 uv = min(gl_Vertex.xy * scale, 1.0);
            gl_TexCoord[0] = vec4(uv, 0.0, 1.0);
            bool used = texture2DLod(mask, (gl_Vertex.zw + 0.5) / tiles, 0.0).a > 0.0;
            gl_Position = used ? vec4(uv * 2.0 - 1.0, 0.0, 1.0) : vec4(-2.0, -2.0, 0.0, 1.0);
        }

    """.trimIndent()
    private const val COMPOSITE_FRAGMENT = """
        #version 120
        uniform sampler2D hud;
        void main() { gl_FragColor = texture2D(hud, gl_TexCoord[0].xy); }

    """.trimIndent()

    private var failed = false
    private var firstProgram = 0
    private var firstTexel = 0
    private var secondProgram = 0
    private var secondTexel = 0
    private var compositeProgram = 0
    private var compositeTiles = 0
    private var compositeScale = 0
    private var partial: RenderTarget? = null
    private val masks = arrayOfNulls<RenderTarget>(2)
    private var grid = 0
    private var columns = 0
    private var rows = 0
    private var width = 0
    private var height = 0

    @JvmStatic
    fun update(hud: RenderTarget, layer: Int): Boolean {
        if (failed || !init()) return false
        val program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM)
        GlStateManager.activeTexture(GL13.GL_TEXTURE0)
        GL13.glActiveTexture(GL13.GL_TEXTURE0)
        val blend = GlStateManager.BLEND.state.enabled
        val alphaTest = GlStateManager.ALPHA_TEST.state.enabled
        val cull = GlStateManager.CULL.state.enabled
        val scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST)
        try {
            if (hud.width != width || hud.height != height) {
                resize(hud.width, hud.height)
            }
            val partial = checkNotNull(partial)
            GlStateManager.disableBlend()
            GlStateManager.disableAlphaTest()
            GlStateManager.disableCull()
            GlStateManager.colorMask(true, true, true, true)
            if (scissor) GL11.glDisable(GL11.GL_SCISSOR_TEST)
            reduce(hud, partial, firstProgram, firstTexel)
            reduce(partial, checkNotNull(masks[layer]), secondProgram, secondTexel)
            return true
        } catch (e: RuntimeException) {
            LogManager.getLogger("Polydium").error("Could not update tiled HUD mask, compositing the full screen", e)
            failed = true
            return false
        } finally {
            GL20.glUseProgram(program)
            if (blend) GlStateManager.enableBlend()
            if (alphaTest) GlStateManager.enableAlphaTest()
            if (cull) GlStateManager.enableCull()
            if (scissor) GL11.glEnable(GL11.GL_SCISSOR_TEST)
        }
    }

    @JvmStatic
    private fun reduce(source: RenderTarget, destination: RenderTarget, program: Int, texel: Int) {
        destination.bindWrite(true)
        GlStateManager.bindTexture(source.colorTextureId)
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, source.colorTextureId)
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR)
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR)
        GL20.glUseProgram(program)
        GL20.glUniform2f(texel, 1.0F / source.width, 1.0F / source.height)
        val tesselator = Tesselator.getInstance()
        val buffer = tesselator.buffer
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION)
        buffer.vertex(-1.0, -1.0, 0.0).nextVertex()
        buffer.vertex(1.0, -1.0, 0.0).nextVertex()
        buffer.vertex(1.0, 1.0, 0.0).nextVertex()
        buffer.vertex(-1.0, 1.0, 0.0).nextVertex()
        tesselator.end()
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST)
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST)
    }

    @JvmStatic
    fun draw(hud: RenderTarget, layer: Int) {
        val mask = checkNotNull(masks[layer])
        val program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM)
        GlStateManager.activeTexture(GL13.GL_TEXTURE2)
        GL13.glActiveTexture(GL13.GL_TEXTURE2)
        val previousMask = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D)
        GlStateManager.bindTexture(mask.colorTextureId)
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, mask.colorTextureId)
        GlStateManager.activeTexture(GL13.GL_TEXTURE0)
        GlStateManager.bindTexture(hud.colorTextureId)
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, hud.colorTextureId)
        GL20.glUseProgram(compositeProgram)
        GL20.glUniform2f(compositeTiles, columns.toFloat(), rows.toFloat())
        GL20.glUniform2f(compositeScale, TILE.toFloat() / width, TILE.toFloat() / height)
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, grid)
        GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY)
        GL11.glVertexPointer(4, GL11.GL_FLOAT, 0, 0L)
        GL11.glDrawArrays(GL11.GL_QUADS, 0, columns * rows * 4)
        GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY)
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0)
        GL20.glUseProgram(program)
        GlStateManager.activeTexture(GL13.GL_TEXTURE2)
        GL13.glActiveTexture(GL13.GL_TEXTURE2)
        GlStateManager.bindTexture(previousMask)
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousMask)
        GlStateManager.activeTexture(GL13.GL_TEXTURE0)
        GL13.glActiveTexture(GL13.GL_TEXTURE0)
    }

    @JvmStatic
    private fun init(): Boolean {
        if (firstProgram != 0) return true
        var previous = -1
        try {
            if (!GLContext.getCapabilities().OpenGL21 || GL11.glGetInteger(GL20.GL_MAX_VERTEX_TEXTURE_IMAGE_UNITS) <= 0) {
                error("vertex texture fetch is not supported")
            }
            previous = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM)
            firstProgram = link(REDUCE_VERTEX, reduceFragment(FIRST_STEP))
            firstTexel = GL20.glGetUniformLocation(firstProgram, "texel")
            secondProgram = link(REDUCE_VERTEX, reduceFragment(SECOND_STEP))
            secondTexel = GL20.glGetUniformLocation(secondProgram, "texel")
            compositeProgram = link(COMPOSITE_VERTEX, COMPOSITE_FRAGMENT)
            GL20.glUseProgram(compositeProgram)
            GL20.glUniform1i(GL20.glGetUniformLocation(compositeProgram, "hud"), 0)
            GL20.glUniform1i(GL20.glGetUniformLocation(compositeProgram, "mask"), 2)
            compositeTiles = GL20.glGetUniformLocation(compositeProgram, "tiles")
            compositeScale = GL20.glGetUniformLocation(compositeProgram, "scale")
            GL20.glUseProgram(previous)
            grid = GL15.glGenBuffers()
            return true
        } catch (e: RuntimeException) {
            if (previous >= 0) GL20.glUseProgram(previous)
            LogManager.getLogger("Polydium").error("Could not set up tiled HUD compositing, compositing the full screen", e)
            failed = true
            return false
        }
    }

    private fun reduceFragment(step: Int): String = """
        #version 120
        uniform sampler2D source;
        uniform vec2 texel;
        void main() {
            vec2 base = floor(gl_FragCoord.xy) * $step.0 + 1.0;
            float alpha = 0.0;
            for (int y = 0; y < $step; y += 2) {
                for (int x = 0; x < $step; x += 2) {
                    vec4 color = texture2D(source, (base + vec2(x, y)) * texel);
                    alpha = max(alpha, max(max(color.r, color.g), max(color.b, color.a)));
                }
            }
            gl_FragColor = vec4(alpha > 0.0 ? 1.0 : 0.0);
        }

    """.trimIndent()

    private fun link(vertexSource: String, fragmentSource: String): Int {
        val program = GL20.glCreateProgram()
        val vertex = compile(GL20.GL_VERTEX_SHADER, vertexSource)
        val fragment = compile(GL20.GL_FRAGMENT_SHADER, fragmentSource)
        GL20.glAttachShader(program, vertex)
        GL20.glAttachShader(program, fragment)
        GL20.glLinkProgram(program)
        GL20.glDetachShader(program, vertex)
        GL20.glDetachShader(program, fragment)
        GL20.glDeleteShader(vertex)
        GL20.glDeleteShader(fragment)
        check(GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) != GL11.GL_FALSE) { GL20.glGetProgramInfoLog(program, 4096) }
        return program
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GL20.glCreateShader(type)
        GL20.glShaderSource(shader, source)
        GL20.glCompileShader(shader)
        check(GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) != GL11.GL_FALSE) { GL20.glGetShaderInfoLog(shader, 4096) }
        return shader
    }

    private fun resize(newWidth: Int, newHeight: Int) {
        width = newWidth
        height = newHeight
        columns = (width + TILE - 1) / TILE
        rows = (height + TILE - 1) / TILE
        partial = resized(partial, (width + FIRST_STEP - 1) / FIRST_STEP, (height + FIRST_STEP - 1) / FIRST_STEP)
        for (i in masks.indices) {
            masks[i] = resized(masks[i], columns, rows)
        }

        val vertices = BufferUtils.createFloatBuffer(columns * rows * 16)
        for (row in 0 until rows) {
            for (column in 0 until columns) {
                val x = column.toFloat()
                val y = row.toFloat()
                vertices.put(x).put(y).put(x).put(y)
                vertices.put(x + 1).put(y).put(x).put(y)
                vertices.put(x + 1).put(y + 1).put(x).put(y)
                vertices.put(x).put(y + 1).put(x).put(y)
            }
        }
        vertices.flip()
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, grid)
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertices, GL15.GL_STATIC_DRAW)
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0)
    }

    private fun resized(target: RenderTarget?, width: Int, height: Int): RenderTarget {
        if (target == null) return RenderTarget(width, height, false)
        target.resize(width, height)
        return target
    }
}
