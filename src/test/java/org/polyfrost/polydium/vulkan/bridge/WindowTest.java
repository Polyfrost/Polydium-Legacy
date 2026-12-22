package org.polyfrost.polydium.vulkan.bridge;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.impl.FabricLoaderImpl;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import org.lwjgl.opengl.GL11;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.vulkan.vk.Vk;

/** Opens a real window through Pylon and presents to it with and without vsync and after a resize. */
public final class WindowTest {
    public static void main(String[] args) throws Exception {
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

    private static void frames(int count) {
        for (int i = 0; i < count; i++) {
            GL11.glClearColor(i / (float) count, 0.5f, 0, 1);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            Display.update();
        }
    }
}
