package org.polyfrost.polydium.vulkan.vk;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import net.fabricmc.loader.impl.FabricLoaderImpl;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import org.lwjgl.opengl.GL11;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.system.JNI;
import org.lwjgl.system.Library;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.SharedLibrary;
import org.lwjgl.vulkan.KHRSurface;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkPresentInfoKHR;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkSubmitInfo2;
import org.lwjgl.vulkan.VkSurfaceCapabilitiesKHR;
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR;
import org.polyfrost.polydium.api.PolydiumVulkanHooks;
import org.polyfrost.polydium.vulkan.gl.GlFramebuffer;
import org.polyfrost.polydium.vulkan.gl.GlState;
import org.polyfrost.polydium.vulkan.gl.Passes;
import pl.tomgirl.pylon.window.DisplaySdl;
import pl.tomgirl.pylon.window.GpuSurface;
import pl.tomgirl.pylon.window.MainThread;

/** Checks the choice between render and present thread, then presents through a swapchain on both of them. */
public final class PresentTest {
    private static long now;

    public static void main(String[] args) throws Exception {
        addHooks();
        framePath();
        presentPace();
        presentThread();
        Path directory = Files.createTempDirectory("polydium");
        for (String name : new String[]{"gameDir", "configDir"}) set(name, directory);
        window();
        System.out.println("present ok");
        System.exit(0);
    }

    private static int workerFrames(int frames, long workerNanos, long inlineNanos, double blocked) {
        FramePath.reset();
        now = 1;
        int count = 0;
        for (int i = 0; i < frames; i++) {
            boolean worker = FramePath.beginFrame(true);
            long frame = worker ? workerNanos : inlineNanos;
            if (worker) count++;
            FramePath.recordGpuWait(worker ? (long) (frame * blocked) : frame);
            now += frame;
            FramePath.frameSubmitted(now);
        }
        return count;
    }

    private static void framePath() {
        int frames = 128 * 200;
        check(workerFrames(frames, 330_000, 450_000, 0.5) > frames * 0.85, "a faster worker stays although it blocks");
        check(workerFrames(frames, 500_000, 450_000, 0.5) < frames * 0.15, "a slower worker is not used");
        check(workerFrames(frames, 30_000_000, 5_000_000, 0) <= 128 * 5, "a much slower worker is tried less and less");
        check(workerFrames(frames, 330_000, 450_000, 0) >= 128 * 198, "a worker that does not block is kept without probing");
        for (int i = 0; i < 128 * 40; i++) {
            check(!FramePath.beginFrame(false), "frames that are not eligible stay on the render thread");
            now += 300_000;
            FramePath.frameSubmitted(now);
        }
    }

    /** Counts the presents of a second of frames. */
    private static int presents(long frameNanos, long presentNanos, int refreshRate) {
        PresentPace.reset();
        int count = 0;
        for (long time = 1; time < 1_000_000_000; time += frameNanos) {
            if (!PresentPace.due(time)) continue;
            PresentPace.presented(time, time + presentNanos, refreshRate);
            count++;
        }
        return count;
    }

    private static void presentPace() {
        check(presents(800_000, 30_000, 144) == 1250, "quick presents show every frame");
        int slow = presents(800_000, 1_300_000, 200);
        check(slow > 200 && slow < 320, "slow presents leave frames out: " + slow);
        check(presents(800_000, 1_300_000, 360) >= 360, "the display gets a new frame every refresh");
        check(presents(800_000, 20_000_000, 0) >= 60, "a display of an unknown rate gets enough frames");
        check(presents(5_000_000, 1_300_000, 200) == 200, "slow frames are all shown");
        PresentPace.reset();
        int count = 0;
        for (long time = 1; time < 1_000_000_000; time += 800_000) {
            if (!PresentPace.due(time)) continue;
            PresentPace.presented(time, time + (count++ % 5 < 2 ? 1_300_000 : 200_000), 200);
        }
        check(count > 200 && count < 320, "quick presents in between do not bring all frames back: " + count);
        PresentPace.reset();
        PresentPace.presented(0, 30_000, 144);
        PresentPace.presented(1_000_000, 5_000_000, 144);
        check(PresentPace.due(5_000_000), "one slow present leaves nothing out");
    }

    /** Lets FramePath see one window of frames on the render thread, after which it tries the present thread. */
    private static void pickWorker() {
        FramePath.reset();
        long start = System.nanoTime();
        for (int i = 0; i <= 128; i++) {
            FramePath.beginFrame(true);
            FramePath.frameSubmitted(start + i);
        }
        check(FramePath.beginFrame(true), "the present thread gets its turn");
    }

    private static void presentThread() throws Exception {
        pickWorker();
        Thread[] ran = new Thread[1];
        PresentThread.handOff(() -> ran[0] = Thread.currentThread());
        PresentThread.drain();
        check(ran[0] != null && ran[0].getName().equals("Polydium Present") && ran[0].isDaemon() && ran[0].getPriority() == Thread.MAX_PRIORITY, "frames run on the present thread");

        PresentThread.handOff(() -> { throw new IllegalArgumentException("lost"); });
        boolean thrown = false;
        try {
            PresentThread.drain();
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        check(thrown, "failures come back on the render thread");
        PresentThread.drain();

        CountDownLatch stuck = new CountDownLatch(1);
        PresentThread.handOff(() -> {
            try {
                stuck.await();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        });
        check(PresentThread.busy(), "a stuck frame is not done");
        Frames.hung = true;
        long start = System.nanoTime();
        thrown = false;
        try {
            PresentThread.drain();
        } catch (IllegalStateException e) {
            thrown = true;
        }
        check(thrown && System.nanoTime() - start < 1_000_000_000, "nothing waits for the present thread after a hang");
        Frames.hung = false;
        stuck.countDown();
        PresentThread.stop();
        check(!ran[0].isAlive(), "the thread ends");
        HOOKS.handedOff = HOOKS.taken = 0;
        FramePath.reset();
    }

    private static final class Hooks implements PolydiumVulkanHooks {
        int inline, worker, handedOff, taken, discarded, created, destroyed, images, wide, high;
        boolean allow = true, fail;

        @Override
        public boolean allowPresentThread() { return allow; }
        @Override
        public void frameHandedOff() { handedOff++; }
        @Override
        public void presentingHandedOffFrame() {
            taken++;
            if (fail) throw new IllegalStateException("hook failed");
        }
        @Override
        public void beforeQueueSubmit(VkQueue queue, VkSubmitInfo2.Buffer submits, MemoryStack stack) {
            if (submits.get(0).pCommandBufferInfos() == null) discarded++;
        }
        @Override
        public void afterPresent(VkQueue queue, VkPresentInfoKHR info, int result, MemoryStack stack) {
            if (Thread.currentThread().getName().equals("Polydium Present")) worker++;
            else inline++;
        }
        @Override
        public void beforeCreateSwapchain(VkDevice device, VkSwapchainCreateInfoKHR info, MemoryStack stack) {
            images = info.minImageCount();
            wide = info.imageExtent().width();
            high = info.imageExtent().height();
        }
        @Override
        public void afterCreateSwapchain(VkDevice device, long swapchain, MemoryStack stack) { created++; }
        @Override
        public void beforeDestroySwapchain(VkDevice device, long swapchain) { destroyed++; }
    }

    private static final Hooks HOOKS = new Hooks();

    /** Registers the hooks the way the loader does for a mod's entrypoint. */
    // the loader keeps its entrypoints in private fields
    @SuppressWarnings("unchecked")
    private static void addHooks() throws Exception {
        Field field = FabricLoaderImpl.class.getDeclaredField("entrypointStorage");
        field.setAccessible(true);
        Object storage = field.get(FabricLoaderImpl.INSTANCE);
        Method entries = storage.getClass().getDeclaredMethod("getOrCreateEntries", String.class);
        entries.setAccessible(true);
        Class<?> entry = Class.forName(storage.getClass().getName() + "$Entry");
        ((List<Object>) entries.invoke(storage, PolydiumVulkanHooks.ENTRYPOINT)).add(Proxy.newProxyInstance(entry.getClassLoader(), new Class<?>[]{entry},
                (proxy, method, arguments) -> method.getName().equals("getOrCreate") ? HOOKS : method.getName().equals("isOptional") ? false : null));
    }

    private static void window() throws Exception {
        Class<?> surface = Class.forName("org.polyfrost.polydium.vulkan.bridge.VulkanSurface");
        var constructor = surface.getDeclaredConstructor();
        constructor.setAccessible(true);
        DisplaySdl.instance().setSurface((GpuSurface) constructor.newInstance());
        Display.setDisplayMode(new DisplayMode(640, 360));
        Display.create();
        if (MacPresenter.attached()) surfaces();
        MacPresenter.release();
        MainThread.run(MacPresenter::detach);

        frames(20);
        check(HOOKS.inline == 20 && HOOKS.worker == 0 && HOOKS.handedOff == 20, "the first frames stay on the render thread: " + HOOKS.inline + ", " + HOOKS.worker + ", " + HOOKS.handedOff);
        sized();
        // Some software drivers only present with vsync, which rules out the present thread and early images.
        boolean uncapped = uncapped();
        int early = uncapped ? 1 : 0;
        images(uncapped ? 4 : 3);
        if (uncapped) presentThreadFrames();

        if (uncapped) leftOutFrames();

        FramePath.reset();
        frames(3);
        change("vsync change", early, () -> Display.setVSyncEnabled(true));
        images(3);
        pickWorker();
        int before = HOOKS.worker;
        frames(3);
        check(HOOKS.worker == before, "vsync never uses the present thread");
        change("vsync off again", 0, () -> Display.setVSyncEnabled(false));
        int wide = HOOKS.wide;
        MainThread.run(() -> SDLVideo.SDL_SetWindowSize(DisplaySdl.instance().getHandle(), 800, 500));
        int created;
        do {
            created = HOOKS.created;
            frames(20);
            check(created < 200, "the swapchain settles after a resize");
        } while (HOOKS.created != created);
        check(HOOKS.wide != wide, "the window has a new size");
        sized();
        change("resize", early, Swapchain::resized);
        change("release", early, Swapchain::release);
        int presented = HOOKS.inline;
        change("minimise", early, () -> {
            // Display.update() would set the flag again from the real window.
            Swapchain.minimized = true;
            for (int i = 0; i < 3; i++) {
                draw(i);
                Frames.present();
            }
            PresentThread.drain();
            check(HOOKS.inline == presented, "nothing is presented while minimised");
            Swapchain.minimized = false;
        });
        Swapchain.earlyAcquire = false;
        frames(2);
        change("resize without early acquire", 0, Swapchain::resized);
        Swapchain.earlyAcquire = true;

        if (uncapped) {
            pickWorker();
            frames(2);
            HOOKS.fail = true;
            boolean thrown = false;
            try {
                frames(3);
            } catch (IllegalStateException e) {
                thrown = e.getMessage().equals("hook failed");
            }
            check(thrown, "a failed present reaches the render thread");
            HOOKS.fail = false;
        }
        Display.destroy();
        check(HOOKS.created == HOOKS.destroyed, "closing the window ends the swapchain");
        check(Vk.validationErrors == 0, "validation errors " + Vk.validationErrors);
    }

    private static void surfaces() throws Exception {
        Swapchain.keepWindow = false;
        for (int i = 0; i < 30; i++) {
            halves(i);
            surface(i);
        }
        long last = newest();
        Display.update();
        check(newest() == last, "a frame without draws is not shown");
        GL11.glClearColor(0, 0, 1, 1);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        Display.update();
        pixels(0xff0000ff, 0xff0000ff, "a frame that is only a clear");

        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        quad(0, -1, 1, 1, 0, 0);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        quad(-0.5f, -1, 1, 0, 1, 0);
        quad(0.5f, -1, 1, 1, 1, 1);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        Display.update();
        pixels(0xff00ff00, 0xff00ff00, "depth in the middle of a frame");

        GL11.glClearDepth(0.25);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        quad(0, -1, 1, 1, 0, 0);
        check(depthOmitted(), "clearing all of the depth does not attach it");
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
        check(depthOmitted(), "clearing the depth after a draw does not attach it");
        GL11.glClearDepth(1);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        Passes.finishWindow();
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        check(depthOmitted(), "finishing the window does not attach the depth");
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        quad(0, -1, 1, 0, 1, 0);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        check(!depthOmitted(), "the depth test attaches the depth");
        Display.update();
        pixels(0xffff0000, 0xffff0000, "a depth test after a clear");

        for (int i = 0; i < 6; i++) {
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            check(bottomLeft() == 0xffff0000, "a read of a cleared window: " + Integer.toHexString(bottomLeft()));
            halves(i);
            surface(i);
        }

        Swapchain.keepWindow = true;
        halves(0);
        surface(0);
        for (int i = 0; i < 3; i++) {
            halves(i);
            surface(i);
            check(bottomLeft() == ((i & 1) != 0 ? 0xff00ff00 : 0xff0000ff), "a kept window can be read after the swap");
        }
        Swapchain.keepWindow = false;

        int created = HOOKS.created;
        Display.setVSyncEnabled(true);
        frames(3);
        check(HOOKS.created == created + 1, "vsync goes through the swapchain");
        Display.setVSyncEnabled(false);
        for (int i = 0; i < 6; i++) {
            halves(i);
            surface(i);
        }
        int wide = GlState.defaultFramebuffer.width;
        MainThread.run(() -> SDLVideo.SDL_SetWindowSize(DisplaySdl.instance().getHandle(), 500, 300));
        for (int i = 0; i < 200 && GlState.defaultFramebuffer.width == wide; i++) {
            halves(i);
            Display.update();
        }
        check(GlState.defaultFramebuffer.width != wide, "the window has a new size");
        for (int i = 0; i < 6; i++) {
            halves(i);
            surface(i);
        }
        MainThread.run(() -> SDLVideo.SDL_SetWindowSize(DisplaySdl.instance().getHandle(), 640, 360));
        for (int i = 0; i < 200 && GlState.defaultFramebuffer.width != wide; i++) {
            halves(i);
            Display.update();
        }
        check(Vk.validationErrors == 0, "validation errors with surfaces " + Vk.validationErrors);
        Swapchain.restoreWindow();
        Swapchain.release();
        HOOKS.inline = HOOKS.worker = HOOKS.handedOff = HOOKS.taken = HOOKS.discarded = 0;
        FramePath.reset();
        System.out.println("surfaces ok");
    }

    private static void halves(int i) {
        boolean odd = (i & 1) != 0;
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        quad(0, -1, 0, odd ? 0 : 1, odd ? 1 : 0, 0);
        quad(0, 0, 1, odd ? 1 : 0, odd ? 0 : 1, 0);
    }

    private static void quad(float z, float bottom, float top, float red, float green, float blue) {
        GL11.glViewport(0, 0, GlState.defaultFramebuffer.width, GlState.defaultFramebuffer.height);
        GL11.glColor4f(red, green, blue, 1);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex3f(-1, bottom, z);
        GL11.glVertex3f(1, bottom, z);
        GL11.glVertex3f(1, top, z);
        GL11.glVertex3f(-1, top, z);
        GL11.glEnd();
    }

    private static void surface(int i) throws Exception {
        Display.update();
        boolean odd = (i & 1) != 0;
        pixels(odd ? 0xff00ff00 : 0xffff0000, odd ? 0xffff0000 : 0xff00ff00, "frame " + i);
    }

    private static boolean depthOmitted() throws Exception {
        Field field = GlFramebuffer.class.getDeclaredField("depthOmitted");
        field.setAccessible(true);
        return field.getBoolean(GlState.defaultFramebuffer);
    }

    private static int bottomLeft() {
        ByteBuffer pixel = BufferUtils.createByteBuffer(4);
        GL11.glReadPixels(0, 0, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
        return pixel.getInt(0);
    }

    private static long newest() throws Exception {
        long[] serials = (long[]) presenter("serials"), surfaces = (long[]) presenter("surfaces");
        int newest = 0;
        for (int i = 1; i < serials.length; i++) if (serials[i] > serials[newest]) newest = i;
        return serials[newest] == 0 ? 0 : surfaces[newest];
    }

    private static Object presenter(String name) throws Exception {
        Field field = MacPresenter.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(null);
    }

    private static void pixels(int bottom, int top, String what) throws Exception {
        Frames.waitIdle();
        long surface = newest();
        check(surface != 0, what + ": no surface");
        SharedLibrary library = Library.loadNative(PresentTest.class, "org.polyfrost.polydium", "/System/Library/Frameworks/IOSurface.framework/IOSurface");
        JNI.invokePPI(surface, 1, 0L, library.getFunctionAddress("IOSurfaceLock"));
        long base = JNI.invokePP(surface, library.getFunctionAddress("IOSurfaceGetBaseAddress"));
        long pitch = JNI.invokePP(surface, library.getFunctionAddress("IOSurfaceGetBytesPerRow"));
        long rows = JNI.invokePP(surface, library.getFunctionAddress("IOSurfaceGetHeight"));
        int first = MemoryUtil.memGetInt(base + 40), last = MemoryUtil.memGetInt(base + (rows - 1) * pitch + 40);
        JNI.invokePPI(surface, 1, 0L, library.getFunctionAddress("IOSurfaceUnlock"));
        check(rows == GlState.defaultFramebuffer.height, what + ": surface height " + rows);
        check(first == bottom && last == top, what + ": " + Integer.toHexString(first) + " below, " + Integer.toHexString(last) + " above");
    }

    private static void presentThreadFrames() throws Exception {
        pickWorker();
        frames(40);
        check(HOOKS.worker == 40 && HOOKS.taken == 40 && HOOKS.handedOff == 60, "the present thread presents " + HOOKS.worker);
        for (int i = 0; i < 20; i++) {
            draw(i);
            // Submits in the middle of a frame while the last one may still be on the other thread.
            if (i % 2 == 0) Frames.submit();
            else GL11.glFinish();
            Display.update();
            if (i % 5 == 0) Frames.finish(Frames.serial - 1);
        }
        PresentThread.drain();
        check(HOOKS.worker == 60, "submits in the middle of a frame");
        HOOKS.allow = false;
        frames(1);
        check(HOOKS.worker == 60, "a mod can keep the frame on the render thread");
        HOOKS.allow = true;

        FramePath.reset();
        frames(140);
        check(HOOKS.worker > 60, "the present thread gets its turn without help");
    }

    private static void leftOutFrames() throws Exception {
        Swapchain.anotherFrameFollows = true;
        for (boolean worker : new boolean[]{false, true}) {
            if (worker) pickWorker();
            else FramePath.reset();
            frames(2);
            int before = HOOKS.inline + HOOKS.worker;
            long soon = System.nanoTime() + 60_000_000_000L;
            PresentPace.presented(soon, soon, 0);
            frames(10);
            check(HOOKS.inline + HOOKS.worker == before, "frames that are not due are left out");
            Swapchain.anotherFrameFollows = false;
            frames(1);
            check(HOOKS.inline + HOOKS.worker == before + 1, "a frame that stays up is presented");
            Swapchain.anotherFrameFollows = true;
            PresentPace.reset();
            frames(1);
            check(HOOKS.inline + HOOKS.worker == before + 2, "a frame that is due is presented");
        }
        change("resize while frames are left out", 0, () -> {
            long soon = System.nanoTime() + 60_000_000_000L;
            PresentPace.presented(soon, soon, 0);
            Swapchain.resized();
        });
        Swapchain.anotherFrameFollows = false;
    }

    private static boolean uncapped() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer count = stack.mallocInt(1);
            Vk.check(KHRSurface.vkGetPhysicalDeviceSurfacePresentModesKHR(Vk.physicalDevice, Vk.surface, count, null), "count present modes");
            IntBuffer modes = stack.mallocInt(count.get(0));
            Vk.check(KHRSurface.vkGetPhysicalDeviceSurfacePresentModesKHR(Vk.physicalDevice, Vk.surface, count, modes), "list present modes");
            for (int i = 0; i < modes.capacity(); i++) {
                if (modes.get(i) == KHRSurface.VK_PRESENT_MODE_IMMEDIATE_KHR || modes.get(i) == KHRSurface.VK_PRESENT_MODE_MAILBOX_KHR) return true;
            }
            return false;
        }
    }

    private interface Action {
        void run() throws Exception;
    }

    /** Runs three frames after the action, which has to cost one swapchain and the given number of early images. */
    private static void change(String name, int discards, Action action) throws Exception {
        int discarded = HOOKS.discarded, created = HOOKS.created, destroyed = HOOKS.destroyed;
        action.run();
        frames(3);
        check(HOOKS.discarded == discarded + discards, name + ": early images dropped " + (HOOKS.discarded - discarded));
        check(HOOKS.created == created + 1 && HOOKS.destroyed == destroyed + 1, name + ": swapchains made " + (HOOKS.created - created));
    }

    private static void images(int wanted) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkSurfaceCapabilitiesKHR limits = VkSurfaceCapabilitiesKHR.malloc(stack);
            Vk.check(KHRSurface.vkGetPhysicalDeviceSurfaceCapabilitiesKHR(Vk.physicalDevice, Vk.surface, limits), "read the surface limits");
            int expected = Math.max(wanted, limits.minImageCount() + wanted - 3);
            if (limits.maxImageCount() != 0) expected = Math.min(expected, limits.maxImageCount());
            check(HOOKS.images == expected, "swapchain images: " + HOOKS.images + " instead of " + expected);
        }
    }

    private static void sized() {
        check(HOOKS.wide == GlState.defaultFramebuffer.width && HOOKS.high == GlState.defaultFramebuffer.height,
                "the swapchain has the size of the game: " + HOOKS.wide + "x" + HOOKS.high + ", " + GlState.defaultFramebuffer.width + "x" + GlState.defaultFramebuffer.height);
    }

    private static void draw(int i) {
        GL11.glClearColor((i & 31) / 31f, 0.5f, 0, 1);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
    }

    private static void frames(int count) {
        for (int i = 0; i < count; i++) {
            draw(i);
            Display.update();
        }
        PresentThread.drain();
    }

    private static void set(String name, Object value) throws Exception {
        Field field = FabricLoaderImpl.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(FabricLoaderImpl.INSTANCE, value);
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }
}
