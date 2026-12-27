package org.polyfrost.polydium.vulkan.vk;

import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkDeviceCreateInfo;
import org.lwjgl.vulkan.VkInstanceCreateInfo;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPresentInfoKHR;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkSubmitInfo2;
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR;
import org.polyfrost.polydium.api.PolydiumVulkanHooks;
import org.polyfrost.polydium.early.EarlyVulkan;

public final class VulkanHooks {
    private static final PolydiumVulkanHooks[] HOOKS = FabricLoader.getInstance()
            .getEntrypoints(PolydiumVulkanHooks.ENTRYPOINT, PolydiumVulkanHooks.class)
            .toArray(PolydiumVulkanHooks[]::new);

    private static final boolean PRESENT_THREAD = !EarlyVulkan.disabled("PresentThread");

    private VulkanHooks() {
    }

    public static void beforeCreateInstance(VkInstanceCreateInfo info, MemoryStack stack) {
        for (PolydiumVulkanHooks hooks : HOOKS)
            hooks.beforeCreateInstance(info, stack);
    }

    public static void beforeCreateDevice(VkPhysicalDevice physicalDevice, VkDeviceCreateInfo info, MemoryStack stack) {
        for (PolydiumVulkanHooks hooks : HOOKS)
            hooks.beforeCreateDevice(physicalDevice, info, stack);
    }

    public static void beforeCreateSwapchain(VkDevice device, VkSwapchainCreateInfoKHR info, MemoryStack stack) {
        for (PolydiumVulkanHooks hooks : HOOKS)
            hooks.beforeCreateSwapchain(device, info, stack);
    }

    public static void afterCreateSwapchain(VkDevice device, long swapchain, MemoryStack stack) {
        for (PolydiumVulkanHooks hooks : HOOKS)
            hooks.afterCreateSwapchain(device, swapchain, stack);
    }

    public static void beforeDestroySwapchain(VkDevice device, long swapchain) {
        for (PolydiumVulkanHooks hooks : HOOKS)
            hooks.beforeDestroySwapchain(device, swapchain);
    }

    public static void beforeQueueSubmit(VkQueue queue, VkSubmitInfo2.Buffer submits, MemoryStack stack) {
        for (PolydiumVulkanHooks hooks : HOOKS)
            hooks.beforeQueueSubmit(queue, submits, stack);
    }

    public static void beforePresent(VkQueue queue, VkPresentInfoKHR info, MemoryStack stack) {
        for (PolydiumVulkanHooks hooks : HOOKS)
            hooks.beforePresent(queue, info, stack);
    }

    public static void afterPresent(VkQueue queue, VkPresentInfoKHR info, int result, MemoryStack stack) {
        for (PolydiumVulkanHooks hooks : HOOKS)
            hooks.afterPresent(queue, info, result, stack);
    }

    public static boolean allowPresentThread() {
        if (!PRESENT_THREAD) return false;
        for (PolydiumVulkanHooks hooks : HOOKS)
            if (!hooks.allowPresentThread())
                return false;

        return true;
    }

    public static void frameHandedOff() {
        for (PolydiumVulkanHooks hooks : HOOKS)
            hooks.frameHandedOff();
    }

    public static void presentingHandedOffFrame() {
        for (PolydiumVulkanHooks hooks : HOOKS)
            hooks.presentingHandedOffFrame();
    }
}
