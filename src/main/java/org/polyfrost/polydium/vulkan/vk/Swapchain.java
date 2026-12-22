package org.polyfrost.polydium.vulkan.vk;

import java.nio.IntBuffer;
import java.nio.LongBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.KHRSurface;
import org.lwjgl.vulkan.KHRSwapchain;
import org.lwjgl.vulkan.KHRSynchronization2;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.lwjgl.vulkan.VkImageBlit;
import org.lwjgl.vulkan.VkImageMemoryBarrier2;
import org.lwjgl.vulkan.VkPresentInfoKHR;
import org.lwjgl.vulkan.VkSemaphoreCreateInfo;
import org.lwjgl.vulkan.VkSurfaceCapabilitiesKHR;
import org.lwjgl.vulkan.VkSurfaceFormatKHR;
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR;
import org.polyfrost.polydium.vulkan.gl.GlState;
import org.polyfrost.polydium.vulkan.gl.GlTexture;
import org.polyfrost.polydium.vulkan.gl.Passes;

/** Presents the default framebuffer. */
public final class Swapchain {
    private static final int ACQUIRE_SEMAPHORES = 4;

    /** Set by the window: false selects the lowest-latency mode without a frame cap. */
    public static boolean vsync;

    private static long swapchain;
    private static int format;
    private static int width, height;
    private static boolean createdVsync;
    private static boolean stale = true;
    private static long[] images = {};
    private static long[] presentSemaphores = {};
    private static final long[] acquireSemaphores = new long[ACQUIRE_SEMAPHORES];
    private static int acquireIndex;

    private Swapchain() {
    }

    static void present() {
        GlTexture source = GlState.defaultFramebuffer.color[0];
        if (source == null || source.width <= 0 || source.height <= 0) {
            Frames.submit();
            return;
        }
        if (!vsync && MacPresenter.attached()) {
            presentSurface(source);
            return;
        }
        MacPresenter.hide();
        if (stale || createdVsync != vsync) create(source);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            int image = swapchain == 0 ? -1 : acquire(stack);
            if (image < 0) {
                Frames.submit();
                return;
            }
            Passes.finishWindow();
            blit(stack, Frames.presentCmd(), source, images[image], width, height, KHRSwapchain.VK_IMAGE_LAYOUT_PRESENT_SRC_KHR);
            long acquired = acquireSemaphores[acquireIndex];
            acquireIndex = (acquireIndex + 1) % ACQUIRE_SEMAPHORES;
            Frames.submit(acquired, presentSemaphores[image]);
            VkPresentInfoKHR info = VkPresentInfoKHR.calloc(stack).sType$Default().pWaitSemaphores(stack.longs(presentSemaphores[image]))
                .swapchainCount(1).pSwapchains(stack.longs(swapchain)).pImageIndices(stack.ints(image));
            int result = KHRSwapchain.vkQueuePresentKHR(Vk.queue, info);
            if (result == KHRSwapchain.VK_ERROR_OUT_OF_DATE_KHR || result == KHRSwapchain.VK_SUBOPTIMAL_KHR) stale = true;
            else Vk.check(result, "present");
        }
    }

    private static void presentSurface(GlTexture source) {
        long image = MacPresenter.acquire(source.width, source.height);
        if (image != 0) {
            Passes.finishWindow();
            try (MemoryStack stack = MemoryStack.stackPush()) {
                blit(stack, Frames.cmd, source, image, source.width, source.height, VK12.VK_IMAGE_LAYOUT_GENERAL);
            }
        }
        Frames.submit();
    }

    private static int acquire(MemoryStack stack) {
        IntBuffer index = stack.mallocInt(1);
        for (int attempt = 0; attempt < 2; attempt++) {
            int result = KHRSwapchain.vkAcquireNextImageKHR(Vk.device, swapchain, 1_000_000_000L, acquireSemaphores[acquireIndex], 0, index);
            if (result == VK12.VK_SUCCESS) return index.get(0);
            if (result == KHRSwapchain.VK_SUBOPTIMAL_KHR) {
                stale = true;
                return index.get(0);
            }
            if (result != KHRSwapchain.VK_ERROR_OUT_OF_DATE_KHR) {
                Vk.check(result, "acquire a swapchain image");
                return -1;
            }
            create(GlState.defaultFramebuffer.color[0]);
            if (swapchain == 0) return -1;
        }
        return -1;
    }

    private static void blit(MemoryStack stack, VkCommandBuffer cmd, GlTexture source, long image, int width, int height, int layout) {
        Frames.fullBarrier(cmd);
        barrier(stack, cmd, image, 0, VK12.VK_ACCESS_TRANSFER_WRITE_BIT, VK12.VK_IMAGE_LAYOUT_UNDEFINED, VK12.VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL);
        VkImageBlit.Buffer region = VkImageBlit.calloc(1, stack);
        region.srcSubresource().aspectMask(VK12.VK_IMAGE_ASPECT_COLOR_BIT).layerCount(1);
        region.dstSubresource().aspectMask(VK12.VK_IMAGE_ASPECT_COLOR_BIT).layerCount(1);
        region.srcOffsets(0).set(0, source.height, 0);
        region.srcOffsets(1).set(source.width, 0, 1);
        region.dstOffsets(0).set(0, 0, 0);
        region.dstOffsets(1).set(width, height, 1);
        boolean scaled = width != source.width || height != source.height;
        VK12.vkCmdBlitImage(cmd, source.image, VK12.VK_IMAGE_LAYOUT_GENERAL, image, VK12.VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, region,
            scaled ? VK12.VK_FILTER_LINEAR : VK12.VK_FILTER_NEAREST);
        source.lastUsed = Frames.serial;
        barrier(stack, cmd, image, VK12.VK_ACCESS_TRANSFER_WRITE_BIT, 0,
            VK12.VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, layout);
    }

    private static void barrier(MemoryStack stack, VkCommandBuffer cmd, long image, long from, long to, int oldLayout, int newLayout) {
        VkImageMemoryBarrier2.Buffer barrier = VkImageMemoryBarrier2.calloc(1, stack).sType$Default()
            .srcStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_TRANSFER_BIT_KHR).srcAccessMask(from)
            .dstStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_TRANSFER_BIT_KHR).dstAccessMask(to)
            .oldLayout(oldLayout).newLayout(newLayout)
            .srcQueueFamilyIndex(VK12.VK_QUEUE_FAMILY_IGNORED).dstQueueFamilyIndex(VK12.VK_QUEUE_FAMILY_IGNORED).image(image);
        barrier.subresourceRange().set(VK12.VK_IMAGE_ASPECT_COLOR_BIT, 0, 1, 0, 1);
        KHRSynchronization2.vkCmdPipelineBarrier2KHR(cmd, VkDependencyInfo.calloc(stack).sType$Default().pImageMemoryBarriers(barrier));
    }

    private static void create(GlTexture source) {
        destroySwapchain();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            if (acquireSemaphores[0] == 0) for (int i = 0; i < ACQUIRE_SEMAPHORES; i++) acquireSemaphores[i] = semaphore(stack);
            if (format == 0) format = pickFormat(stack);
            VkSurfaceCapabilitiesKHR capabilities = VkSurfaceCapabilitiesKHR.malloc(stack);
            Vk.check(KHRSurface.vkGetPhysicalDeviceSurfaceCapabilitiesKHR(Vk.physicalDevice, Vk.surface, capabilities), "read the surface size");
            int fixed = capabilities.currentExtent().width();
            width = fixed != -1 ? fixed : Math.clamp(source.width, capabilities.minImageExtent().width(), capabilities.maxImageExtent().width());
            height = fixed != -1 ? capabilities.currentExtent().height() : Math.clamp(source.height, capabilities.minImageExtent().height(), capabilities.maxImageExtent().height());
            // A minimised window has no size; keep rendering without presenting.
            if (width == 0 || height == 0) return;
            int count = Math.max(3, capabilities.minImageCount());
            if (capabilities.maxImageCount() != 0) count = Math.min(count, capabilities.maxImageCount());
            VkSwapchainCreateInfoKHR info = VkSwapchainCreateInfoKHR.calloc(stack).sType$Default().surface(Vk.surface).minImageCount(count)
                .imageFormat(format).imageColorSpace(KHRSurface.VK_COLOR_SPACE_SRGB_NONLINEAR_KHR).imageArrayLayers(1)
                .imageUsage(VK12.VK_IMAGE_USAGE_TRANSFER_DST_BIT).preTransform(capabilities.currentTransform())
                .compositeAlpha(KHRSurface.VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR).presentMode(presentMode(stack)).clipped(true);
            info.imageExtent().set(width, height);
            LongBuffer handle = stack.mallocLong(1);
            Vk.check(KHRSwapchain.vkCreateSwapchainKHR(Vk.device, info, null, handle), "create the swapchain");
            swapchain = handle.get(0);
            IntBuffer imageCount = stack.mallocInt(1);
            Vk.check(KHRSwapchain.vkGetSwapchainImagesKHR(Vk.device, swapchain, imageCount, null), "list swapchain images");
            LongBuffer list = stack.mallocLong(imageCount.get(0));
            Vk.check(KHRSwapchain.vkGetSwapchainImagesKHR(Vk.device, swapchain, imageCount, list), "list swapchain images");
            images = new long[imageCount.get(0)];
            presentSemaphores = new long[images.length];
            for (int i = 0; i < images.length; i++) {
                images[i] = list.get(i);
                presentSemaphores[i] = semaphore(stack);
            }
            createdVsync = vsync;
            stale = false;
        }
    }

    private static long semaphore(MemoryStack stack) {
        LongBuffer out = stack.mallocLong(1);
        Vk.check(VK12.vkCreateSemaphore(Vk.device, VkSemaphoreCreateInfo.calloc(stack).sType$Default(), null, out), "create a semaphore");
        return out.get(0);
    }

    private static int pickFormat(MemoryStack stack) {
        IntBuffer count = stack.mallocInt(1);
        Vk.check(KHRSurface.vkGetPhysicalDeviceSurfaceFormatsKHR(Vk.physicalDevice, Vk.surface, count, null), "list surface formats");
        try (VkSurfaceFormatKHR.Buffer formats = VkSurfaceFormatKHR.malloc(count.get(0))) {
            Vk.check(KHRSurface.vkGetPhysicalDeviceSurfaceFormatsKHR(Vk.physicalDevice, Vk.surface, count, formats), "list surface formats");
            for (int i = 0; i < count.get(0); i++) {
                int candidate = formats.get(i).format();
                if (formats.get(i).colorSpace() == KHRSurface.VK_COLOR_SPACE_SRGB_NONLINEAR_KHR
                    && (candidate == VK12.VK_FORMAT_B8G8R8A8_UNORM || candidate == VK12.VK_FORMAT_R8G8B8A8_UNORM)) return candidate;
            }
        }
        throw new IllegalStateException("The window has no 8-bit sRGB swapchain format");
    }

    private static int presentMode(MemoryStack stack) {
        if (vsync) return KHRSurface.VK_PRESENT_MODE_FIFO_KHR;
        IntBuffer count = stack.mallocInt(1);
        Vk.check(KHRSurface.vkGetPhysicalDeviceSurfacePresentModesKHR(Vk.physicalDevice, Vk.surface, count, null), "list present modes");
        IntBuffer modes = stack.mallocInt(count.get(0));
        Vk.check(KHRSurface.vkGetPhysicalDeviceSurfacePresentModesKHR(Vk.physicalDevice, Vk.surface, count, modes), "list present modes");
        int best = KHRSurface.VK_PRESENT_MODE_FIFO_KHR;
        for (int i = 0; i < count.get(0); i++) {
            if (modes.get(i) == KHRSurface.VK_PRESENT_MODE_IMMEDIATE_KHR) return modes.get(i);
            if (modes.get(i) == KHRSurface.VK_PRESENT_MODE_MAILBOX_KHR) best = modes.get(i);
        }
        return best;
    }

    /** The window changed size, so the next present recreates the swapchain. */
    public static void resized() {
        stale = true;
    }

    private static void destroySwapchain() {
        if (swapchain == 0) return;
        VK12.vkQueueWaitIdle(Vk.queue);
        KHRSwapchain.vkDestroySwapchainKHR(Vk.device, swapchain, null);
        for (long semaphore : presentSemaphores) VK12.vkDestroySemaphore(Vk.device, semaphore, null);
        swapchain = 0;
        stale = true;
    }

    static void destroy() {
        MacPresenter.release();
        destroySwapchain();
        for (int i = 0; i < ACQUIRE_SEMAPHORES; i++) {
            if (acquireSemaphores[i] != 0) VK12.vkDestroySemaphore(Vk.device, acquireSemaphores[i], null);
            acquireSemaphores[i] = 0;
        }
        format = 0;
    }
}
