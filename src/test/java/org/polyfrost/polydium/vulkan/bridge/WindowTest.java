package org.polyfrost.polydium.vulkan.bridge;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.impl.FabricLoaderImpl;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import org.lwjgl.opengl.GL11;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.vulkan.vk.Gpus;
import org.polyfrost.polydium.vulkan.vk.Vk;

/** Opens a real window through Pylon and presents to it with and without vsync and after a resize. */
public final class WindowTest {
    public static void main(String[] args) throws Exception {
        gpus();
        Path directory = Files.createTempDirectory("polydium");
        for (String name : new String[]{"gameDir", "configDir"}) {
            Field field = FabricLoaderImpl.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(FabricLoaderImpl.INSTANCE, directory);
        }
        VulkanSurface.install();
        Display.setDisplayMode(new DisplayMode(640, 360));
        Display.create();
        if (PolydiumConfig.INSTANCE.vulkan) throw new AssertionError("The option has to stay off until a frame was shown");
        System.out.println(GL11.glGetString(GL11.GL_RENDERER) + " | " + GL11.glGetString(GL11.GL_VERSION));
        frames(30);
        if (!PolydiumConfig.INSTANCE.vulkan) throw new AssertionError("The option has to come back after the first frame");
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
        Path devices = Files.createTempDirectory("pci");
        for (String[] gpu : new String[][]{{"0", "0x8086", "0x3e9b"}, {"1", "0x10de", "0x1180"}}) {
            Path path = Files.createDirectory(devices.resolve(gpu[2]));
            Files.writeString(path.resolve("boot_vga"), gpu[0] + "\n");
            Files.writeString(path.resolve("vendor"), gpu[1] + "\n");
            Files.writeString(path.resolve("device"), gpu[2] + "\n");
        }
        if (Gpus.discreteOnLinux(devices, 0x8086, 0x3E9B) == null || Gpus.discreteOnLinux(devices, 0x10DE, 0x1180) != null) throw new AssertionError("GPU that drives the screen");
    }

    private static void frames(int count) {
        for (int i = 0; i < count; i++) {
            GL11.glClearColor(i / (float) count, 0.5f, 0, 1);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            Display.update();
        }
    }
}
