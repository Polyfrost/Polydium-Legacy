package org.polyfrost.polydium.vulkan.bridge;

import static org.lwjgl.sdl.SDLError.SDL_GetError;
import static org.lwjgl.sdl.SDLProperties.SDL_CreateProperties;
import static org.lwjgl.sdl.SDLProperties.SDL_DestroyProperties;
import static org.lwjgl.sdl.SDLProperties.SDL_GetPointerProperty;
import static org.lwjgl.sdl.SDLProperties.SDL_SetBooleanProperty;
import static org.lwjgl.sdl.SDLProperties.SDL_SetNumberProperty;
import static org.lwjgl.sdl.SDLProperties.SDL_SetStringProperty;

import org.lwjgl.opengl.GL;
import org.lwjgl.sdl.SDLMessageBox;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.sdl.SDLVulkan;
import org.lwjgl.system.Configuration;
import org.lwjgl.system.Platform;
import org.lwjgl.system.SharedLibrary;
import org.lwjgl.vulkan.VK;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.early.EarlyVulkan;
import org.polyfrost.polydium.vulkan.gl.GlFramebuffers;
import org.polyfrost.polydium.vulkan.vk.Frames;
import org.polyfrost.polydium.vulkan.vk.MacPresenter;
import org.polyfrost.polydium.vulkan.vk.Swapchain;
import org.polyfrost.polydium.vulkan.vk.Vk;
import pl.tomgirl.pylon.window.DisplaySdl;
import pl.tomgirl.pylon.window.GpuSurface;
import pl.tomgirl.pylon.window.MainThread;

/** Pylon window that renders through Vulkan. */
public final class VulkanSurface implements GpuSurface {
    private long window;
    private int width, height;

    static void install() {
        DisplaySdl.instance().setSurface(new VulkanSurface());
    }

    @Override
    public long createWindow(String title, int width, int height, boolean resizable) {
        EarlyVulkan.markVulkanStart(true);
        MainThread.run(() -> {
            // SDL and LWJGL have to talk to the same loader, otherwise the surface belongs to a foreign instance.
            String library = VK.getFunctionProvider() instanceof SharedLibrary shared ? shared.getPath() : null;
            check(SDLVulkan.SDL_Vulkan_LoadLibrary(library));
            window = createSdlWindow(title, width, height, resizable);
            Swapchain.earlyAcquire = PolydiumConfig.INSTANCE.earlyAcquire;
            Frames.inFlight = Math.clamp(PolydiumConfig.INSTANCE.framesInFlight, 2, 4);
            Vk.init(window);
            checkPresents();
            if (Platform.get() == Platform.MACOSX) {
                MacPresenter.attach(SDL_GetPointerProperty(SDLVideo.SDL_GetWindowProperties(window), SDLVideo.SDL_PROP_WINDOW_COCOA_WINDOW_POINTER, 0));
            }
        });
        Configuration.OPENGL_EXPLICIT_INIT.set(true);
        GL.create(Capabilities.PROVIDER);
        this.width = width;
        this.height = height;
        GlFramebuffers.resizeDefault(width, height);
        makeCurrent();
        return window;
    }

    private void checkPresents() {
        String refusal = Vk.surfaceRefusal(window);
        if (refusal == null) return;
        EarlyVulkan.refused(Vk.driverId, refusal);
        SDLMessageBox.SDL_ShowSimpleMessageBox(SDLMessageBox.SDL_MESSAGEBOX_ERROR, "Polydium",
                "Your graphics driver can't show Vulkan in a window, so the game has to close.\n\nStart it again and it will use OpenGL.", 0);
        // After an exception Minecraft creates the window again, and Pylon falls back to an OpenGL one that stays black
        throw new Error(refusal);
    }

    private static long createSdlWindow(String title, int width, int height, boolean resizable) {
        int properties = SDL_CreateProperties();
        check(properties != 0);
        try {
            check(SDL_SetNumberProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_X_NUMBER, SDLVideo.SDL_WINDOWPOS_CENTERED));
            check(SDL_SetNumberProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_Y_NUMBER, SDLVideo.SDL_WINDOWPOS_CENTERED));
            check(SDL_SetNumberProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_WIDTH_NUMBER, width));
            check(SDL_SetNumberProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_HEIGHT_NUMBER, height));
            check(SDL_SetStringProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_TITLE_STRING, title));
            check(SDL_SetBooleanProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_VULKAN_BOOLEAN, true));
            check(SDL_SetBooleanProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_HIDDEN_BOOLEAN, true));
            check(SDL_SetBooleanProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_RESIZABLE_BOOLEAN, resizable));
            check(SDL_SetBooleanProperty(properties, SDLVideo.SDL_PROP_WINDOW_CREATE_HIGH_PIXEL_DENSITY_BOOLEAN, DisplaySdl.instance().isHighPixelDensity()));
            long window = SDLVideo.SDL_CreateWindowWithProperties(properties);
            check(window != 0);
            return window;
        } finally {
            SDL_DestroyProperties(properties);
        }
    }

    @Override
    public void makeCurrent() {
        GL.setCapabilities(Capabilities.get());
    }

    @Override
    public void releaseCurrent() {
        GL.setCapabilities(null);
    }

    @Override
    public void swapBuffers() {
        DisplaySdl display = DisplaySdl.instance();
        Swapchain.minimized = !display.isVisible();
        Frames.present();
        if (Swapchain.minimized && Platform.get() == Platform.WINDOWS && display.isFullscreen() && display.isExclusiveFullscreen()) Swapchain.release();
        int newWidth = display.getWidth(), newHeight = display.getHeight();
        if (newWidth != width || newHeight != height) {
            width = newWidth;
            height = newHeight;
            GlFramebuffers.resizeDefault(newWidth, newHeight);
            Swapchain.resized();
        }
    }

    @Override
    public void setVSyncEnabled(boolean enabled) {
        Swapchain.vsync = enabled;
    }

    @Override
    public void destroy() {
        if (window == 0) return;
        GL.setCapabilities(null);
        GL.destroy();
        // The process is about to exit with a crash report, which an endless wait here would prevent.
        if (Frames.hung) return;
        MainThread.run(() -> {
            Vk.closeWindow();
            MacPresenter.detach();
            SDLVideo.SDL_DestroyWindow(window);
            SDLVulkan.SDL_Vulkan_UnloadLibrary();
        });
        window = 0;
    }

    private static void check(boolean success) {
        if (!success) throw new IllegalStateException("SDL error: " + SDL_GetError());
    }
}
