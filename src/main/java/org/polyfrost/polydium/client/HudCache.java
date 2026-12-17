package org.polyfrost.polydium.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GameGui;
import net.minecraft.client.gui.GuiElement;
import net.minecraft.client.gui.overlay.DebugOverlay;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.Window;
import net.minecraft.client.render.pipeline.RenderTarget;
import net.minecraft.client.render.platform.GLX;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;
import org.apache.logging.log4j.LogManager;
import org.lwjgl.opengl.GL11;
import org.polyfrost.polydium.PolydiumConfig;

public final class HudCache {
    public static boolean capturing;
    // Set by GameGui.render's own overlay checks during capture, so mods that change those conditions
    // (e.g. Vignette Tweaks forcing the vignette on Fast graphics) also apply to cached frames.
    public static boolean vignette;
    public static boolean pumpkin;
    public static boolean portal;

    private static RenderTarget target;
    private static RenderTarget above;
    private static boolean layered;
    private static boolean failed;
    private static boolean dirty = true;
    private static boolean tiled;
    private static boolean aboveTiled;
    private static long lastCapture;
    private static int lastScale;
    private static int lastSlot = -1;
    private static boolean lastDebug;
    private static Screen lastScreen;
    private static long lastFrame;
    private static long avgFrameTime;
    private static int lastWidth;
    private static int lastHeight;
    private static int lastFps;
    private static GameGui crosshairGui;
    private static DeferredCall<Boolean> crosshair;
    private static DebugOverlay debugOverlay;
    private static DeferredCall<Void> debug;
    private static GameGui baseGui;
    private static float baseTickDelta;
    private static Window baseWindow;
    private static boolean baseDrawn;

    private HudCache() {
    }

    public interface Gui {
        void polydium$renderVignette(float brightness, Window window);

        void polydium$renderPumpkinOverlay(Window window);

        void polydium$renderNauseaOverlay(float portalTime, Window window);
    }

    public static boolean render(GameGui gui, float tickDelta, Runnable draw) {
        Minecraft minecraft = Minecraft.getInstance();
        PolydiumConfig config = PolydiumConfig.INSTANCE;
        int fps = config.hudFps;
        if (failed || fps <= 0 || !GLX.useFbo() || needsLiveHud(minecraft.screen)) {
            dirty = true;
            return false;
        }

        long now = System.nanoTime();
        long interval = 1_000_000_000L / fps;
        long frameTime = Math.min(now - lastFrame, 2 * interval);
        lastFrame = now;
        avgFrameTime += (frameTime - avgFrameTime) / 8;
        if (minecraft.width != lastWidth || minecraft.height != lastHeight || fps != lastFps) {
            lastWidth = minecraft.width;
            lastHeight = minecraft.height;
            lastFps = fps;
            AutoDisable.reset();
        }
        boolean cacheable = avgFrameTime < interval;
        AutoDisable.tick(config.hudAutoDisable, cacheable && minecraft.screen == null, fps);
        if (!cacheable) {
            dirty = true;
            return false;
        }
        if (AutoDisable.suppressed()) {
            dirty = true;
            boolean measured = AutoDisable.begin(AutoDisable.HUD);
            draw.run();
            if (measured) {
                AutoDisable.end(AutoDisable.HUD);
            }
            return true;
        }

        Window window = new Window(minecraft);
        try {
            if (target == null) {
                target = new RenderTarget(minecraft.width, minecraft.height, true);
                target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                dirty = true;
            } else if (target.width != minecraft.width || target.height != minecraft.height) {
                target.resize(minecraft.width, minecraft.height);
                dirty = true;
            }
        } catch (RuntimeException e) {
            LogManager.getLogger("Polydium").error("Could not create HUD framebuffer, HUD caching disabled", e);
            failed = true;
            minecraft.getRenderTarget().bindWrite(true);
            return false;
        }
        if (window.getScale() != lastScale) {
            lastScale = window.getScale();
            dirty = true;
        }
        if (minecraft.player.inventory.selectedSlot != lastSlot) {
            lastSlot = minecraft.player.inventory.selectedSlot;
            dirty = true;
        }
        if (minecraft.options.debugEnabled != lastDebug) {
            lastDebug = minecraft.options.debugEnabled;
            dirty = true;
        }
        if (minecraft.screen != lastScreen) {
            lastScreen = minecraft.screen;
            dirty = true;
        }

        long elapsed = now - lastCapture;
        if (dirty || elapsed >= interval) {
            lastCapture = dirty || elapsed >= 2 * interval ? now : lastCapture + interval;
            dirty = false;
            AutoDisable.begin(AutoDisable.PASS);
            GlStateManager.colorMask(true, true, true, true);
            target.bindWrite(true);
            GlStateManager.clearColor(0.0F, 0.0F, 0.0F, 0.0F);
            GlStateManager.clearDepth(1.0);
            GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            capturing = true;
            vignette = pumpkin = portal = false;
            crosshair = null;
            debugOverlay = null;
            debug = null;
            layered = false;
            baseGui = gui;
            baseTickDelta = tickDelta;
            baseWindow = window;
            baseDrawn = false;
            syncState();
            boolean captured = false;
            try {
                AutoDisable.begin(AutoDisable.DRAW);
                draw.run();
                AutoDisable.end(AutoDisable.DRAW);
                captured = true;
            } finally {
                capturing = false;
                syncState();
                tiled = captured && HudTiles.update(target, HudTiles.BELOW);
                aboveTiled = captured && layered && HudTiles.update(above, HudTiles.ABOVE);
                AutoDisable.end(AutoDisable.PASS);
                if (captured) {
                    AutoDisable.onCycle();
                }
                minecraft.getRenderTarget().bindWrite(true);
                GlStateManager.colorMask(true, true, true, !minecraft.options.anaglyph);
            }
        }

        minecraft.gameRenderer.setupGuiState();
        if (baseDrawn) {
            baseDrawn = false;
            GlStateManager.enableTexture();
            GlStateManager.enableBlend();
            restoreGuiState();
        } else {
            drawBase(minecraft, gui, tickDelta, window);
        }
        if (debugOverlay != null && minecraft.options.debugEnabled) {
            AutoDisable.begin(AutoDisable.LIVE);
            renderDebugOverlay(window);
            AutoDisable.end(AutoDisable.LIVE);
        }
        if (layered) {
            AutoDisable.begin(AutoDisable.BLIT);
            composite(window, above);
            AutoDisable.end(AutoDisable.BLIT);
        }
        return true;
    }

    private static void drawBase(Minecraft minecraft, GameGui gui, float tickDelta, Window window) {
        GlStateManager.enableBlend();
        AutoDisable.begin(AutoDisable.LIVE);
        if (vignette) {
            ((Gui) gui).polydium$renderVignette(minecraft.player.getBrightness(tickDelta), window);
        }
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        if (pumpkin) {
            ((Gui) gui).polydium$renderPumpkinOverlay(window);
        }
        if (portal) {
            float portalTime = minecraft.player.lastPortalTime + (minecraft.player.portalTime - minecraft.player.lastPortalTime) * tickDelta;
            if (portalTime > 0.0F) {
                ((Gui) gui).polydium$renderNauseaOverlay(portalTime, window);
            }
        }
        if (crosshair != null) {
            renderCrosshair(minecraft, window);
        }
        AutoDisable.end(AutoDisable.LIVE);
        AutoDisable.begin(AutoDisable.BLIT);
        composite(window, target);
        AutoDisable.end(AutoDisable.BLIT);
    }

    private static void drawBaseEarly(Minecraft minecraft) {
        GlStateManager.Blend blend = GlStateManager.BLEND;
        GlStateManager.Alpha alpha = GlStateManager.ALPHA_TEST;
        GlStateManager.Depth depth = GlStateManager.DEPTH;
        GlStateManager.Texture texture = GlStateManager.TEXTURES[GlStateManager.texture];
        GlStateManager.Color color = GlStateManager.COLOR;
        boolean blendOn = blend.state.enabled, alphaOn = alpha.state.enabled, depthOn = depth.state.enabled;
        boolean depthMask = depth.mask, textureOn = texture.state.enabled, lighting = GlStateManager.LIGHTING.enabled;
        int srcRgb = blend.sfactorRGB, dstRgb = blend.dfactorRGB, srcAlpha = blend.sfactorAlpha, dstAlpha = blend.dfactorAlpha;
        int alphaFunc = alpha.func, boundTexture = texture.texture;
        float alphaRef = alpha.ref, r = color.r, g = color.g, b = color.b, a = color.a;

        capturing = false;
        syncState();
        minecraft.getRenderTarget().bindWrite(true);
        GlStateManager.colorMask(true, true, true, !minecraft.options.anaglyph);
        try {
            drawBase(minecraft, baseGui, baseTickDelta, baseWindow);
        } finally {
            GlStateManager.colorMask(true, true, true, true);
            GlStateManager.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            if (blendOn) GlStateManager.enableBlend(); else GlStateManager.disableBlend();
            GlStateManager.alphaFunc(alphaFunc, alphaRef);
            if (alphaOn) GlStateManager.enableAlphaTest(); else GlStateManager.disableAlphaTest();
            GlStateManager.depthMask(depthMask);
            if (depthOn) GlStateManager.enableDepthTest(); else GlStateManager.disableDepthTest();
            if (lighting) GlStateManager.enableLighting(); else GlStateManager.disableLighting();
            if (textureOn) GlStateManager.enableTexture(); else GlStateManager.disableTexture();
            GlStateManager.bindTexture(boundTexture);
            if (r >= 0.0F) GlStateManager.color4f(r, g, b, a);
            capturing = true;
            syncState();
        }
        baseDrawn = true;
    }

    public static void beginLive() {
        if (AutoDisable.suppressed()) AutoDisable.begin(AutoDisable.LIVE);
    }

    public static void endLive() {
        AutoDisable.end(AutoDisable.LIVE);
    }

    public static void invalidate() {
        dirty = true;
    }

    private static boolean needsLiveHud(Screen screen) {
        return screen != null && screen.getClass().getName().startsWith("org.polyfrost.oneconfig.");
    }

    public static boolean deferCrosshair(GameGui gui, Operation<Boolean> hasCrosshair) {
        try {
            crosshair = new DeferredCall<>(hasCrosshair);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LogManager.getLogger("Polydium").error("Could not defer crosshair, HUD caching disabled", e);
            failed = true;
            return false;
        }
        crosshairGui = gui;
        return true;
    }

    public static void debugOverlayReached(DebugOverlay overlay) {
        debugOverlay = overlay;
        Minecraft minecraft = Minecraft.getInstance();
        try {
            if (above == null) {
                above = new RenderTarget(minecraft.width, minecraft.height, true);
                above.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            } else if (above.width != minecraft.width || above.height != minecraft.height) {
                above.resize(minecraft.width, minecraft.height);
            }
        } catch (RuntimeException e) {
            LogManager.getLogger("Polydium").error("Could not create HUD framebuffer, HUD caching disabled", e);
            failed = true;
            target.bindWrite(true);
            return;
        }
        drawBaseEarly(minecraft);
        layered = true;
        above.bindWrite(true);
        GlStateManager.clearColor(0.0F, 0.0F, 0.0F, 0.0F);
        GlStateManager.clearDepth(1.0);
        GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
    }

    public static boolean deferDebugOverlay(Operation<Void> render) {
        try {
            debug = new DeferredCall<>(render);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LogManager.getLogger("Polydium").error("Could not defer debug overlay, HUD caching disabled", e);
            failed = true;
            return false;
        }
        return true;
    }

    private static void renderDebugOverlay(Window window) {
        if (debug == null) {
            ComposeDebugOverlay.defer(debugOverlay);
            return;
        }
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        debug.call(debugOverlay, window);
    }

    private static void renderCrosshair(Minecraft minecraft, Window window) {
        crosshairState(minecraft);
        if (crosshair.call(crosshairGui)) {
            GlStateManager.blendFuncSeparate(GL11.GL_ONE_MINUS_DST_COLOR, GL11.GL_ONE_MINUS_SRC_COLOR, GL11.GL_ONE, GL11.GL_ZERO);
            GlStateManager.enableAlphaTest();
            crosshairGui.drawTexture(window.getWidth() / 2 - 7, window.getHeight() / 2 - 7, 0, 0, 16, 16);
        }
    }

    private static void crosshairState(Minecraft minecraft) {
        GlStateManager.disableDepthTest();
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture();
        minecraft.getTextureManager().bind(GuiElement.ICONS_LOCATION);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.enableAlphaTest();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
    }

    public static void syncState() {
        GlStateManager.Color color = GlStateManager.COLOR;
        if (color.r >= 0.0F) {
            GL11.glColor4f(color.r, color.g, color.b, capturedAlpha(color.a));
        }
        syncAlphaFunc();
    }

    public static void syncAlphaFunc() {
        GlStateManager.Alpha test = GlStateManager.ALPHA_TEST;
        GL11.glAlphaFunc(test.func, capturedAlphaRef(test.ref));
    }

    public static float capturedAlpha(float alpha) {
        return forcingOpaque() ? 1.0F : alpha;
    }

    public static float capturedAlphaRef(float ref) {
        float alpha = GlStateManager.COLOR.a;
        if (!forcingOpaque() || GlStateManager.ALPHA_TEST.func != GL11.GL_GREATER || alpha < 0.0F || alpha >= 1.0F) return ref;
        return alpha == 0.0F ? 1.0F : ref / alpha;
    }

    private static boolean forcingOpaque() {
        return capturing && !GlStateManager.BLEND.state.enabled;
    }

    public static int captureFramebuffer() {
        return layered ? above.frameBufferId : target.frameBufferId;
    }

    private static void composite(Window window, RenderTarget layer) {
        GlStateManager.disableAlphaTest();
        GlStateManager.disableDepthTest();
        GlStateManager.depthMask(false);
        GlStateManager.enableTexture();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        if (layer == above ? aboveTiled : tiled) {
            HudTiles.draw(layer, layer == above ? HudTiles.ABOVE : HudTiles.BELOW);
        } else {
            drawFullScreen(window, layer);
        }
        restoreGuiState();
    }

    private static void drawFullScreen(Window window, RenderTarget layer) {
        layer.bindRead();
        double width = window.getScaledWidth();
        double height = window.getScaledHeight();
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(0.0, height, 0.0).texture(0.0, 0.0).nextVertex();
        buffer.vertex(width, height, 0.0).texture(1.0, 0.0).nextVertex();
        buffer.vertex(width, 0.0, 0.0).texture(1.0, 1.0).nextVertex();
        buffer.vertex(0.0, 0.0, 0.0).texture(0.0, 1.0).nextVertex();
        tesselator.end();
        layer.unbindRead();
    }

    private static void restoreGuiState() {
        GlStateManager.depthMask(true);
        GlStateManager.enableDepthTest();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.disableLighting();
        GlStateManager.enableAlphaTest();
    }
}
