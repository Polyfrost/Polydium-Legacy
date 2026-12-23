package org.polyfrost.polydium.vulkan.test.textures;

import static org.lwjgl.system.MemoryUtil.memAddress;
import static org.lwjgl.system.MemoryUtil.memAlloc;
import static org.lwjgl.system.MemoryUtil.memFree;

import java.nio.ByteBuffer;
import java.util.Arrays;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkImageCopy;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkViewport;
import org.polyfrost.polydium.api.PolydiumVulkan;
import org.polyfrost.polydium.vulkan.gl.GlArrays;
import org.polyfrost.polydium.vulkan.gl.GlDraw;
import org.polyfrost.polydium.vulkan.gl.GlFixed;
import org.polyfrost.polydium.vulkan.gl.GlFramebuffers;
import org.polyfrost.polydium.vulkan.gl.GlPrograms;
import org.polyfrost.polydium.vulkan.gl.GlTextures;

/** Records commands between OpenGL calls through {@link PolydiumVulkan}, the way another mod does. */
final class Interop {
    private static final int SIZE = 16, DEPTH = 0x1902, DEPTH_ATTACHMENT = 0x8D00;

    private Interop() {
    }

    private static int color(ByteBuffer data) {
        int texture = Main.texture(Main.T2D);
        Main.image(0x8058, SIZE, SIZE, Main.RGBA, Main.UB, data);
        return texture;
    }

    private static int target(int texture) {
        int fbo = Main.framebuffer();
        GlFramebuffers.glFramebufferTexture2D(Main.FBO, Main.COLOR0, Main.T2D, texture, 0);
        return fbo;
    }

    private static PolydiumVulkan.Image image(int texture) {
        PolydiumVulkan.Image image = new PolydiumVulkan.Image();
        Main.check(PolydiumVulkan.image(texture, image) && image.image != 0 && image.view != 0, "image of " + texture);
        Main.equal(SIZE, image.width, "width");
        Main.equal(SIZE, image.height, "height");
        return image;
    }

    private static void copy(int from, int to, int aspect) {
        PolydiumVulkan.Image source = image(from), destination = image(to);
        Main.equal(source.format, destination.format, "format");
        PolydiumVulkan.record(new int[]{from, 0, to}, cmd -> {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                VkImageCopy.Buffer region = VkImageCopy.calloc(1, stack);
                region.srcSubresource().aspectMask(aspect).layerCount(1);
                region.dstSubresource().aspectMask(aspect).layerCount(1);
                region.extent().set(SIZE, SIZE, 1);
                VK12.vkCmdCopyImage(cmd, source.image, VK12.VK_IMAGE_LAYOUT_GENERAL, destination.image, VK12.VK_IMAGE_LAYOUT_GENERAL, region);
            }
        });
    }

    private static void clear(float red) {
        GlFixed.glClearColor(red, 0f, 0f, 1f);
        GlFramebuffers.glClear(0x4000);
    }

    private static void all(int expected, String what) {
        int[] model = new int[SIZE * SIZE];
        Arrays.fill(model, expected);
        Main.same(model, Main.read(SIZE, SIZE), 1, what);
    }

    static void run() {
        GlFixed.glDisable(0x0C11);
        GlFixed.glColorMask(true, true, true, true);
        missing();
        order();
        depth(0x81A6, VK12.VK_IMAGE_ASPECT_DEPTH_BIT);
        depth(0x88F0, VK12.VK_IMAGE_ASPECT_DEPTH_BIT | VK12.VK_IMAGE_ASPECT_STENCIL_BIT);
        state();
        Main.noError("interop");
        GlFramebuffers.glBindFramebuffer(Main.FBO, 0);
    }

    private static void missing() {
        PolydiumVulkan.Image image = new PolydiumVulkan.Image();
        int empty = Main.texture(Main.T2D);
        Main.check(!PolydiumVulkan.image(0, image), "no image for 0");
        for (int name : new int[]{empty, 1 << 20}) {
            Main.check(!PolydiumVulkan.image(name, image), "no image for " + name);
            boolean thrown = false;
            try {
                PolydiumVulkan.record(new int[]{name}, cmd -> Main.check(false, "recorded without storage"));
            } catch (IllegalArgumentException e) {
                thrown = true;
            }
            Main.check(thrown, "record throws for " + name);
        }
        Main.delete(empty);
    }

    /** Uploads, clears that are still pending and later writes all have to land on the right side of the commands. */
    private static void order() {
        ByteBuffer data = Main.random(SIZE * SIZE * 4), later = Main.random(SIZE * SIZE * 4);
        int source = color(data), copy = color(null);
        int copied = target(copy);
        copy(source, copy, VK12.VK_IMAGE_ASPECT_COLOR_BIT);
        GlTextures.glBindTexture(Main.T2D, source);
        GlTextures.nglTexSubImage2D(Main.T2D, 0, 0, 0, SIZE, SIZE, Main.RGBA, Main.UB, memAddress(later));
        Main.same(Main.ints(data, SIZE * SIZE), Main.read(SIZE, SIZE), 0, "upload before the commands, not the one after");

        int drawn = target(source);
        clear(1f);
        copy(source, copy, VK12.VK_IMAGE_ASPECT_COLOR_BIT);
        clear(0f);
        all(0xFF000000, "clear after the commands");
        GlFramebuffers.glBindFramebuffer(Main.FBO, copied);
        all(0xFF0000FF, "clear before the commands");

        Main.check(drawn != copied, "framebuffers");
        Main.delete(source);
        Main.delete(copy);
        memFree(data);
        memFree(later);
    }

    /** Depth attachments sit in another layout until the commands need them, and go back to it for the next draw. */
    private static void depth(int internal, int aspect) {
        String what = "depth " + Integer.toHexString(internal);
        int color = color(null), source = Main.texture(Main.T2D);
        Main.image(internal, SIZE, SIZE, DEPTH, Main.FLOAT, null);
        int copy = Main.texture(Main.T2D);
        Main.image(internal, SIZE, SIZE, DEPTH, Main.FLOAT, null);
        target(color);
        GlFramebuffers.glFramebufferTexture2D(Main.FBO, DEPTH_ATTACHMENT, Main.T2D, source, 0);
        ByteBuffer triangle = triangle();
        GlFixed.glViewport(0, 0, SIZE, SIZE);
        GlFixed.glDepthMask(true);
        GlFixed.glClearDepth(1);
        GlFramebuffers.glClear(0x100);
        GlFixed.glEnable(0x0B71);
        int program = Sampling.program("#version 120\nvoid main() { gl_FragColor = vec4(0.0, 1.0, 0.0, 1.0); }\n");
        GlDraw.glDrawArrays(4, 0, 3);
        copy(source, copy, aspect);
        GlFixed.glDepthFunc(0x0202);
        GlDraw.glDrawArrays(4, 0, 3);
        all(0xFF00FF00, what + " still tested after the commands");
        GlFixed.glDepthFunc(0x0201);
        GlFixed.glDisable(0x0B71);

        GlFramebuffers.glFramebufferTexture2D(Main.FBO, DEPTH_ATTACHMENT, Main.T2D, copy, 0);
        ByteBuffer back = memAlloc(SIZE * SIZE * 4);
        GlFramebuffers.nglReadPixels(0, 0, SIZE, SIZE, DEPTH, Main.FLOAT, memAddress(back));
        boolean good = true;
        for (int i = 0; i < SIZE * SIZE; i++) good &= Math.abs(back.getFloat(i * 4) - 0.5f) < 1e-4f;
        Main.check(good, what + " copied");
        memFree(back);
        finish(program, triangle);
        for (int texture : new int[]{color, source, copy}) Main.delete(texture);
    }

    /** What the commands set on the command buffer must not leak into the next draw. */
    private static void state() {
        int texture = color(null);
        target(texture);
        GlFixed.glViewport(0, 0, SIZE, SIZE);
        clear(1f);
        ByteBuffer triangle = triangle();
        int program = Sampling.program("#version 120\nvoid main() { gl_FragColor = vec4(0.0, 0.0, 1.0, 1.0); }\n");
        GlDraw.glDrawArrays(4, 0, 3);
        clear(1f);
        PolydiumVulkan.record(new int[]{texture}, cmd -> {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                VK12.vkCmdSetViewport(cmd, 0, VkViewport.calloc(1, stack).width(1).height(1).maxDepth(1));
                VkRect2D.Buffer scissor = VkRect2D.calloc(1, stack);
                scissor.extent().set(1, 1);
                VK12.vkCmdSetScissor(cmd, 0, scissor);
            }
        });
        GlDraw.glDrawArrays(4, 0, 3);
        all(0xFFFF0000, "draw after the commands changed the viewport");
        finish(program, triangle);
        Main.delete(texture);
    }

    private static ByteBuffer triangle() {
        ByteBuffer triangle = memAlloc(24);
        float[] corners = {-1, -1, 3, -1, -1, 3};
        for (int i = 0; i < 6; i++) triangle.putFloat(i * 4, corners[i]);
        GlArrays.nglVertexAttribPointer(0, 2, 0x1406, false, 0, memAddress(triangle));
        GlArrays.glEnableVertexAttribArray(0);
        return triangle;
    }

    private static void finish(int program, ByteBuffer triangle) {
        GlArrays.glDisableVertexAttribArray(0);
        GlPrograms.glUseProgram(0);
        GlPrograms.glDeleteProgram(program);
        memFree(triangle);
    }
}
