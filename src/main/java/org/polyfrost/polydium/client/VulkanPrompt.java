package org.polyfrost.polydium.client;

import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.VulkanScreen.Choice;
import org.polyfrost.polydium.early.EarlyVulkan;
import org.polyfrost.polydium.vulkan.bridge.VulkanLauncher;

/** Offers Vulkan once and tells the player when the graphics API changed. */
// Java while the renderer is in development
@SuppressWarnings("PreferKotlin")
public final class VulkanPrompt {
    private static boolean loaded;

    private VulkanPrompt() {
    }

    public static void frameDone(Minecraft minecraft) {
        if (!loaded) {
            // The first title screen frame needs pipelines that nothing before it does, so loading ends after it.
            loaded = true;
            EarlyVulkan.loadFinished(VulkanLauncher.active());
        }
        String switchedTo = EarlyVulkan.switchedTo();
        if (switchedTo == null && !EarlyVulkan.promptPending() || minecraft.player == null || minecraft.screen != null) return;
        if (switchedTo != null) {
            EarlyVulkan.switchShown();
            minecraft.setScreen(switchNotice(switchedTo.equals("vulkan")));
        } else {
            EarlyVulkan.promptDone();
            if (!VulkanLauncher.active()) minecraft.setScreen(prompt());
        }
    }

    private static VulkanScreen switchNotice(boolean vulkan) {
        return new VulkanScreen(vulkan ? "Switched to Vulkan" : "Switched to OpenGL",
                vulkan ? "The game switched from OpenGL to Vulkan, which usually gives higher FPS.\nIf something looks wrong, you can change the graphics API in Video Settings → Polydium."
                        : "The game switched from Vulkan to OpenGL.\nYou can change the graphics API in Video Settings → Polydium.",
                320, vulkan ? "graphics_api_opengl" : "graphics_api_vulkan", 80, null,
                new Choice("OK", () -> {
                }));
    }

    private static VulkanScreen prompt() {
        return new VulkanScreen("Try Vulkan with Polydium",
                """
                        Polydium now adds Vulkan support to this version of Minecraft.

                        §lIt is very likely your FPS will be better with Vulkan.§r

                        Try it out and see if your FPS is better! You can switch anytime in Video Settings → Polydium → Graphics API.""",
                Integer.MAX_VALUE, "vulkan_prompt", 171, "Takes effect after restarting the game.",
                new Choice("Use Vulkan", () -> EarlyVulkan.pick("vulkan")),
                new Choice("Not Now", () -> {
                }));
    }
}
