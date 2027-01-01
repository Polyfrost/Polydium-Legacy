package org.polyfrost.polydium.vulkan.bridge;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.impl.FabricLoaderImpl;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.Platform;
import org.polyfrost.polydium.early.EarlyVulkan;
import org.polyfrost.polydium.early.LunarGuard;
import org.polyfrost.polydium.vulkan.vk.Gpus;
import org.polyfrost.polydium.vulkan.vk.Vk;

/** Checks the choice of the graphics API, then opens a real window through Pylon and presents to it with and without vsync and after a resize. */
public final class WindowTest {
    private static Path game;

    public static void main(String[] args) throws Exception {
        gpus();
        decisions();
        refusals();
        freshGame();
        save("graphics-api", "vulkan");
        // Keeps the prompt from looking into this user's own folders.
        save("auto-vulkan", "checked");
        if (!EarlyVulkan.startsOnVulkan()) throw new AssertionError(EarlyVulkan.unavailableReason());
        expect("vulkan", "checked", false);
        VulkanSurface.install();
        Display.setDisplayMode(new DisplayMode(640, 360));
        Display.create();
        expect("vulkan", "checked", true);
        System.out.println(GL11.glGetString(GL11.GL_RENDERER) + " | " + GL11.glGetString(GL11.GL_VERSION));
        frames(30);
        EarlyVulkan.loadFinished(true);
        expect("vulkan", "checked", false);
        if (saved("vulkan-worked") == null) throw new AssertionError("vulkan-worked");
        Display.setVSyncEnabled(true);
        frames(30);
        Display.setVSyncEnabled(false);
        Display.setDisplayMode(new DisplayMode(800, 500));
        frames(30);
        Display.destroy();
        if (Vk.validationErrors != 0) throw new AssertionError("validation errors " + Vk.validationErrors);
        System.out.println("window ok");
        System.exit(0);
    }

    private static void gpus() throws Exception {
        for (String name : new String[]{"NVIDIA GeForce RTX 4070", "AMD Radeon RX 6600 XT", "Intel(R) Arc(TM) A770 Graphics", "Radeon (TM) RX 480 Graphics", "Radeon RX Vega", "AMD Radeon PRO W7900"}) {
            if (!Gpus.discrete(name)) throw new AssertionError(name);
        }
        for (String name : new String[]{"Intel(R) UHD Graphics 630", "Intel(R) Arc(TM) Graphics", "AMD Radeon(TM) Graphics", "AMD Radeon(TM) RX Vega 11 Graphics", "AMD Radeon 780M Graphics", "Microsoft Basic Display Adapter"}) {
            if (Gpus.discrete(name)) throw new AssertionError(name);
        }
        // An Iris 5100 and a UHD 630 through MoltenVK, a GeForce through Dozen and through its own driver.
        if (!Gpus.broken(14, 0x8086, 0x0A2E) || Gpus.broken(14, 0x8086, 0x3E9B) || !Gpus.broken(23, 0x10DE, 0x2484) || Gpus.broken(4, 0x10DE, 0x2484)) throw new AssertionError("broken drivers");
    }

    private static void decisions() throws Exception {
        // LWJGL has to see the real platform before the test hides an Apple one.
        Platform.getArchitecture();
        String arch = System.setProperty("os.arch", "test");
        for (boolean eligible : new boolean[]{true, false}) {
            System.setProperty("polydium.vulkanEligible", Boolean.toString(eligible));
            decide(null, null, eligible, eligible ? "vulkan" : "opengl", eligible ? "" : "opengl");
            // Only OpenGL that was selected for lack of a discrete GPU is decided again.
            decide("opengl", "opengl", eligible, eligible ? "vulkan" : "opengl", eligible ? "" : "opengl");
            decide("opengl", "checked", false, "opengl", "checked");
            decide("opengl", null, false, "opengl", null);
            decide("default", "opengl", false, "default", "opengl");
            decide("default", "checked", false, "default", "checked");
            decide("default", "vulkan-failed", false, "default", "vulkan-failed");
            decide("vulkan", null, true, "vulkan", null);
            decide("vulkan", "", true, "vulkan", "");
            decide("vulkan", "checked", true, "vulkan", "checked");
        }
        System.clearProperty("polydium.vulkanEligible");

        for (boolean discrete : new boolean[]{true, false}) {
            freshGame();
            save("discrete-gpu", Boolean.toString(discrete));
            select(discrete, discrete ? "vulkan" : "opengl", discrete ? "" : "opengl");
        }
        // An old answer needs a new probe, which must not run after one that crashed.
        freshGame();
        save("discrete-gpu", "true");
        Files.setLastModifiedTime(game.resolve("polydium/discrete-gpu"), FileTime.from(Instant.now().minus(Duration.ofDays(31))));
        save("vulkan-probe", "");
        select(false, "default", null);

        System.setProperty("polydium.vulkanEligible", "true");
        settle(null, false, true, "vulkan", "checked");
        settle(null, true, false, "opengl", "vulkan-failed");
        settle("no driver", false, false, "default", "vulkan-failed");
        // The player's own choice stays, also on an integrated GPU.
        freshGame();
        save("graphics-api", "vulkan");
        save("auto-vulkan", "checked");
        if (!EarlyVulkan.settle(null, true) || EarlyVulkan.settle("no driver", true)) throw new AssertionError("picked Vulkan");
        expect("vulkan", "checked", false);

        crashes();
        switches();
        picksAndNotices();
        packs();
        System.clearProperty("polydium.vulkanEligible");
        System.setProperty("os.arch", arch);
    }

    private static void refusals() throws Exception {
        freshGame();
        save("graphics-api", "vulkan");
        save("auto-vulkan", "checked");
        starts(null);
        EarlyVulkan.markVulkanStart(true);
        EarlyVulkan.refused(Vk.driverId, "refused");
        for (int i = 0; i < 2; i++) {
            nextLaunch();
            starts("refused");
        }
        EarlyVulkan.pick("vulkan");
        nextLaunch();
        starts(null);
        EarlyVulkan.refused("another driver", "refused");
        nextLaunch();
        starts(null);
        if (saved("vulkan-refused") != null) throw new AssertionError("vulkan-refused");
    }

    private static void starts(String refusal) {
        boolean vulkan = EarlyVulkan.startsOnVulkan();
        if (vulkan != (refusal == null) || !Objects.equals(EarlyVulkan.unavailableReason(), refusal)) throw new AssertionError(EarlyVulkan.unavailableReason());
        expect("vulkan", "checked", false);
    }

    private static void crashes() throws Exception {
        unfinishedStart();
        select(false, "default", "vulkan-failed");
        nextLaunch();
        select(false, "default", "vulkan-failed");
        EarlyVulkan.pick("vulkan");
        nextLaunch();
        select(true, "vulkan", "checked");

        unfinishedStart();
        save("vulkan-worked", "");
        select(false, "vulkan", "checked");
        nextLaunch();
        select(true, "vulkan", "checked");
        nextLaunch();
        select(false, "default", "vulkan-failed");

        unfinishedStart();
        Files.writeString(game.resolve("hs_err_pid1.log"), "# There is insufficient memory for the Java Runtime Environment to continue.");
        select(true, "vulkan", "checked");

        StackTraceElement pump = new StackTraceElement("org.lwjgl.sdl.SDLEvents", "SDL_PollEvent", null, 0);
        StackTraceElement renderer = new StackTraceElement("org.polyfrost.polydium.vulkan.vk.Vk", "check", null, 0);
        StackTraceElement mod = new StackTraceElement("example.Mod", "init", null, 0);
        crash(false, mod);
        crash(false, mod, pump, renderer);
        crash(true, renderer, pump);
        crash(true, mod, renderer);

        String elsewhere = "java.lang.Exception: test\n\tat example.Mod.init(Mod.java:1)\n";
        String rendering = "\tat org.polyfrost.polydium.vulkan.vk.Vk.check(Vk.java:1)\n";
        report(true, "Initializing game", elsewhere);
        report(true, "Initializing game", elsewhere + "\tat org.lwjgl.sdl.SDLEvents.SDL_PollEvent(SDLEvents.java:1)\n" + rendering);
        report(false, "Initializing game", elsewhere + "Caused by: java.lang.Exception\n" + rendering);
        report(false, "Initializing game", "java.lang.Exception: no frames\n");
        report(false, "Rendering screen", elsewhere);
        // A native crash after the report, and a report from before the start, say nothing.
        writeReport("Initializing game", elsewhere);
        Path nativeCrash = game.resolve("hs_err_pid1.log");
        Files.writeString(nativeCrash, "SIGSEGV");
        Files.setLastModifiedTime(nativeCrash, FileTime.from(Instant.now().plusSeconds(5)));
        select(false, "default", "vulkan-failed");
        Files.setLastModifiedTime(writeReport("Initializing game", elsewhere), FileTime.from(Instant.now().minusSeconds(60)));
        select(false, "default", "vulkan-failed");
    }

    private static void report(boolean vulkan, String description, String trace) throws Exception {
        writeReport(description, trace);
        select(vulkan, vulkan ? "vulkan" : "default", vulkan ? "checked" : "vulkan-failed");
    }

    private static Path writeReport(String description, String trace) throws Exception {
        unfinishedStart();
        Path report = Files.createDirectories(game.resolve("crash-reports")).resolve("crash-2026-01-01_00.00.00-client.txt");
        return Files.writeString(report, "---- Minecraft Crash Report ----\n\nDescription: " + description + "\n\n" + trace
                + "\nA detailed walkthrough of the error, its code path and all known details is as follows:\n" + "\tat org.polyfrost.polydium.vulkan.vk.Vk.init(Vk.java:1)\n");
    }

    private static void switches() throws Exception {
        freshGame();
        save("graphics-api", "vulkan");
        System.setProperty("polydium.disable", "Other, VulkanBackendList");
        select(false, "vulkan", null);
        System.setProperty("polydium.disable", "AutoVulkan");
        freshGame();
        select(false, "default", null);
        System.clearProperty("polydium.disable");
        if (EarlyVulkan.disabled("AutoVulkan")) throw new AssertionError("disabled without the property");

        LunarGuard.check();
        System.setProperty("lunar.test", "");
        try {
            LunarGuard.check();
            throw new AssertionError("Lunar is not found");
        } catch (IllegalStateException expected) {
            System.clearProperty("lunar.test");
        }
    }

    private static void crash(boolean unfinished, StackTraceElement... trace) throws Exception {
        unfinishedStart();
        Exception cause = new Exception();
        cause.setStackTrace(trace);
        Exception exception = new Exception(cause);
        exception.setStackTrace(new StackTraceElement[0]);
        EarlyVulkan.crashed(exception);
        expect("vulkan", "checked", unfinished);
    }

    private static void picksAndNotices() throws Exception {
        freshGame();
        System.setProperty("polydium.vulkanEligible", "false");
        select(false, "opengl", "opengl");
        finish(false, null);
        EarlyVulkan.pick("opengl");
        System.setProperty("polydium.vulkanEligible", "true");
        nextLaunch();
        select(false, "opengl", "checked");
        finish(false, null);
        EarlyVulkan.pick("vulkan");
        nextLaunch();
        finish(true, null);
        // The notice comes back until it was shown.
        nextLaunch();
        finish(false, "opengl");
        nextLaunch();
        finish(false, "opengl");
        EarlyVulkan.switchShown();
        nextLaunch();
        finish(false, null);

        // A first install has nothing to compare with, an existing one ran on OpenGL before.
        freshGame();
        select(true, "vulkan", "");
        finish(true, null);
        freshGame();
        Files.writeString(game.resolve("options.txt"), "");
        select(true, "vulkan", "");
        finish(true, "vulkan");
    }

    private static void finish(boolean vulkan, String notice) {
        EarlyVulkan.loadFinished(vulkan);
        if (!Objects.equals(EarlyVulkan.switchedTo(), notice)) throw new AssertionError("notice " + EarlyVulkan.switchedTo() + " instead of " + notice);
    }

    private static void packs() throws Exception {
        for (String[] pack : new String[][]{{"yosbr", "yosbr/polydium/graphics-api"}, {"config_manager", "modpack_defaults/polydium/graphics-api"},
                {"defaultoptions", "defaultoptions/extra/polydium/graphics-api"}}) {
            freshGame();
            Path file = game.resolve(pack[1]);
            Files.createDirectories(file.getParent());
            Files.writeString(file, "opengl\n");
            InvocationHandler metadata = (proxy, method, args) -> method.getName().equals("getId") ? pack[0] : List.of();
            Object mod = Proxy.newProxyInstance(WindowTest.class.getClassLoader(), new Class<?>[]{ModContainer.class}, (proxy, method, args) -> Proxy.newProxyInstance(WindowTest.class.getClassLoader(), new Class<?>[]{ModMetadata.class}, metadata));
            loaderField("mods", List.of(mod));
            select(false, "opengl", null);
        }
        loaderField("mods", List.of());
    }

    private static void decide(String api, String marker, boolean vulkan, String newApi, String newMarker) throws Exception {
        freshGame();
        if (api != null) save("graphics-api", api);
        if (marker != null) save("auto-vulkan", marker);
        select(vulkan, newApi, newMarker);
    }

    private static void settle(String reason, boolean integrated, boolean vulkan, String api, String marker) throws Exception {
        freshGame();
        select(true, "vulkan", "");
        if (EarlyVulkan.settle(reason, integrated) != vulkan) throw new AssertionError("settle " + reason + " " + integrated);
        expect(api, marker, true);
    }

    private static void unfinishedStart() throws Exception {
        freshGame();
        save("graphics-api", "vulkan");
        save("auto-vulkan", "checked");
        save("vulkan-start", "");
    }

    private static void select(boolean vulkan, String api, String marker) {
        if (EarlyVulkan.selectsVulkan() != vulkan) throw new AssertionError("starts on Vulkan: " + !vulkan);
        expect(api, marker, vulkan);
    }

    private static void expect(String api, String marker, boolean started) {
        String state = saved("graphics-api") + ", " + saved("auto-vulkan") + ", " + (saved("vulkan-start") != null);
        String expected = (api.equals("default") && saved("graphics-api") == null ? null : api) + ", " + marker + ", " + started;
        if (!state.equals(expected)) throw new AssertionError(state + " instead of " + expected);
    }

    private static void freshGame() throws Exception {
        game = Files.createTempDirectory("polydium");
        loaderField("gameDir", game);
        loaderField("configDir", game);
        nextLaunch();
    }

    private static void nextLaunch() throws Exception {
        for (Field field : EarlyVulkan.class.getDeclaredFields()) {
            if (Modifier.isFinal(field.getModifiers())) continue;
            field.setAccessible(true);
            field.set(null, field.getType() == boolean.class ? false : null);
        }
    }

    private static void loaderField(String name, Object value) throws Exception {
        Field field = FabricLoaderImpl.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(FabricLoaderImpl.INSTANCE, value);
    }

    private static void save(String name, String value) throws Exception {
        Path file = game.resolve("polydium").resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, value);
    }

    private static String saved(String name) {
        try {
            return Files.readString(game.resolve("polydium").resolve(name)).strip();
        } catch (IOException e) {
            return null;
        }
    }

    private static void frames(int count) {
        for (int i = 0; i < count; i++) {
            GL11.glClearColor(i / (float) count, 0.5f, 0, 1);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            Display.update();
        }
    }
}
