package org.polyfrost.polydium.vulkan.bridge;

import java.lang.reflect.Field;
import net.fabricmc.loader.api.FabricLoader;
import org.polyfrost.polydium.early.EarlyVulkan;
import org.polyfrost.polydium.vulkan.vk.Vk;

/** Decides before the first GL class loads whether this run renders through Vulkan. */
public final class VulkanLauncher {
    private static boolean active;

    private VulkanLauncher() {
    }

    public static boolean active() {
        return active;
    }

    /** Called while mixin configs load. Any failure leaves the game on OpenGL. */
    public static void install() {
        if (!EarlyVulkan.startsOnVulkan()) return;
        try {
            ClassLoader loader = VulkanLauncher.class.getClassLoader();
            GlRedirect redirect = new GlRedirect(name -> loader.getResourceAsStream(name + ".class"));
            Field delegateField = loader.getClass().getDeclaredField("delegate");
            delegateField.setAccessible(true);
            Object delegate = delegateField.get(loader);
            Field transformerField = delegate.getClass().getDeclaredField("mixinTransformer");
            transformerField.setAccessible(true);
            transformerField.set(delegate, new GlTransformer<>(transformerField.get(delegate), redirect));
            Vk.cacheDirectory = FabricLoader.getInstance().getGameDir().resolve(".polydium");
            System.setProperty("fabric.polydium.backend", "vulkan");
            active = true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            Vk.LOGGER.error("Could not redirect OpenGL, staying on it", e);
            EarlyVulkan.unavailable(e.toString());
        }
    }

    public static void preLaunch() {
        if (active) VulkanSurface.install();
    }
}
