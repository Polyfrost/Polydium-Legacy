package org.polyfrost.polydium.vulkan.test.textures;

import static org.lwjgl.system.MemoryUtil.memAddress;
import static org.lwjgl.system.MemoryUtil.memAlloc;
import static org.lwjgl.system.MemoryUtil.memGetInt;
import static org.lwjgl.system.MemoryUtil.memPutAddress;
import static org.lwjgl.system.MemoryUtil.memPutInt;

import java.nio.ByteBuffer;
import java.util.Arrays;
import org.lwjgl.system.MemoryStack;
import org.polyfrost.polydium.vulkan.gl.GlArrays;
import org.polyfrost.polydium.vulkan.gl.GlBuffers;
import org.polyfrost.polydium.vulkan.gl.GlDraw;
import org.polyfrost.polydium.vulkan.gl.GlFixed;
import org.polyfrost.polydium.vulkan.gl.GlFramebuffers;
import org.polyfrost.polydium.vulkan.gl.GlPrograms;
import org.polyfrost.polydium.vulkan.gl.GlState;
import org.polyfrost.polydium.vulkan.gl.GlTextures;
import org.polyfrost.polydium.vulkan.gl.Passes;
import org.polyfrost.polydium.vulkan.vk.Frames;

/** Draws through real programs, so views, samplers, pending clears and pass handling are seen as a mod sees them. */
final class Sampling {
    private static final int SIZE = 8;
    private static final String VERTEX = "#version 120\nattribute vec2 pos;\nvarying vec2 uv;\nvoid main() { gl_Position = vec4(pos, 0.0, 1.0); uv = pos * 0.5 + 0.5; }\n";

    private Sampling() {
    }

    private static int shader(int type, String text) {
        int shader = GlPrograms.glCreateShader(type);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long pointer = stack.nmalloc(8, 8);
            memPutAddress(pointer, memAddress(stack.UTF8(text)));
            GlPrograms.nglShaderSource(shader, 1, pointer, 0);
        }
        GlPrograms.glCompileShader(shader);
        return shader;
    }

    private static int program(String fragment) {
        int program = GlPrograms.glCreateProgram();
        GlPrograms.glAttachShader(program, shader(0x8B31, VERTEX));
        GlPrograms.glAttachShader(program, shader(0x8B30, fragment));
        GlPrograms.glLinkProgram(program);
        GlPrograms.nglGetProgramiv(program, 0x8B82, Main.OUT);
        Main.equal(1, memGetInt(Main.OUT), "link");
        GlPrograms.glUseProgram(program);
        return program;
    }

    private static void draw() {
        GlDraw.glDrawArrays(4, 0, 3);
    }

    private static void all(int expected, String what) {
        int[] model = new int[SIZE * SIZE];
        Arrays.fill(model, expected);
        Main.same(model, Main.read(SIZE, SIZE), 1, what);
    }

    static void run() {
        int target = Main.texture(Main.T2D);
        Main.image(0x8058, SIZE, SIZE, Main.RGBA, Main.UB, null);
        int fbo = Main.framebuffer();
        GlFramebuffers.glFramebufferTexture2D(Main.FBO, Main.COLOR0, Main.T2D, target, 0);
        GlFixed.glViewport(0, 0, SIZE, SIZE);
        int copy = program("#version 120\nuniform sampler2D s;\nvarying vec2 uv;\nvoid main() { gl_FragColor = texture2D(s, uv); }\n");
        ByteBuffer triangle = memAlloc(24);
        float[] corners = {-1, -1, 3, -1, -1, 3};
        for (int i = 0; i < 6; i++) triangle.putFloat(i * 4, corners[i]);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            int location = GlPrograms.nglGetAttribLocation(copy, memAddress(stack.UTF8("pos")));
            Main.equal(0, location, "location of pos");
            GlArrays.nglVertexAttribPointer(location, 2, 0x1406, false, 0, memAddress(triangle));
            GlArrays.glEnableVertexAttribArray(location);
        }

        int[][] bases = {{0x1908, 0x80604020}, {0x1907, 0xFF604020}, {0x1906, 0x80000000}, {0x1903, 0xFF000020}};
        ByteBuffer one = memAlloc(4);
        one.putInt(0, 0x80604020);
        for (int[] base : bases) {
            int texture = Main.texture(Main.T2D);
            Main.image(base[0], 1, 1, Main.RGBA, Main.UB, one);
            draw();
            all(base[1], "sample base " + Integer.toHexString(base[0]));
            Main.delete(texture);
        }
        int[][] luminance = {{0x1909, 0xFF202020}, {0x190A, 0x80202020}, {0x8049, 0x20202020}};
        for (int[] base : luminance) {
            int texture = Main.texture(Main.T2D);
            Main.image(base[0], 1, 1, Main.RGBA, Main.UB, one);
            draw();
            all(base[1], "sample base " + Integer.toHexString(base[0]));
            Main.delete(texture);
        }
        draw();
        all(0xFF000000, "no texture reads as opaque black");

        int texture = Main.texture(Main.T2D);
        Main.image(0x8058, SIZE, SIZE, Main.BGRA, Main.REV, null);
        ByteBuffer data = Main.random(SIZE * SIZE * 4);
        GlTextures.nglTexSubImage2D(Main.T2D, 0, 0, 0, SIZE, SIZE, Main.BGRA, Main.REV, memAddress(data));
        GlTextures.glTexParameteri(Main.T2D, 0x2801, 0x2600);
        GlTextures.glTexParameteri(Main.T2D, 0x2800, 0x2600);
        int[] expected = Main.ints(data, SIZE * SIZE);
        for (int i = 0; i < expected.length; i++) expected[i] = Main.swapRedBlue(expected[i]);
        draw();
        Main.same(expected, Main.read(SIZE, SIZE), 0, "nearest copy draw");
        GlTextures.glTexParameteri(Main.T2D, 0x8E42, 0x1905);
        GlTextures.glTexParameteri(Main.T2D, 0x8E44, 0x1903);
        draw();
        int[] swizzled = expected.clone();
        for (int i = 0; i < swizzled.length; i++) swizzled[i] = Main.swapRedBlue(swizzled[i]);
        Main.same(swizzled, Main.read(SIZE, SIZE), 0, "swizzled draw");
        GlTextures.glTexParameteri(Main.T2D, 0x8E42, 0x1903);
        GlTextures.glTexParameteri(Main.T2D, 0x8E44, 0x1905);

        // Draw, overwrite the texture, draw again: both in one submission, each must see its own contents.
        GlFixed.glEnable(0x0C11);
        GlFixed.glScissor(0, 0, SIZE, SIZE / 2);
        draw();
        ByteBuffer newer = Main.random(SIZE * SIZE * 4);
        GlTextures.nglTexSubImage2D(Main.T2D, 0, 0, 0, SIZE, SIZE, Main.BGRA, Main.REV, memAddress(newer));
        GlFixed.glScissor(0, SIZE / 2, SIZE, SIZE / 2);
        draw();
        GlFixed.glDisable(0x0C11);
        int[] mixed = expected.clone();
        for (int i = SIZE * SIZE / 2; i < mixed.length; i++) mixed[i] = Main.swapRedBlue(newer.getInt(i * 4));
        Main.same(mixed, Main.read(SIZE, SIZE), 0, "texture replaced between draws");

        // Mip levels picked by GL_TEXTURE_BASE_LEVEL and by a sampler object.
        int mips = Main.texture(Main.T2D);
        for (int l = 0; l < 4; l++) {
            int[] value = new int[(SIZE >> l) * (SIZE >> l)];
            Arrays.fill(value, 0xFF000000 | 0x40 * (l + 1) - 1);
            ByteBuffer level = memAlloc(value.length * 4);
            for (int i = 0; i < value.length; i++) level.putInt(i * 4, value[i]);
            GlTextures.nglTexImage2D(Main.T2D, l, 0x8058, SIZE >> l, SIZE >> l, 0, Main.RGBA, Main.UB, memAddress(level));
        }
        draw();
        all(0xFF00003F, "level 0");
        GlTextures.glTexParameteri(Main.T2D, 0x813C, 2);
        draw();
        all(0xFF0000BF, "base level 2");
        GlTextures.glTexParameteri(Main.T2D, 0x813C, 0);
        GlTextures.nglGenSamplers(1, Main.OUT);
        int sampler = memGetInt(Main.OUT);
        GlTextures.glSamplerParameterf(sampler, 0x813A, 1f);
        GlTextures.glSamplerParameteri(sampler, 0x2801, 0x2700);
        GlTextures.glBindSampler(0, sampler);
        draw();
        all(0xFF00007F, "sampler object with a minimum LOD");
        GlTextures.glBindSampler(0, 0);
        draw();
        all(0xFF00003F, "sampler object removed");

        // Clear without a draw, then sample; then sample a texture this pass rendered to.
        int cleared = Main.texture(Main.T2D);
        Main.image(0x8058, SIZE, SIZE, Main.RGBA, Main.UB, null);
        int other = Main.framebuffer();
        GlFramebuffers.glFramebufferTexture2D(Main.FBO, Main.COLOR0, Main.T2D, cleared, 0);
        GlFixed.glClearColor(0, 1, 0, 1);
        GlFramebuffers.glClear(0x4000);
        GlFramebuffers.glBindFramebuffer(Main.FBO, fbo);
        draw();
        all(0xFF00FF00, "sample a texture that was only cleared");
        GlFramebuffers.glBindFramebuffer(Main.FBO, other);
        GlTextures.glBindTexture(Main.T2D, mips);
        draw();
        GlFramebuffers.glBindFramebuffer(Main.FBO, fbo);
        GlTextures.glBindTexture(Main.T2D, cleared);
        draw();
        GlFramebuffers.glBindFramebuffer(Main.FBO, other);
        GlFixed.glClearColor(1, 0, 0, 1);
        GlFramebuffers.glClear(0x4000);
        GlFramebuffers.glBindFramebuffer(Main.FBO, fbo);
        GlFixed.glEnable(0x0C11);
        GlFixed.glScissor(0, 0, SIZE, SIZE / 2);
        draw();
        GlFixed.glDisable(0x0C11);
        int[] halves = new int[SIZE * SIZE];
        for (int i = 0; i < halves.length; i++) halves[i] = i < SIZE * SIZE / 2 ? 0xFF0000FF : 0xFF00003F;
        Main.same(halves, Main.read(SIZE, SIZE), 0, "render, sample, clear, sample");

        // Feedback loop: must not crash and must keep the pass count bounded.
        GlTextures.glBindTexture(Main.T2D, target);
        for (int i = 0; i < 10; i++) draw();
        Frames.present();

        // Rebinding the same framebuffer and uploading to unrelated textures must not end the pass.
        GlTextures.glBindTexture(Main.T2D, texture);
        draw();
        boolean kept = Passes.active;
        GlFramebuffers.glBindFramebuffer(Main.FBO, fbo);
        int fresh = Main.texture(Main.T2D);
        Main.image(0x8058, SIZE, SIZE, Main.BGRA, Main.REV, data);
        draw();
        Main.check(kept && Passes.active, "pass survives uploads and rebinding");
        Main.same(expected, Main.read(SIZE, SIZE), 0, "texture created inside a pass");

        depthCompare(fbo);
        texelBuffer();
        volumesAndCubes();
        GlPrograms.glUseProgram(0);
        for (int name : new int[]{target, texture, mips, cleared, fresh}) Main.delete(name);
        GlArrays.glDisableVertexAttribArray(0);
        GlFramebuffers.glBindFramebuffer(Main.FBO, 0);
        Main.noError("sampling");
    }

    private static void depthCompare(int fbo) {
        int depth = Main.texture(Main.T2D);
        ByteBuffer half = memAlloc(4);
        half.putFloat(0, 0.5f);
        Main.image(0x81A6, 1, 1, 0x1902, 0x1406, half);
        program("#version 120\nuniform sampler2D s;\nvarying vec2 uv;\nvoid main() { gl_FragColor = texture2D(s, uv); }\n");
        draw();
        all(0xFF808080, "depth as luminance");
        GlTextures.glTexParameteri(Main.T2D, 0x884C, 0x884E);
        program("#version 120\nuniform sampler2DShadow s;\nvarying vec2 uv;\nvoid main() { gl_FragColor = vec4(shadow2D(s, vec3(uv, 0.25)).r, shadow2D(s, vec3(uv, 0.75)).r, 0.0, 1.0); }\n");
        draw();
        all(0xFF0000FF, "shadow comparison");
        Main.delete(depth);
    }

    private static void texelBuffer() {
        ByteBuffer data = memAlloc(16);
        for (int i = 0; i < 4; i++) data.putInt(i * 4, 0xFF000000 | i * 0x111111);
        int buffer = Main.buffer(0x8C2A, 16, memAddress(data), 0x88E4);
        int texture = Main.texture(0x8C2A);
        GlTextures.glTexBuffer(0x8C2A, 0x8058, buffer);
        program("#version 140\nuniform samplerBuffer s;\nout vec4 color;\nvoid main() { color = texelFetch(s, 3); }\n".replace("#version 140", "#version 140\nin vec2 uv;"));
        draw();
        all(0xFF333333, "texel buffer");
        data.putInt(12, 0xFFABCDEF);
        GlBuffers.nglBufferData(0x8C2A, 16, memAddress(data), 0x88E4);
        draw();
        all(0xFFABCDEF, "texel buffer after glBufferData");
        Main.delete(texture);
        memPutInt(Main.OUT, buffer);
        GlBuffers.nglDeleteBuffers(1, Main.OUT);
    }

    private static void volumesAndCubes() {
        ByteBuffer data = memAlloc(6 * 4);
        for (int i = 0; i < 6; i++) data.putInt(i * 4, 0xFF000000 | (i + 1) * 0x20);
        int volume = Main.texture(0x806F);
        GlTextures.nglTexImage3D(0x806F, 0, 0x8058, 1, 1, 2, 0, Main.RGBA, Main.UB, memAddress(data));
        GlTextures.glTexParameteri(0x806F, 0x2800, 0x2600);
        GlTextures.glTexParameteri(0x806F, 0x2801, 0x2600);
        program("#version 120\nuniform sampler3D s;\nvarying vec2 uv;\nvoid main() { gl_FragColor = texture3D(s, vec3(uv, 0.75)); }\n");
        draw();
        all(0xFF000040, "3D texture");
        int cube = Main.texture(0x8513);
        for (int face = 0; face < 6; face++) GlTextures.nglTexImage2D(0x8515 + face, 0, 0x8058, 1, 1, 0, Main.RGBA, Main.UB, memAddress(data) + face * 4L);
        program("#version 120\nuniform samplerCube s;\nvarying vec2 uv;\nvoid main() { gl_FragColor = textureCube(s, vec3(0.0, 0.0, -1.0)); }\n");
        draw();
        all(0xFF0000C0, "cube map face");
        int line = Main.texture(0x0DE0);
        GlTextures.nglTexImage1D(0x0DE0, 0, 0x8058, 2, 0, Main.RGBA, Main.UB, memAddress(data));
        GlTextures.glTexParameteri(0x0DE0, 0x2800, 0x2600);
        GlTextures.glTexParameteri(0x0DE0, 0x2801, 0x2600);
        program("#version 120\nuniform sampler1D s;\nvarying vec2 uv;\nvoid main() { gl_FragColor = texture1D(s, 0.75); }\n");
        draw();
        all(0xFF000040, "1D texture");
        for (int name : new int[]{volume, cube, line}) Main.delete(name);
        Main.equal(0, GlState.error, "volumes and cubes");
    }
}
