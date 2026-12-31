package org.polyfrost.polydium.vulkan.vk;

import dev.rdh.slipstream.VulkanPresenter;
import java.util.HashMap;
import java.util.Map;
import org.lwjgl.vulkan.VK12;
import org.polyfrost.polydium.vulkan.gl.GlFramebuffers;
import org.polyfrost.polydium.vulkan.gl.GlTexture;

/**
 * Presents without vsync on macOS. CAMetalLayer hands a windowed game one drawable per display refresh and blocks until
 * then, so frames go to the surfaces of Slipstream, which shows them in a layer above the window's own.
 */
public final class MacSurfaces {
    /** SDL window, or 0 when frames go through the swapchain. */
    private static long window;
    private static VulkanPresenter presenter;
    private static final Map<Long, GlTexture> TEXTURES = new HashMap<>();
    private static int width, height;

    private MacSurfaces() {
    }

    public static void attach(long sdlWindow) {
        if (Vk.device.getCapabilities().VK_EXT_metal_objects) window = sdlWindow;
    }

    static boolean attached() {
        return window != 0;
    }

    /** The surface to draw or copy the next frame into, or null when all of them are busy. */
    static GlTexture acquire(int newWidth, int newHeight) {
        if (!attached()) return null;
        try {
            if (presenter == null) {
                presenter = VulkanPresenter.createDirect(Vk.device, window, true, newWidth, newHeight, VK12.VK_FORMAT_B8G8R8A8_UNORM, Frames.inFlight, true);
            } else if (width != newWidth || height != newHeight) {
                forgetTextures();
                presenter.resize(newWidth, newHeight);
            }
            width = newWidth;
            height = newHeight;
            if (!presenter.acquire()) return null;
        } catch (LinkageError e) {
            Vk.LOGGER.warn("Slipstream 0.3.2 or newer is not installed, so FPS stays at the display's refresh rate");
            window = 0;
            return null;
        } catch (RuntimeException e) {
            if (Frames.hung) throw e;
            Vk.LOGGER.error("Slipstream could not present, so frames go through the swapchain and wait for the display", e);
            window = 0;
            close();
            return null;
        }
        return TEXTURES.computeIfAbsent(presenter.image(), image -> GlFramebuffers.wrap(image, VK12.VK_FORMAT_B8G8R8A8_UNORM, width, height));
    }

    /** Shows the acquired surface once the submission being recorded has finished. */
    static void show() {
        Frames.signal(presenter.semaphore(), presenter.submitted());
    }

    /** Lets the swapchain below show through. Render thread only. */
    static void close() {
        if (presenter == null) return;
        forgetTextures();
        presenter.close();
        presenter = null;
    }

    /** Closes the surfaces for good. Render thread only. */
    public static void detach() {
        Swapchain.restoreWindow();
        close();
        window = 0;
    }

    private static void forgetTextures() {
        Frames.finish(Frames.serial);
        for (GlTexture texture : TEXTURES.values()) {
            if (texture.attachmentView != 0) VK12.vkDestroyImageView(Vk.device, texture.attachmentView, null);
        }
        TEXTURES.clear();
    }
}
