package org.polyfrost.polydium.vulkan.vk;

import java.nio.LongBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.KHRSynchronization2;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkCommandBufferAllocateInfo;
import org.lwjgl.vulkan.VkCommandBufferBeginInfo;
import org.lwjgl.vulkan.VkCommandBufferSubmitInfo;
import org.lwjgl.vulkan.VkCommandPoolCreateInfo;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.lwjgl.vulkan.VkMemoryBarrier2;
import org.lwjgl.vulkan.VkSemaphoreCreateInfo;
import org.lwjgl.vulkan.VkSemaphoreSubmitInfo;
import org.lwjgl.vulkan.VkSemaphoreTypeCreateInfo;
import org.lwjgl.vulkan.VkSemaphoreWaitInfo;
import org.lwjgl.vulkan.VkSubmitInfo2;
import org.polyfrost.polydium.vulkan.gl.GlQueries;
import org.polyfrost.polydium.vulkan.gl.GlState;
import org.polyfrost.polydium.vulkan.gl.Passes;

/**
 * Command recording and submission. One submission = the upload buffer followed by the main buffer. Submissions are
 * numbered by {@link #serial}, signalled on one timeline semaphore.
 */
public final class Frames {
    private static final int FRAMES_IN_FLIGHT = 2;
    private static final long HANG_NANOS = 6_000_000_000L;

    private static final class Slot {
        long pool;
        VkCommandBuffer main;
        VkCommandBuffer upload;
        VkCommandBuffer present;
        long serial;
        final ArrayList<Runnable> deferred = new ArrayList<>();
    }

    /** Serial of the submission being recorded. Starts at 1. */
    public static long serial = 1;
    /** Main command buffer being recorded; never null after Vk.init. */
    public static VkCommandBuffer cmd;

    /** Set once the GPU stopped answering. Vulkan calls that wait for it without a limit would block forever then. */
    public static boolean hung;

    private static final ArrayDeque<Slot> PENDING = new ArrayDeque<>();
    private static final ArrayDeque<Slot> FREE = new ArrayDeque<>();
    private static final long[] FRAME_SERIALS = new long[FRAMES_IN_FLIGHT];
    private static int frameIndex;
    private static Slot slot;
    private static boolean uploadOpen;
    private static long timeline;
    private static long completed;

    private Frames() {
    }

    static void init() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            LongBuffer out = stack.mallocLong(1);
            VkSemaphoreTypeCreateInfo type = VkSemaphoreTypeCreateInfo.calloc(stack).sType$Default().semaphoreType(VK12.VK_SEMAPHORE_TYPE_TIMELINE);
            Vk.check(VK12.vkCreateSemaphore(Vk.device, VkSemaphoreCreateInfo.calloc(stack).sType$Default().pNext(type.address()), null, out), "create the timeline");
            timeline = out.get(0);
        }
        begin();
    }

    private static Slot newSlot() {
        Slot created = new Slot();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            LongBuffer pool = stack.mallocLong(1);
            Vk.check(VK12.vkCreateCommandPool(Vk.device, VkCommandPoolCreateInfo.calloc(stack).sType$Default()
                .flags(VK12.VK_COMMAND_POOL_CREATE_TRANSIENT_BIT).queueFamilyIndex(Vk.queueFamily), null, pool), "create a command pool");
            created.pool = pool.get(0);
            PointerBuffer buffers = stack.mallocPointer(3);
            Vk.check(VK12.vkAllocateCommandBuffers(Vk.device, VkCommandBufferAllocateInfo.calloc(stack).sType$Default()
                .commandPool(created.pool).commandBufferCount(3), buffers), "allocate command buffers");
            created.main = new VkCommandBuffer(buffers.get(0), Vk.device);
            created.upload = new VkCommandBuffer(buffers.get(1), Vk.device);
            created.present = new VkCommandBuffer(buffers.get(2), Vk.device);
        }
        return created;
    }

    private static void begin() {
        slot = FREE.poll();
        if (slot == null) slot = newSlot();
        slot.serial = serial;
        cmd = slot.main;
        start(cmd);
        uploadOpen = false;
        GlState.invalidate();
    }

    private static void start(VkCommandBuffer buffer) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            Vk.check(VK12.vkBeginCommandBuffer(buffer, VkCommandBufferBeginInfo.calloc(stack).sType$Default()
                .flags(VK12.VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT)), "begin a command buffer");
        }
    }

    /** Command buffer that runs before {@link #cmd} in the same submission, for uploads and initial layout transitions. */
    public static VkCommandBuffer uploadCmd() {
        if (!uploadOpen) {
            start(slot.upload);
            uploadOpen = true;
            // Earlier submissions may still read what gets overwritten here.
            fullBarrier(slot.upload);
        }
        return slot.upload;
    }

    /** Command buffer that runs after {@link #cmd} once the swapchain image is free. Needs {@link #submit(long, long)} next. */
    static VkCommandBuffer presentCmd() {
        start(slot.present);
        return slot.present;
    }

    /** Makes every earlier write visible to every later command. Must be outside a render pass. */
    public static void fullBarrier(VkCommandBuffer buffer) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkMemoryBarrier2.Buffer barrier = VkMemoryBarrier2.calloc(1, stack).sType$Default()
                .srcStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR)
                .srcAccessMask(KHRSynchronization2.VK_ACCESS_2_MEMORY_WRITE_BIT_KHR)
                .dstStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR)
                .dstAccessMask(KHRSynchronization2.VK_ACCESS_2_MEMORY_READ_BIT_KHR | KHRSynchronization2.VK_ACCESS_2_MEMORY_WRITE_BIT_KHR);
            KHRSynchronization2.vkCmdPipelineBarrier2KHR(buffer, VkDependencyInfo.calloc(stack).sType$Default().pMemoryBarriers(barrier));
        }
    }

    /** Ends the render pass, submits everything recorded so far and starts a new submission. Does not wait. */
    public static void submit() {
        submit(0, 0);
    }

    /**
     * As {@link #submit()}. With semaphores (0 = none) {@link #presentCmd} goes along, and only that one waits, so the GPU
     * starts on the frame while the screen still shows the image.
     */
    static void submit(long wait, long signal) {
        Passes.end();
        GlQueries.suspend();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkCommandBufferSubmitInfo.Buffer buffers = VkCommandBufferSubmitInfo.calloc(uploadOpen ? 2 : 1, stack);
            if (uploadOpen) {
                fullBarrier(slot.upload);
                Vk.check(VK12.vkEndCommandBuffer(slot.upload), "end the upload commands");
                buffers.get(0).sType$Default().commandBuffer(slot.upload);
            }
            Vk.check(VK12.vkEndCommandBuffer(cmd), "end the commands");
            buffers.get(uploadOpen ? 1 : 0).sType$Default().commandBuffer(cmd);
            VkSemaphoreSubmitInfo.Buffer signals = VkSemaphoreSubmitInfo.calloc(signal == 0 ? 1 : 2, stack);
            signals.get(0).sType$Default().semaphore(timeline).value(serial).stageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR);
            if (signal != 0) signals.get(1).sType$Default().semaphore(signal).stageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR);
            VkSubmitInfo2.Buffer info = VkSubmitInfo2.calloc(wait == 0 ? 1 : 2, stack);
            info.get(0).sType$Default().pCommandBufferInfos(buffers);
            VkSubmitInfo2 last = info.get(info.capacity() - 1).sType$Default().pSignalSemaphoreInfos(signals);
            if (wait != 0) {
                Vk.check(VK12.vkEndCommandBuffer(slot.present), "end the present commands");
                last.pCommandBufferInfos(VkCommandBufferSubmitInfo.calloc(1, stack).sType$Default().commandBuffer(slot.present));
                last.pWaitSemaphoreInfos(VkSemaphoreSubmitInfo.calloc(1, stack).sType$Default().semaphore(wait)
                    .stageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_TRANSFER_BIT_KHR));
            }
            Vk.check(KHRSynchronization2.vkQueueSubmit2KHR(Vk.queue, info, 0), "submit");
        }
        PENDING.add(slot);
        serial++;
        reclaim();
        begin();
        GlQueries.resume();
    }

    private static void reclaim() {
        long done = completed();
        while (!PENDING.isEmpty() && PENDING.peek().serial <= done) {
            Slot finished = PENDING.poll();
            // Index loop: an action may defer more work, but that lands in the slot being recorded.
            for (int i = 0; i < finished.deferred.size(); i++) finished.deferred.get(i).run();
            finished.deferred.clear();
            Vk.check(VK12.vkResetCommandPool(Vk.device, finished.pool, 0), "reset a command pool");
            FREE.add(finished);
        }
    }

    /** Highest serial the GPU has finished. Cheap; caches and polls the timeline semaphore. */
    public static long completed() {
        if (completed < serial - 1) completed = finished();
        return completed;
    }

    /** As {@link #completed()} without the cache, for any thread. */
    static long finished() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            LongBuffer value = stack.mallocLong(1);
            Vk.check(VK12.vkGetSemaphoreCounterValue(Vk.device, timeline, value), "read the timeline");
            return value.get(0);
        }
    }

    /** Waits until {@code target} finished, submitting first if it is still being recorded. False on timeout. */
    public static boolean waitFor(long target, long timeoutNanos) {
        if (target >= serial) submit();
        if (completed >= target) return true;
        if (!await(target, timeoutNanos)) return false;
        completed = Math.max(completed, target);
        return true;
    }

    /** Waits until {@code target} finished, submitting first if it is still being recorded. Throws when the GPU hangs. */
    public static void finish(long target) {
        if (waitFor(target, HANG_NANOS)) return;
        hung = true;
        throw new IllegalStateException("The GPU did not finish its work within " + HANG_NANOS / 1_000_000_000 + " seconds");
    }

    /** Waits for a submission from any thread. False on timeout. */
    static boolean await(long target, long timeoutNanos) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            int result = VK12.vkWaitSemaphores(Vk.device, VkSemaphoreWaitInfo.calloc(stack).sType$Default().semaphoreCount(1)
                .pSemaphores(stack.longs(timeline)).pValues(stack.longs(target)), timeoutNanos);
            Vk.check(result, "wait for the GPU");
            return result != VK12.VK_TIMEOUT;
        }
    }

    /** Runs {@code action} on the render thread once the submission being recorded has finished on the GPU. */
    public static void defer(Runnable action) {
        slot.deferred.add(action);
    }

    /** End of frame: blits the default framebuffer to the swapchain, submits, presents, paces frames in flight. */
    public static void present() {
        if (Vk.surface == 0) submit();
        else Swapchain.present();
        FRAME_SERIALS[frameIndex] = serial - 1;
        frameIndex = (frameIndex + 1) % FRAMES_IN_FLIGHT;
        finish(FRAME_SERIALS[frameIndex]);
        reclaim();
    }

    static void destroy() {
        completed = serial;
        PENDING.add(slot);
        for (Slot pending : PENDING) for (Runnable action : new ArrayList<>(pending.deferred)) action.run();
        FREE.addAll(PENDING);
        for (Slot free : FREE) VK12.vkDestroyCommandPool(Vk.device, free.pool, null);
        VK12.vkDestroySemaphore(Vk.device, timeline, null);
        PENDING.clear();
        FREE.clear();
        slot = null;
        cmd = null;
        serial = 1;
        completed = 0;
    }
}
