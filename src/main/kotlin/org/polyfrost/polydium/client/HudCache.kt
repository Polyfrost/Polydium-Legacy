package org.polyfrost.polydium.client

import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.platform.GlStateManager
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Gui
import net.minecraft.client.gui.GuiElement
import net.minecraft.client.gui.components.DebugScreenOverlay
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.render.Window
import net.minecraft.client.render.platform.GLX
import net.minecraft.client.render.vertex.DefaultVertexFormat
import net.minecraft.client.render.vertex.Tesselator
import org.apache.logging.log4j.LogManager
import org.lwjgl.opengl.GL11
import org.polyfrost.polydium.PolydiumConfig
import kotlin.math.min

object HudCache {
    @JvmField
    var capturing = false

    // Set by Gui.render's own overlay checks during capture, so mods that change those conditions
    // (e.g. Vignette Tweaks forcing the vignette on Fast graphics) also apply to cached frames.
    @JvmField
    var vignette = false

    @JvmField
    var pumpkin = false

    @JvmField
    var portal = false

    private var target: RenderTarget? = null
    private var above: RenderTarget? = null
    private var layered = false
    private var failed = false
    private var dirty = true
    private var tiled = false
    private var aboveTiled = false
    private var lastCapture = 0L
    private var lastScale = 0
    private var lastSlot = -1
    private var lastDebug = false
    private var lastScreen: Screen? = null
    private var lastFrame = 0L
    private var avgFrameTime = 0L
    private var lastWidth = 0
    private var lastHeight = 0
    private var lastFps = 0
    private var crosshairGui: Gui? = null
    private var crosshair: DeferredCall<Boolean>? = null
    private var debugOverlay: DebugScreenOverlay? = null
    private var debug: DeferredCall<Void?>? = null
    private var baseGui: Gui? = null
    private var baseTickDelta = 0.0F
    private var baseWindow: Window? = null
    private var baseDrawn = false

    @JvmStatic
    fun render(gui: Gui, tickDelta: Float, draw: Runnable): Boolean {
        val minecraft = Minecraft.getInstance()
        val config = PolydiumConfig.INSTANCE
        val fps = config.hudFps
        if (failed || fps <= 0 || !GLX.useFbo() || needsLiveHud(minecraft.screen)) {
            dirty = true
            return false
        }

        val now = System.nanoTime()
        val interval = 1_000_000_000L / fps
        val frameTime = min(now - lastFrame, 2 * interval)
        lastFrame = now
        avgFrameTime += (frameTime - avgFrameTime) / 8
        if (minecraft.width != lastWidth || minecraft.height != lastHeight || fps != lastFps) {
            lastWidth = minecraft.width
            lastHeight = minecraft.height
            lastFps = fps
            AutoDisable.reset()
        }
        val cacheable = avgFrameTime < interval
        AutoDisable.tick(config.hudAutoDisable, cacheable && minecraft.screen == null, fps)
        if (!cacheable) {
            dirty = true
            return false
        }
        if (AutoDisable.suppressed()) {
            dirty = true
            val measured = AutoDisable.begin(AutoDisable.HUD)
            draw.run()
            if (measured) {
                AutoDisable.end(AutoDisable.HUD)
            }
            return true
        }

        val window = Window(minecraft)
        var target = target
        try {
            if (target == null) {
                target = RenderTarget(minecraft.width, minecraft.height, true)
                this.target = target
                target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F)
                dirty = true
            } else if (target.width != minecraft.width || target.height != minecraft.height) {
                target.resize(minecraft.width, minecraft.height)
                dirty = true
            }
        } catch (e: RuntimeException) {
            LogManager.getLogger("Polydium").error("Could not create HUD framebuffer, HUD caching disabled", e)
            failed = true
            minecraft.mainRenderTarget.bindWrite(true)
            return false
        }
        if (window.scale != lastScale) {
            lastScale = window.scale
            dirty = true
        }
        if (minecraft.player.inventory.selectedSlot != lastSlot) {
            lastSlot = minecraft.player.inventory.selectedSlot
            dirty = true
        }
        if (minecraft.options.debugEnabled != lastDebug) {
            lastDebug = minecraft.options.debugEnabled
            dirty = true
        }
        if (minecraft.screen !== lastScreen) {
            lastScreen = minecraft.screen
            dirty = true
        }

        val elapsed = now - lastCapture
        if (dirty || elapsed >= interval) {
            lastCapture = if (dirty || elapsed >= 2 * interval) now else lastCapture + interval
            dirty = false
            AutoDisable.begin(AutoDisable.PASS)
            GlStateManager.colorMask(true, true, true, true)
            target.bindWrite(true)
            GlStateManager.clearColor(0.0F, 0.0F, 0.0F, 0.0F)
            GlStateManager.clearDepth(1.0)
            GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT or GL11.GL_DEPTH_BUFFER_BIT)
            capturing = true
            portal = false
            pumpkin = false
            vignette = false
            crosshair = null
            debugOverlay = null
            debug = null
            layered = false
            baseGui = gui
            baseTickDelta = tickDelta
            baseWindow = window
            baseDrawn = false
            syncState()
            var captured = false
            try {
                AutoDisable.begin(AutoDisable.DRAW)
                draw.run()
                AutoDisable.end(AutoDisable.DRAW)
                captured = true
            } finally {
                capturing = false
                syncState()
                tiled = captured && HudTiles.update(target, HudTiles.BELOW)
                val above = above
                aboveTiled = captured && layered && above != null && HudTiles.update(above, HudTiles.ABOVE)
                AutoDisable.end(AutoDisable.PASS)
                if (captured) {
                    AutoDisable.onCycle()
                }
                minecraft.mainRenderTarget.bindWrite(true)
                GlStateManager.colorMask(true, true, true, !minecraft.options.anaglyph)
            }
        }

        minecraft.gameRenderer.setupGuiState()
        if (baseDrawn) {
            baseDrawn = false
            GlStateManager.enableTexture()
            GlStateManager.enableBlend()
            restoreGuiState()
        } else {
            drawBase(minecraft, gui, tickDelta, window)
        }
        val debugOverlay = debugOverlay
        if (debugOverlay != null && minecraft.options.debugEnabled) {
            AutoDisable.begin(AutoDisable.LIVE)
            renderDebugOverlay(debugOverlay, window)
            AutoDisable.end(AutoDisable.LIVE)
        }
        if (layered) {
            AutoDisable.begin(AutoDisable.BLIT)
            composite(window, checkNotNull(above), aboveTiled, HudTiles.ABOVE)
            AutoDisable.end(AutoDisable.BLIT)
        }
        return true
    }

    @JvmStatic
    private fun drawBase(minecraft: Minecraft, gui: Gui, tickDelta: Float, window: Window) {
        GlStateManager.enableBlend()
        AutoDisable.begin(AutoDisable.LIVE)
        if (vignette) {
            gui.renderVignette(minecraft.player.getBrightness(tickDelta), window)
        }
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO)
        if (pumpkin) {
            gui.renderPumpkinOverlay(window)
        }
        if (portal) {
            val portalTime = minecraft.player.lastPortalTime + (minecraft.player.portalTime - minecraft.player.lastPortalTime) * tickDelta
            if (portalTime > 0.0F) {
                gui.renderNauseaOverlay(portalTime, window)
            }
        }
        val crosshair = crosshair
        if (crosshair != null) {
            renderCrosshair(minecraft, window, crosshair)
        }
        AutoDisable.end(AutoDisable.LIVE)
        AutoDisable.begin(AutoDisable.BLIT)
        composite(window, checkNotNull(target), tiled, HudTiles.BELOW)
        AutoDisable.end(AutoDisable.BLIT)
    }

    @JvmStatic
    private fun drawBaseEarly(minecraft: Minecraft) {
        val blend = GlStateManager.BLEND
        val alpha = GlStateManager.ALPHA_TEST
        val depth = GlStateManager.DEPTH
        val texture = GlStateManager.TEXTURES[GlStateManager.texture]
        val color = GlStateManager.COLOR
        val blendOn = blend.state.enabled
        val alphaOn = alpha.state.enabled
        val depthOn = depth.state.enabled
        val depthMask = depth.mask
        val textureOn = texture.state.enabled
        val lighting = GlStateManager.LIGHTING.enabled
        val srcRgb = blend.sfactorRGB
        val dstRgb = blend.dfactorRGB
        val srcAlpha = blend.sfactorAlpha
        val dstAlpha = blend.dfactorAlpha
        val alphaFunc = alpha.func
        val boundTexture = texture.texture
        val alphaRef = alpha.ref
        val r = color.r
        val g = color.g
        val b = color.b
        val a = color.a

        capturing = false
        syncState()
        minecraft.mainRenderTarget.bindWrite(true)
        GlStateManager.colorMask(true, true, true, !minecraft.options.anaglyph)
        try {
            drawBase(minecraft, checkNotNull(baseGui), baseTickDelta, checkNotNull(baseWindow))
        } finally {
            GlStateManager.colorMask(true, true, true, true)
            GlStateManager.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha)
            if (blendOn) GlStateManager.enableBlend() else GlStateManager.disableBlend()
            GlStateManager.alphaFunc(alphaFunc, alphaRef)
            if (alphaOn) GlStateManager.enableAlphaTest() else GlStateManager.disableAlphaTest()
            GlStateManager.depthMask(depthMask)
            if (depthOn) GlStateManager.enableDepthTest() else GlStateManager.disableDepthTest()
            if (lighting) GlStateManager.enableLighting() else GlStateManager.disableLighting()
            if (textureOn) GlStateManager.enableTexture() else GlStateManager.disableTexture()
            GlStateManager.bindTexture(boundTexture)
            if (r >= 0.0F) GlStateManager.color4f(r, g, b, a)
            capturing = true
            syncState()
        }
        baseDrawn = true
    }

    @JvmStatic
    fun beginLive() {
        if (AutoDisable.suppressed()) AutoDisable.begin(AutoDisable.LIVE)
    }

    @JvmStatic
    fun endLive() {
        AutoDisable.end(AutoDisable.LIVE)
    }

    @JvmStatic
    fun invalidate() {
        dirty = true
    }

    @JvmStatic
    private fun needsLiveHud(screen: Screen?): Boolean =
        screen != null && screen.javaClass.name.startsWith("org.polyfrost.oneconfig.")

    @JvmStatic
    fun deferCrosshair(gui: Gui, hasCrosshair: Operation<Boolean>): Boolean {
        crosshair = defer(hasCrosshair, "Could not defer crosshair, HUD caching disabled") ?: return false
        crosshairGui = gui
        return true
    }

    @JvmStatic
    fun debugOverlayReached(overlay: DebugScreenOverlay) {
        debugOverlay = overlay
        val minecraft = Minecraft.getInstance()
        var above = above
        try {
            if (above == null) {
                above = RenderTarget(minecraft.width, minecraft.height, true)
                this.above = above
                above.setClearColor(0.0F, 0.0F, 0.0F, 0.0F)
            } else if (above.width != minecraft.width || above.height != minecraft.height) {
                above.resize(minecraft.width, minecraft.height)
            }
        } catch (e: RuntimeException) {
            LogManager.getLogger("Polydium").error("Could not create HUD framebuffer, HUD caching disabled", e)
            failed = true
            checkNotNull(target).bindWrite(true)
            return
        }
        drawBaseEarly(minecraft)
        layered = true
        above.bindWrite(true)
        GlStateManager.clearColor(0.0F, 0.0F, 0.0F, 0.0F)
        GlStateManager.clearDepth(1.0)
        GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT or GL11.GL_DEPTH_BUFFER_BIT)
    }

    @JvmStatic
    fun deferDebugOverlay(render: Operation<Void?>): Boolean {
        debug = defer(render, "Could not defer debug overlay, HUD caching disabled") ?: return false
        return true
    }

    @JvmStatic
    private fun <T> defer(operation: Operation<T>, failure: String): DeferredCall<T>? {
        try {
            return DeferredCall(operation)
        } catch (e: ReflectiveOperationException) {
            LogManager.getLogger("Polydium").error(failure, e)
        } catch (e: RuntimeException) {
            LogManager.getLogger("Polydium").error(failure, e)
        }
        failed = true
        return null
    }

    @JvmStatic
    private fun renderDebugOverlay(overlay: DebugScreenOverlay, window: Window) {
        val debug = debug
        if (debug == null) {
            ComposeDebugOverlay.defer(overlay)
            return
        }
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO)
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F)
        debug.replay { it.call(overlay, window) }
    }

    @JvmStatic
    private fun renderCrosshair(minecraft: Minecraft, window: Window, crosshair: DeferredCall<Boolean>) {
        val gui = checkNotNull(crosshairGui)
        crosshairState(minecraft)
        if (crosshair.replay { it.call(gui) }) {
            GlStateManager.blendFuncSeparate(GL11.GL_ONE_MINUS_DST_COLOR, GL11.GL_ONE_MINUS_SRC_COLOR, GL11.GL_ONE, GL11.GL_ZERO)
            GlStateManager.enableAlphaTest()
            gui.drawTexture(window.width / 2 - 7, window.height / 2 - 7, 0, 0, 16, 16)
        }
    }

    @JvmStatic
    private fun crosshairState(minecraft: Minecraft) {
        GlStateManager.disableDepthTest()
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F)
        GlStateManager.enableTexture()
        minecraft.textureManager.bind(GuiElement.ICONS_LOCATION)
        GlStateManager.disableLighting()
        GlStateManager.enableBlend()
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO)
        GlStateManager.enableAlphaTest()
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F)
    }

    @JvmStatic
    fun syncState() {
        val color = GlStateManager.COLOR
        if (color.r >= 0.0F) {
            GL11.glColor4f(color.r, color.g, color.b, capturedAlpha(color.a))
        }
        syncAlphaFunc()
    }

    @JvmStatic
    fun syncAlphaFunc() {
        val test = GlStateManager.ALPHA_TEST
        GL11.glAlphaFunc(test.func, capturedAlphaRef(test.ref))
    }

    @JvmStatic
    fun capturedAlpha(alpha: Float): Float = if (forcingOpaque()) 1.0F else alpha

    @JvmStatic
    fun capturedAlphaRef(ref: Float): Float {
        val alpha = GlStateManager.COLOR.a
        if (!forcingOpaque() || GlStateManager.ALPHA_TEST.func != GL11.GL_GREATER || alpha < 0.0F || alpha >= 1.0F) return ref
        return if (alpha == 0.0F) 1.0F else ref / alpha
    }

    @JvmStatic
    private fun forcingOpaque(): Boolean = capturing && !GlStateManager.BLEND.state.enabled

    @JvmStatic
    fun captureFramebuffer(): Int = checkNotNull(if (layered) above else target).frameBufferId

    @JvmStatic
    private fun composite(window: Window, layer: RenderTarget, tiled: Boolean, mask: Int) {
        GlStateManager.disableAlphaTest()
        GlStateManager.disableDepthTest()
        GlStateManager.depthMask(false)
        GlStateManager.enableTexture()
        GlStateManager.enableBlend()
        GlStateManager.blendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA)
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F)
        if (tiled) {
            HudTiles.draw(layer, mask)
        } else {
            drawFullScreen(window, layer)
        }
        restoreGuiState()
    }

    @JvmStatic
    private fun drawFullScreen(window: Window, layer: RenderTarget) {
        layer.bindRead()
        val width = window.scaledWidth
        val height = window.scaledHeight
        val tesselator = Tesselator.getInstance()
        val buffer = tesselator.buffer
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_TEX)
        buffer.vertex(0.0, height, 0.0).texture(0.0, 0.0).nextVertex()
        buffer.vertex(width, height, 0.0).texture(1.0, 0.0).nextVertex()
        buffer.vertex(width, 0.0, 0.0).texture(1.0, 1.0).nextVertex()
        buffer.vertex(0.0, 0.0, 0.0).texture(0.0, 1.0).nextVertex()
        tesselator.end()
        layer.unbindRead()
    }

    @JvmStatic
    private fun restoreGuiState() {
        GlStateManager.depthMask(true)
        GlStateManager.enableDepthTest()
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO)
        GlStateManager.disableLighting()
        GlStateManager.enableAlphaTest()
    }
}
