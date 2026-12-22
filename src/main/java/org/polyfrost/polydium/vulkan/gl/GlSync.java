package org.polyfrost.polydium.vulkan.gl;

import static org.lwjgl.system.MemoryUtil.memPutInt;

import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL32C;
import org.polyfrost.polydium.vulkan.vk.Frames;

/** Fences, flushes and debug entry points. A fence handle is the serial of the submission it was created in. */
public final class GlSync {
    private GlSync() {
    }

    /** Commands go out at the end of the frame; submitting earlier would only split the render pass. */
    public static void glFlush() {
    }

    public static void glFinish() {
        Frames.waitFor(Frames.serial, Long.MAX_VALUE);
    }

    private static int polls;

    public static long glFenceSync(int condition, int flags) {
        return Frames.serial;
    }

    public static boolean nglIsSync(long sync) {
        return sync > 0 && sync <= Frames.serial;
    }

    public static void glDeleteSync(long sync) {
    }

    /** Polling must not cost a submission, as the fence goes out with the frame. A loop that spins on it still has to end. */
    private static void polled(long sync) {
        if (sync != Frames.serial) {
            polls = 0;
        } else if (++polls > 256) {
            polls = 0;
            Frames.submit();
        }
    }

    public static int nglClientWaitSync(long sync, int flags, long timeout) {
        if (sync < Frames.serial && Frames.completed() >= sync) return GL32C.GL_ALREADY_SIGNALED;
        if (timeout == 0) {
            polled(sync);
            return GL32C.GL_TIMEOUT_EXPIRED;
        }
        return Frames.waitFor(sync, timeout) ? GL32C.GL_CONDITION_SATISFIED : GL32C.GL_TIMEOUT_EXPIRED;
    }

    public static void nglWaitSync(long sync, int flags, long timeout) {
    }

    public static void nglGetSynciv(long sync, int name, int size, long length, long values) {
        if (name == GL32C.GL_SYNC_STATUS) polled(sync);
        int value = switch (name) {
            case GL32C.GL_OBJECT_TYPE -> GL32C.GL_SYNC_FENCE;
            case GL32C.GL_SYNC_STATUS -> sync < Frames.serial && Frames.completed() >= sync ? GL32C.GL_SIGNALED : GL32C.GL_UNSIGNALED;
            case GL32C.GL_SYNC_CONDITION -> GL32C.GL_SYNC_GPU_COMMANDS_COMPLETE;
            default -> 0;
        };
        if (size > 0) memPutInt(values, value);
        if (length != 0) memPutInt(length, 1);
    }

    /** Coherence between passes is handled by the pass barriers. */
    public static void glMemoryBarrier(int barriers) {
    }

    public static void nglDebugMessageControl(int source, int type, int severity, int count, long ids, boolean enabled) {
    }

    public static void nglDebugMessageControlARB(int source, int type, int severity, int count, long ids, boolean enabled) {
    }

    public static void nglDebugMessageCallback(long callback, long user) {
    }

    public static void nglDebugMessageInsert(int source, int type, int id, int severity, int length, long message) {
    }

    public static int nglGetDebugMessageLog(int count, int size, long sources, long types, long ids, long severities, long lengths, long messages) {
        return 0;
    }

    public static void nglPushDebugGroup(int source, int id, int length, long message) {
    }

    public static void glPopDebugGroup() {
    }

    public static void nglObjectLabel(int identifier, int name, int length, long label) {
    }

    public static void nglGetObjectLabel(int identifier, int name, int size, long length, long label) {
        if (length != 0) memPutInt(length, 0);
    }

    public static void nglObjectPtrLabel(long pointer, int length, long label) {
    }

    public static int glGetGraphicsResetStatus() {
        return GL11C.GL_NO_ERROR;
    }
}
