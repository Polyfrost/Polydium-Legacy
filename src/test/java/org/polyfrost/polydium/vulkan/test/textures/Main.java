package org.polyfrost.polydium.vulkan.test.textures;

import static org.lwjgl.system.MemoryUtil.memAddress;
import static org.lwjgl.system.MemoryUtil.memAlloc;
import static org.lwjgl.system.MemoryUtil.memFree;
import static org.lwjgl.system.MemoryUtil.memGetFloat;
import static org.lwjgl.system.MemoryUtil.memGetInt;
import static org.lwjgl.system.MemoryUtil.memPutFloat;
import static org.lwjgl.system.MemoryUtil.memPutInt;
import static org.lwjgl.system.MemoryUtil.nmemCallocChecked;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Random;
import org.lwjgl.util.vma.Vma;
import org.lwjgl.util.vma.VmaAllocationInfo2;
import org.lwjgl.util.vma.VmaTotalStatistics;
import org.polyfrost.polydium.vulkan.gl.GlBuffers;
import org.polyfrost.polydium.vulkan.gl.GlFixed;
import org.polyfrost.polydium.vulkan.gl.GlFramebuffers;
import org.polyfrost.polydium.vulkan.gl.GlLists;
import org.polyfrost.polydium.vulkan.gl.GlState;
import org.polyfrost.polydium.vulkan.gl.GlTextures;
import org.polyfrost.polydium.vulkan.gl.PixelTransfer;
import org.polyfrost.polydium.vulkan.vk.Frames;
import org.polyfrost.polydium.vulkan.vk.Vk;

public final class Main {
    static final int T2D = 0x0DE1, RGBA = 0x1908, BGRA = 0x80E1, UB = 0x1401, REV = 0x8367, FLOAT = 0x1406, FBO = 0x8D40, READ = 0x8CA8, DRAW = 0x8CA9, COLOR0 = 0x8CE0;
    static final long OUT = nmemCallocChecked(1, 4096);
    static final Random RANDOM = new Random(42);
    static int checks, failed;

    static void check(boolean ok, String what) {
        checks++;
        if (ok) return;
        if (failed++ < 60) System.out.println("FAIL " + what);
    }

    static void equal(Object expected, Object actual, String what) {
        check(expected.equals(actual), what + ": expected " + expected + ", got " + actual);
    }

    static void noError(String what) {
        int error = GlState.error;
        GlState.error = 0;
        check(error == 0, what + ": GL error " + Integer.toHexString(error));
    }

    static ByteBuffer random(int size) {
        ByteBuffer data = memAlloc(size);
        for (int i = 0; i < size; i++) data.put(i, (byte) RANDOM.nextInt());
        return data;
    }

    static int texture(int target) {
        GlTextures.nglGenTextures(1, OUT);
        int name = memGetInt(OUT);
        GlTextures.glBindTexture(target, name);
        return name;
    }

    static void delete(int name) {
        memPutInt(OUT, name);
        GlTextures.nglDeleteTextures(1, OUT);
    }

    static int framebuffer() {
        GlFramebuffers.nglGenFramebuffers(1, OUT);
        int name = memGetInt(OUT);
        GlFramebuffers.glBindFramebuffer(FBO, name);
        return name;
    }

    static int buffer(int target, long size, long data, int usage) {
        GlBuffers.nglGenBuffers(1, OUT);
        int name = memGetInt(OUT);
        GlBuffers.glBindBuffer(target, name);
        GlBuffers.nglBufferData(target, size, data, usage);
        return name;
    }

    static void image(int internal, int width, int height, int format, int type, ByteBuffer data) {
        GlTextures.nglTexImage2D(T2D, 0, internal, width, height, 0, format, type, data == null ? 0 : memAddress(data));
    }

    static int[] pixels(int level, int count) {
        ByteBuffer data = memAlloc(count * 4);
        GlTextures.nglGetTexImage(T2D, level, RGBA, UB, memAddress(data));
        int[] out = ints(data, count);
        memFree(data);
        return out;
    }

    static int[] ints(ByteBuffer data, int count) {
        int[] out = new int[count];
        for (int i = 0; i < count; i++) out[i] = data.getInt(i * 4);
        return out;
    }

    static int[] read(int width, int height) {
        ByteBuffer data = memAlloc(width * height * 4);
        GlFramebuffers.nglReadPixels(0, 0, width, height, RGBA, UB, memAddress(data));
        int[] out = ints(data, width * height);
        memFree(data);
        return out;
    }

    static void same(int[] expected, int[] actual, int tolerance, String what) {
        for (int i = 0; i < expected.length; i++) {
            for (int s = 0; s < 32; s += 8) {
                if (Math.abs((expected[i] >>> s & 255) - (actual[i] >>> s & 255)) <= tolerance) continue;
                check(false, what + ": pixel " + i + " expected " + Integer.toHexString(expected[i]) + ", got " + Integer.toHexString(actual[i]));
                return;
            }
        }
        check(true, what);
    }

    /** internal format, base, bits (negative = float, 0 = see code), signed */
    private static final Object[][] INTERNAL = {
            {0x1908, "RGBA", 8}, {0x8058, "RGBA", 8}, {4, "RGBA", 8}, {0x1907, "RGB", 8}, {0x8051, "RGB", 8}, {0x8C43, "RGBA", 8}, {0x8C41, "RGB", 8},
            {0x1909, "L", 8}, {0x8040, "L", 8}, {0x1906, "A", 8}, {0x803C, "A", 8}, {0x190A, "LA", 8}, {0x8045, "LA", 8}, {0x8049, "I", 8}, {0x804B, "I", 8},
            {0x1903, "R", 8}, {0x8229, "R", 8}, {0x822B, "RG", 8}, {0x805B, "RGBA", 16}, {0x8054, "RGB", 16}, {0x822A, "R", 16}, {0x822C, "RG", 16}, {0x8042, "L", 16}, {0x803E, "A", 16},
            {0x881A, "RGBA", -11}, {0x881B, "RGB", -11}, {0x8814, "RGBA", -24}, {0x8815, "RGB", -24}, {0x822D, "R", -11}, {0x822E, "R", -24}, {0x822F, "RG", -11}, {0x8230, "RG", -24},
            {0x881C, "A", -11}, {0x881E, "L", -11}, {0x8059, "RGBA", 10}, {0x8C3A, "RGB", -6}, {0x8C3D, "RGB", -9}, {0x8F97, "RGBA", 7}, {0x8F9B, "RGBA", 15}, {0x8F94, "R", 7}};
    private static final int[] CLIENT = {RGBA, BGRA, 0x1907, 0x80E0, 0x8000, 0x1903, 0x1904, 0x1905, 0x1906, 0x8227, 0x1909, 0x190A};

    private static double store(double value, int bits, boolean signed) {
        if (bits > 0) return Math.max(signed ? -1 : 0, Math.min(1, value));
        return bits > -11 ? Math.max(0, value) : value;
    }

    private static void formats() {
        int width = 7, height = 5, pairs = 0;
        for (Object[] row : INTERNAL) {
            int internal = (Integer) row[0], bits = (Integer) row[2];
            String base = (String) row[1];
            boolean signed = bits == 7 || bits == 15;
            for (int format : CLIENT) {
                int count = Reference.components(format).length();
                int[] types = Reference.PLAIN;
                int[][] packed = count == 3 ? Reference.PACKED3 : count == 4 && format != 0x8000 ? Reference.PACKED4 : new int[0][];
                types = Arrays.copyOf(types, types.length + packed.length);
                for (int i = 0; i < packed.length; i++) types[Reference.PLAIN.length + i] = packed[i][0];
                for (int type : types) {
                    pairs++;
                    String name = Integer.toHexString(internal) + " " + Reference.components(format) + " " + Integer.toHexString(type);
                    int size = Reference.pixelSize(format, type), row4 = width * size + 3 & ~3;
                    ByteBuffer data = random(row4 * height), back = memAlloc(row4 * height), floats = memAlloc(width * height * 16);
                    boolean floating = type == FLOAT || type == Reference.HF;
                    if (floating) {
                        for (int y = 0; y < height; y++) {
                            for (int x = 0; x < width * count; x++) {
                                float value = RANDOM.nextFloat() * (bits < 0 ? 4 : 1.2f) - (bits < 0 ? 0 : 0.1f);
                                if (type == FLOAT) data.putFloat(y * row4 + x * 4, value);
                                else data.putShort(y * row4 + x * 2, Float.floatToFloat16(value));
                            }
                        }
                    }
                    int texture = texture(T2D);
                    image(internal, width, height, format, type, data);
                    GlTextures.nglGetTexImage(T2D, 0, format, type, memAddress(back));
                    GlTextures.nglGetTexImage(T2D, 0, RGBA, FLOAT, memAddress(floats));
                    noError(name);
                    boolean good = true;
                    String detail = "";
                    for (int i = 0; i < width * height && good; i++) {
                        int at = i / width * row4 + i % width * size;
                        double[] stored = Reference.stored(Reference.rgba(data, at, format, type, false, false), base);
                        for (int c = 0; c < 4; c++) stored[c] = c == 3 && !base.contains("A") ? 1 : store(stored[c], bits, signed);
                        double[] wide = Reference.rgba(floats, i * 16, RGBA, FLOAT, false, false);
                        double top = Math.max(1, Math.max(Math.abs(stored[0]) + Math.abs(stored[1]) + Math.abs(stored[2]), Math.abs(stored[3])));
                        double step = bits > 0 ? 1.0 / ((1L << bits) - 1) : top / (1L << -bits - 1);
                        for (int c = 0; c < 4; c++) {
                            double limit = (bits == 10 && c == 3 ? 1 / 3.0 : step) * 0.51 + 1e-6;
                            if (Math.abs(wide[c] - stored[c]) > limit) {
                                good = false;
                                detail = " stored " + Arrays.toString(stored) + " read " + Arrays.toString(wide);
                            }
                        }
                        double[] expected = Reference.expected(stored, format, type), actual = Reference.raw(back, at, format, type, false, false);
                        for (int c = 0; c < expected.length; c++) {
                            double limit = (Reference.step(type, c) * top + step * 3) * 0.51 + (bits == 10 ? 0.17 : 0) + 1e-6;
                            if (Math.abs(expected[c] - actual[c]) > limit) {
                                good = false;
                                detail = " expected " + Arrays.toString(expected) + " got " + Arrays.toString(actual);
                            }
                        }
                    }
                    check(good, name + detail);
                    delete(texture);
                    memFree(data);
                    memFree(back);
                    memFree(floats);
                }
            }
        }
        System.out.println("format pairs: " + pairs);
    }

    private static void integerFormats() {
        int[][] formats = {{0x8D7C, 0x8D99, 0x1401}, {0x8D8E, 0x8D99, 0x1400}, {0x8D76, 0x8D99, 0x1403}, {0x8D88, 0x8D99, 0x1402}, {0x8D70, 0x8D99, 0x1405}, {0x8D82, 0x8D99, 0x1404},
                {0x8232, 0x8D94, 0x1401}, {0x8235, 0x8D94, 0x1404}, {0x8236, 0x8D94, 0x1405}, {0x823C, 0x8228, 0x1405}};
        for (int[] f : formats) {
            int size = 16 * 4 * Reference.pixelSize(f[1], f[2]);
            ByteBuffer data = random(size), back = memAlloc(size);
            int texture = texture(T2D);
            image(f[0], 16, 4, f[1], f[2], data);
            GlTextures.nglGetTexImage(T2D, 0, f[1], f[2], memAddress(back));
            noError("integer " + Integer.toHexString(f[0]));
            equal(data, back, "integer " + Integer.toHexString(f[0]));
            delete(texture);
            memFree(data);
            memFree(back);
        }
    }

    private static void depthFormats() {
        for (int internal : new int[]{0x1902, 0x81A5, 0x81A6, 0x81A7, 0x8CAC, 0x84F9, 0x88F0, 0x8CAD}) {
            String name = "depth " + Integer.toHexString(internal);
            ByteBuffer data = memAlloc(16 * 16 * 4), back = memAlloc(16 * 16 * 4);
            for (int i = 0; i < 256; i++) data.putFloat(i * 4, RANDOM.nextFloat());
            int texture = texture(T2D);
            image(internal, 16, 16, 0x1902, FLOAT, data);
            GlTextures.nglGetTexImage(T2D, 0, 0x1902, FLOAT, memAddress(back));
            noError(name);
            equal(data, back, name);
            GlTextures.nglGetTexImage(T2D, 0, 0x1902, 0x1405, memAddress(back));
            boolean good = true;
            for (int i = 0; i < 256; i++) good &= Math.abs(Integer.toUnsignedLong(back.getInt(i * 4)) / 4294967295.0 - data.getFloat(i * 4)) < 1e-6;
            check(good, name + " as uint");
            if (internal == 0x88F0 || internal == 0x84F9 || internal == 0x8CAD) {
                for (int i = 0; i < 1024; i++) data.put(i, (byte) RANDOM.nextInt());
                image(internal, 16, 16, 0x84F9, 0x84FA, data);
                GlTextures.nglGetTexImage(T2D, 0, 0x84F9, 0x84FA, memAddress(back));
                noError(name + " packed");
                equal(data, back, name + " packed");
            }
            delete(texture);
            memFree(data);
            memFree(back);
        }
    }

    private static void store(int name, int value) {
        PixelTransfer.glPixelStorei(name, value);
    }

    private static void subImages() {
        int size = 64;
        int[] model = new int[size * size];
        int texture = texture(T2D), copy = texture(T2D);
        image(RGBA, size, size, RGBA, UB, null);
        GlTextures.glBindTexture(T2D, texture);
        ByteBuffer first = random(size * size * 4);
        image(RGBA, size, size, BGRA, REV, first);
        for (int i = 0; i < model.length; i++) model[i] = swapRedBlue(first.getInt(i * 4));
        framebuffer();
        GlFramebuffers.glFramebufferTexture2D(FBO, COLOR0, T2D, texture, 0);
        for (int round = 0; round < 40; round++) {
            for (int n = RANDOM.nextInt(60); n >= 0; n--) {
                int w = 1 + RANDOM.nextInt(16), h = 1 + RANDOM.nextInt(16), x = RANDOM.nextInt(size - w + 1), y = RANDOM.nextInt(size - h + 1);
                int row = w + RANDOM.nextInt(5), skipX = RANDOM.nextInt(row - w + 1), skipY = RANDOM.nextInt(3);
                boolean swap = RANDOM.nextBoolean(), bgra = RANDOM.nextBoolean();
                ByteBuffer data = random(row * (h + skipY) * 4);
                store(0x0CF2, row);
                store(0x0CF3, skipY);
                store(0x0CF4, skipX);
                store(0x0CF0, swap ? 1 : 0);
                GlTextures.nglTexSubImage2D(T2D, 0, x, y, w, h, bgra ? BGRA : RGBA, REV, memAddress(data));
                for (int j = 0; j < h; j++) {
                    for (int i = 0; i < w; i++) {
                        int value = data.getInt(((j + skipY) * row + skipX + i) * 4);
                        if (swap) value = Integer.reverseBytes(value);
                        model[(y + j) * size + x + i] = bgra ? swapRedBlue(value) : value;
                    }
                }
                memFree(data);
            }
            for (int name : new int[]{0x0CF2, 0x0CF3, 0x0CF4, 0x0CF0}) store(name, 0);
            switch (round % 4) {
                case 0 -> same(model, pixels(0, model.length), 0, "sub images round " + round);
                // Uses the texture in the main command buffer, so the next uploads must not reach back before this copy.
                case 1, 2 -> {
                    GlTextures.glBindTexture(T2D, copy);
                    GlTextures.glCopyTexSubImage2D(T2D, 0, 0, 0, 0, 0, size, size);
                    GlTextures.glBindTexture(T2D, texture);
                    int[] before = model.clone();
                    ByteBuffer data = random(8 * 8 * 4);
                    GlTextures.nglTexSubImage2D(T2D, 0, 0, 0, 8, 8, RGBA, UB, memAddress(data));
                    for (int i = 0; i < 64; i++) model[i / 8 * size + i % 8] = data.getInt(i * 4);
                    memFree(data);
                    GlTextures.glBindTexture(T2D, copy);
                    same(before, pixels(0, model.length), 0, "copy before upload, round " + round);
                    GlTextures.glBindTexture(T2D, texture);
                    same(model, pixels(0, model.length), 0, "upload after copy, round " + round);
                }
                default -> Frames.present();
            }
        }
        noError("sub images");
        memFree(first);
        delete(copy);
        delete(texture);
        GlFramebuffers.glBindFramebuffer(FBO, 0);
    }

    static int swapRedBlue(int value) {
        return value & 0xFF00FF00 | (value & 255) << 16 | value >>> 16 & 255;
    }

    private static void targets() {
        ByteBuffer data = random(8 * 8 * 8 * 4), back = memAlloc(8 * 8 * 8 * 4);
        int volume = texture(0x806F);
        GlTextures.nglTexImage3D(0x806F, 0, 0x8058, 8, 8, 8, 0, RGBA, UB, memAddress(data));
        GlTextures.nglGetTexImage(0x806F, 0, RGBA, UB, memAddress(back));
        equal(data, back, "3D image");
        GlTextures.nglTexSubImage3D(0x806F, 0, 2, 3, 4, 2, 2, 2, RGBA, UB, memAddress(data));
        GlTextures.nglGetTexImage(0x806F, 0, RGBA, UB, memAddress(back));
        equal(data.getInt(0), back.getInt((4 * 64 + 3 * 8 + 2) * 4), "3D sub image");
        equal(data.getInt(7 * 4), back.getInt((5 * 64 + 4 * 8 + 3) * 4), "3D sub image, last texel");
        int array = texture(0x8C1A);
        GlTextures.nglTexImage3D(0x8C1A, 0, 0x8058, 8, 8, 8, 0, RGBA, UB, memAddress(data));
        GlTextures.nglGetTexImage(0x8C1A, 0, RGBA, UB, memAddress(back));
        equal(data, back, "2D array");
        int cube = texture(0x8513);
        for (int face = 0; face < 6; face++) GlTextures.nglTexImage2D(0x8515 + face, 0, 0x8058, 8, 8, 0, RGBA, UB, memAddress(data) + face * 256L);
        boolean good = true;
        for (int face = 0; face < 6; face++) {
            GlTextures.nglGetTexImage(0x8515 + face, 0, RGBA, UB, memAddress(back));
            for (int i = 0; i < 64; i++) good &= back.getInt(i * 4) == data.getInt(face * 256 + i * 4);
        }
        check(good, "cube faces");
        int line = texture(0x0DE0);
        GlTextures.nglTexImage1D(0x0DE0, 0, 0x8058, 64, 0, RGBA, UB, memAddress(data));
        GlTextures.nglGetTexImage(0x0DE0, 0, RGBA, UB, memAddress(back));
        good = true;
        for (int i = 0; i < 64; i++) good &= back.getInt(i * 4) == data.getInt(i * 4);
        check(good, "1D image");

        framebuffer();
        for (int[] target : new int[][]{{volume, 5}, {array, 6}}) {
            GlFramebuffers.glFramebufferTextureLayer(FBO, COLOR0, target[0], 0, target[1]);
            equal(0x8CD5, GlFramebuffers.glCheckFramebufferStatus(FBO), "layer framebuffer status");
            GlFixed.glClearColor(1, 0, 1, 0);
            GlFramebuffers.glClear(0x4000);
            int[] expected = new int[64];
            Arrays.fill(expected, 0x00FF00FF);
            same(expected, read(8, 8), 0, "clear layer " + target[1]);
        }
        GlTextures.nglGetTexImage(0x8C1A, 0, RGBA, UB, memAddress(back));
        equal(data.getInt(5 * 256), back.getInt(5 * 256), "layer below a cleared one");
        equal(data.getInt(7 * 256), back.getInt(7 * 256), "layer above a cleared one");
        int partial = texture(T2D);
        image(0x8058, 8, 8, RGBA, UB, null);
        GlFramebuffers.glFramebufferTexture2D(FBO, COLOR0, T2D, partial, 2);
        equal(0x8CD6, GlFramebuffers.glCheckFramebufferStatus(FBO), "status with an undefined level");
        GlFramebuffers.glClear(0x4000);
        for (int l = 1; l < 3; l++) GlTextures.nglTexImage2D(T2D, l, 0x8058, 8 >> l, 8 >> l, 0, RGBA, UB, 0);
        equal(0x8CD5, GlFramebuffers.glCheckFramebufferStatus(FBO), "status once the level is defined");
        GlFramebuffers.glClear(0x4000);
        same(new int[]{0x00FF00FF, 0x00FF00FF, 0x00FF00FF, 0x00FF00FF}, read(2, 2), 0, "clear a mip level");
        same(new int[16], pixels(1, 16), 0, "level next to a cleared one");
        for (int name : new int[]{volume, array, cube, line, partial}) delete(name);
        GlFramebuffers.glBindFramebuffer(FBO, 0);
        noError("targets");
        memFree(data);
        memFree(back);
    }

    private static int average(int[] source, int width, int x, int y) {
        int out = 0;
        for (int s = 0; s < 32; s += 8) {
            int sum = 0;
            for (int i = 0; i < 4; i++) sum += source[(y * 2 + i / 2) * width + x * 2 + i % 2] >>> s & 255;
            out |= (sum + 2) / 4 << s;
        }
        return out;
    }

    private static void checkMips(int[] level, int width, String what) {
        for (int l = 1; width >> l > 0; l++) {
            int size = width >> l;
            int[] expected = new int[size * size];
            for (int i = 0; i < expected.length; i++) expected[i] = average(level, size * 2, i % size, i / size);
            int[] actual = pixels(l, size * size);
            same(expected, actual, 1, what + " level " + l);
            level = actual;
        }
    }

    private static void mipmaps() {
        ByteBuffer data = random(32 * 32 * 4);
        int texture = texture(T2D);
        image(0x8058, 32, 32, RGBA, UB, data);
        GlTextures.glGenerateMipmap(T2D);
        same(ints(data, 1024), pixels(0, 1024), 0, "base level kept");
        checkMips(ints(data, 1024), 32, "glGenerateMipmap");
        int legacy = texture(T2D);
        GlTextures.glTexParameteri(T2D, 0x8191, 1);
        image(0x8058, 32, 32, BGRA, REV, data);
        checkMips(pixels(0, 1024), 32, "GL_GENERATE_MIPMAP");
        GlTextures.nglTexSubImage2D(T2D, 0, 4, 4, 8, 8, RGBA, UB, memAddress(data));
        checkMips(pixels(0, 1024), 32, "GL_GENERATE_MIPMAP after a sub image");

        // The block atlas: limits first, then empty levels, then sub images into each level.
        int atlas = texture(T2D);
        GlTextures.glTexParameteri(T2D, 0x813D, 3);
        for (int l = 0; l <= 3; l++) GlTextures.nglTexImage2D(T2D, l, RGBA, 64 >> l, 64 >> l, 0, BGRA, REV, 0);
        for (int l = 0; l <= 3; l++) GlTextures.nglTexSubImage2D(T2D, l, 16 >> l, 16 >> l, 16 >> l, 16 >> l, BGRA, REV, memAddress(data));
        for (int l = 0; l <= 3; l++) {
            int size = 64 >> l, tile = 16 >> l;
            int[] expected = new int[size * size];
            for (int i = 0; i < tile * tile; i++) expected[(tile + i / tile) * size + tile + i % tile] = swapRedBlue(data.getInt(i * 4));
            same(expected, pixels(l, size * size), 0, "atlas level " + l);
        }
        // Level by level without a limit, which grows the image.
        int grown = texture(T2D);
        for (int l = 0; l < 6; l++) GlTextures.nglTexImage2D(T2D, l, RGBA, 32 >> l, 32 >> l, 0, RGBA, UB, memAddress(data) + l);
        for (int l = 0; l < 6; l++) {
            int[] expected = new int[(32 >> l) * (32 >> l)];
            for (int i = 0; i < expected.length && l + i * 4 + 4 <= 4096; i++) expected[i] = data.getInt(l + i * 4);
            if (l > 0) same(expected, pixels(l, expected.length), 0, "grown level " + l);
        }
        for (int name : new int[]{texture, legacy, atlas, grown}) delete(name);
        noError("mipmaps");
        memFree(data);
    }

    private static void compressed() {
        ByteBuffer data = random(4 * 4 * 16), back = memAlloc(4 * 4 * 16);
        for (int[] f : new int[][]{{0x83F1, 8}, {0x83F3, 16}, {0x8E8C, 16}}) {
            int texture = texture(T2D);
            GlTextures.nglCompressedTexImage2D(T2D, 0, f[0], 16, 16, 0, 16 * f[1], memAddress(data));
            GlTextures.nglGetTexLevelParameteriv(T2D, 0, 0x86A0, OUT);
            equal(16 * f[1], memGetInt(OUT), "compressed size");
            GlTextures.nglCompressedTexSubImage2D(T2D, 0, 4, 4, 4, 4, f[0], f[1], memAddress(data));
            GlTextures.nglGetCompressedTexImage(T2D, 0, memAddress(back));
            boolean good = true;
            for (int i = 0; i < 16 * f[1]; i++) good &= back.get(i) == data.get(i / f[1] == 5 ? i % f[1] : i);
            check(good, "compressed " + Integer.toHexString(f[0]));
            noError("compressed");
            delete(texture);
        }
        memFree(data);
        memFree(back);
    }

    private static void fill(int[] model, int width, int x0, int y0, int x1, int y1, int value, int mask) {
        for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) model[y * width + x] = model[y * width + x] & ~mask | value & mask;
    }

    private static void clears() {
        int size = 32;
        int texture = texture(T2D);
        ByteBuffer data = random(size * size * 4);
        image(0x8058, size, size, RGBA, UB, data);
        int[] model = ints(data, size * size);
        framebuffer();
        GlFramebuffers.glFramebufferTexture2D(FBO, COLOR0, T2D, texture, 0);
        GlFramebuffers.nglGenRenderbuffers(1, OUT);
        int depth = memGetInt(OUT);
        GlFramebuffers.glBindRenderbuffer(0x8D41, depth);
        GlFramebuffers.glRenderbufferStorage(0x8D41, 0x88F0, size, size);
        GlFramebuffers.glFramebufferRenderbuffer(FBO, 0x821A, 0x8D41, depth);
        equal(0x8CD5, GlFramebuffers.glCheckFramebufferStatus(FBO), "status");
        int[] stencil = new int[size * size];
        float[] depths = new float[size * size];
        Arrays.fill(depths, 1f);
        ByteBuffer back = memAlloc(size * size * 4);
        for (int round = 0; round < 60; round++) {
            boolean scissor = RANDOM.nextInt(3) != 0;
            int x0 = 0, y0 = 0, x1 = size, y1 = size;
            if (scissor) {
                int x = RANDOM.nextInt(size) - 4, y = RANDOM.nextInt(size) - 4, w = RANDOM.nextInt(size), h = RANDOM.nextInt(size);
                GlFixed.glEnable(0x0C11);
                GlFixed.glScissor(x, y, w, h);
                x0 = Math.max(x, 0);
                y0 = Math.max(y, 0);
                x1 = Math.max(x0, Math.min(size, x + w));
                y1 = Math.max(y0, Math.min(size, y + h));
            } else {
                GlFixed.glDisable(0x0C11);
            }
            int rgba = RANDOM.nextInt(), channels = RANDOM.nextInt(3) == 0 ? RANDOM.nextInt(16) : 15, mask = 0;
            for (int c = 0; c < 4; c++) if ((channels >> c & 1) != 0) mask |= 255 << c * 8;
            GlFixed.glColorMask((channels & 1) != 0, (channels & 2) != 0, (channels & 4) != 0, (channels & 8) != 0);
            GlFixed.glClearColor((rgba & 255) / 255f, (rgba >> 8 & 255) / 255f, (rgba >> 16 & 255) / 255f, (rgba >>> 24) / 255f);
            float z = RANDOM.nextFloat();
            boolean writeDepth = RANDOM.nextInt(4) != 0;
            GlFixed.glDepthMask(writeDepth);
            GlFixed.glClearDepth(z);
            int s = RANDOM.nextInt(256), stencilMask = RANDOM.nextInt(3) == 0 ? RANDOM.nextInt(256) : 255;
            GlFixed.glStencilMask(stencilMask);
            GlFixed.glClearStencil(s);
            int bits = RANDOM.nextInt(8);
            GlFramebuffers.glClear(((bits & 1) != 0 ? 0x4000 : 0) | ((bits & 2) != 0 ? 0x100 : 0) | ((bits & 4) != 0 ? 0x400 : 0));
            if ((bits & 1) != 0) fill(model, size, x0, y0, x1, y1, rgba, mask);
            if ((bits & 4) != 0) fill(stencil, size, x0, y0, x1, y1, s, stencilMask);
            if ((bits & 2) != 0 && writeDepth) for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) depths[y * size + x] = z;
            if (round % 5 == 4) {
                same(model, read(size, size), 0, "clears, round " + round);
                GlFramebuffers.nglReadPixels(0, 0, size, size, 0x1902, FLOAT, memAddress(back));
                boolean good = true;
                for (int i = 0; i < depths.length; i++) good &= back.getFloat(i * 4) == depths[i];
                check(good, "depth clears, round " + round);
                GlFramebuffers.nglReadPixels(0, 0, size, size, 0x1901, UB, memAddress(back));
                good = true;
                for (int i = 0; i < stencil.length; i++) good &= (back.get(i) & 255) == stencil[i];
                check(good, "stencil clears, round " + round);
            }
            if (round % 7 == 6) Frames.present();
        }
        noError("clears");
        GlFixed.glDisable(0x0C11);
        GlFixed.glColorMask(true, true, true, true);
        GlFixed.glDepthMask(true);
        GlFixed.glStencilMask(-1);
        GlFramebuffers.glBindFramebuffer(FBO, 0);
        delete(texture);
        memPutInt(OUT, depth);
        GlFramebuffers.nglDeleteRenderbuffers(1, OUT);
        memFree(data);
        memFree(back);
    }

    private static void blits() {
        int size = 24;
        ByteBuffer data = random(size * size * 4);
        int source = texture(T2D);
        image(RGBA, size, size, BGRA, REV, data);
        int[] from = pixels(0, size * size);
        int target = texture(T2D);
        image(0x8058, size, size, RGBA, UB, null);
        int[] model = new int[size * size];
        int read = framebuffer();
        GlFramebuffers.glFramebufferTexture2D(FBO, COLOR0, T2D, source, 0);
        int draw = framebuffer();
        GlFramebuffers.glFramebufferTexture2D(FBO, COLOR0, T2D, target, 0);
        GlFramebuffers.glBindFramebuffer(READ, read);
        for (int round = 0; round < 60; round++) {
            int w = 1 + RANDOM.nextInt(20), h = 1 + RANDOM.nextInt(20), scale = 1 + RANDOM.nextInt(2);
            int sx = RANDOM.nextInt(size + 8) - 8, sy = RANDOM.nextInt(size + 8) - 8, dx = RANDOM.nextInt(size + 8) - 8, dy = RANDOM.nextInt(size + 8) - 8;
            boolean flipX = RANDOM.nextBoolean(), flipY = RANDOM.nextBoolean();
            int dw = w * scale, dh = h * scale;
            GlFramebuffers.glBlitFramebuffer(flipX ? sx + w : sx, flipY ? sy + h : sy, flipX ? sx : sx + w, flipY ? sy : sy + h, dx, dy, dx + dw, dy + dh, 0x4000, 0x2600);
            for (int y = 0; y < dh; y++) {
                for (int x = 0; x < dw; x++) {
                    int px = x / scale, py = y / scale, fx = sx + (flipX ? w - 1 - px : px), fy = sy + (flipY ? h - 1 - py : py), tx = dx + x, ty = dy + y;
                    if (fx >= 0 && fy >= 0 && fx < size && fy < size && tx >= 0 && ty >= 0 && tx < size && ty < size && scale == 1) model[ty * size + tx] = from[fy * size + fx];
                    else if (scale == 2 && fx >= 0 && fy >= 0 && fx < size && fy < size && tx >= 0 && ty >= 0 && tx < size && ty < size) model[ty * size + tx] = from[fy * size + fx];
                }
            }
            GlTextures.glBindTexture(T2D, target);
            int[] actual = pixels(0, size * size);
            // A target edge through the middle of a source texel moves the nearest sample by one; only exact cases are compared.
            boolean exact = scale == 1 || dx >= 0 && dy >= 0 && dx + dw <= size && dy + dh <= size;
            if (exact) same(model, actual, 0, "blit round " + round + " scale " + scale + " flip " + flipX + " " + flipY);
            model = actual;
        }
        GlFramebuffers.glBindFramebuffer(FBO, draw);
        int[] before = model.clone();
        GlFramebuffers.glBlitFramebuffer(0, 0, 16, 16, 4, 6, 20, 22, 0x4000, 0x2600);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) model[(y + 6) * size + x + 4] = before[y * size + x];
        same(model, read(size, size), 0, "overlapping blit");
        GlTextures.glBindTexture(T2D, source);
        GlTextures.glCopyTexImage2D(T2D, 0, 0x1907, 2, 3, 10, 12, 0);
        int[] expected = new int[120];
        for (int i = 0; i < 120; i++) expected[i] = model[(3 + i / 10) * size + 2 + i % 10] | 0xFF000000;
        same(expected, pixels(0, 120), 0, "glCopyTexImage2D to RGB");
        for (int internal : new int[]{0x1906, 0x1909, 0x190A}) {
            GlTextures.glCopyTexImage2D(T2D, 0, internal, 2, 3, 10, 12, 0);
            for (int i = 0; i < 120; i++) {
                int value = model[(3 + i / 10) * size + 2 + i % 10];
                expected[i] = internal == 0x1906 ? value & 0xFF000000 : internal == 0x1909 ? value & 255 | 0xFF000000 : value & 0xFF0000FF;
            }
            same(expected, pixels(0, 120), 0, "glCopyTexImage2D to " + Integer.toHexString(internal));
        }
        noError("blits");
        GlFramebuffers.glBindFramebuffer(FBO, 0);
        delete(source);
        delete(target);
        memFree(data);
    }

    private static void depthBlits() {
        int size = 16;
        int[] textures = new int[3], fbos = new int[3];
        ByteBuffer data = memAlloc(size * size * 4), back = memAlloc(size * size * 4);
        for (int i = 0; i < size * size; i++) data.putFloat(i * 4, RANDOM.nextFloat());
        for (int i = 0; i < 3; i++) {
            textures[i] = texture(T2D);
            image(i == 2 ? 0x81A6 : 0x88F0, size, size, 0x1902, FLOAT, i == 0 ? data : null);
            fbos[i] = framebuffer();
            GlFramebuffers.glFramebufferTexture2D(FBO, 0x8D00, T2D, textures[i], 0);
        }
        for (int i = 1; i < 3; i++) {
            GlFramebuffers.glBindFramebuffer(READ, fbos[0]);
            GlFramebuffers.glBindFramebuffer(DRAW, fbos[i]);
            GlFramebuffers.glBlitFramebuffer(0, 0, size, size, 0, 0, size, size, 0x100, 0x2600);
            GlFramebuffers.glBindFramebuffer(READ, fbos[i]);
            GlFramebuffers.nglReadPixels(0, 0, size, size, 0x1902, FLOAT, memAddress(back));
            equal(data, back, "depth blit " + i);
        }
        noError("depth blits");
        GlFramebuffers.glBindFramebuffer(FBO, 0);
        for (int texture : textures) delete(texture);
        memFree(data);
        memFree(back);
    }

    private static void pixelBuffers() {
        int size = 32, bytes = size * size * 4;
        ByteBuffer data = random(bytes + 64), back = memAlloc(bytes);
        buffer(0x88EC, bytes + 64, memAddress(data), 0x88E4);
        int texture = texture(T2D);
        for (int format : new int[]{RGBA, BGRA}) {
            GlTextures.nglTexImage2D(T2D, 0, 0x8058, size, size, 0, format, UB, 64);
            GlTextures.nglGetTexImage(T2D, 0, format, UB, memAddress(back));
            equal(data.slice(64, bytes), back, "unpack buffer " + Integer.toHexString(format));
        }
        GlBuffers.glBindBuffer(0x88EC, 0);
        framebuffer();
        GlFramebuffers.glFramebufferTexture2D(FBO, COLOR0, T2D, texture, 0);
        int pack = buffer(0x88EB, bytes, 0, 0x88E1);
        for (int format : new int[]{RGBA, BGRA, 0x8000}) {
            long serial = Frames.serial;
            GlFramebuffers.nglReadPixels(0, 0, size, size, format, UB, 0);
            if (format != 0x8000) equal(serial, Frames.serial, "read into a pack buffer submits nothing " + Integer.toHexString(format));
            GlBuffers.nglGetBufferSubData(0x88EB, 0, bytes, memAddress(back));
            int[] actual = ints(back, size * size);
            for (int i = 0; i < actual.length; i++) actual[i] = format == BGRA ? swapRedBlue(actual[i]) : format == RGBA ? actual[i] : Integer.reverseBytes(actual[i]);
            GlBuffers.glBindBuffer(0x88EB, 0);
            same(pixels(0, size * size), actual, 0, "pack buffer " + Integer.toHexString(format));
            GlBuffers.glBindBuffer(0x88EB, pack);
        }
        // Buffer written by the GPU in this submission, then used as a texture source.
        GlFramebuffers.nglReadPixels(0, 0, size, size, RGBA, UB, 0);
        GlBuffers.glBindBuffer(0x88EB, 0);
        GlBuffers.glBindBuffer(0x88EC, pack);
        int second = texture(T2D);
        GlTextures.nglTexImage2D(T2D, 0, 0x8058, size, size, 0, RGBA, UB, 0);
        GlBuffers.glBindBuffer(0x88EC, 0);
        int[] copied = pixels(0, size * size);
        GlTextures.glBindTexture(T2D, texture);
        same(pixels(0, size * size), copied, 0, "read into a buffer and back into a texture");
        noError("pixel buffers");
        GlFramebuffers.glBindFramebuffer(FBO, 0);
        delete(texture);
        delete(second);
        memFree(data);
        memFree(back);
    }

    private static void reuse() {
        int size = 16, rounds = 12;
        int source = texture(T2D);
        image(0x8058, size, size, RGBA, UB, null);
        framebuffer();
        GlFramebuffers.glFramebufferTexture2D(FBO, COLOR0, T2D, source, 0);
        int[] copies = new int[rounds];
        int[][] expected = new int[rounds][];
        long serial = Frames.serial;
        for (int i = 0; i < rounds; i++) {
            ByteBuffer data = random(size * size * 4);
            GlTextures.glBindTexture(T2D, source);
            if (i % 2 == 0) image(0x8058, size, size, RGBA, UB, data);
            else GlTextures.nglTexSubImage2D(T2D, 0, 0, 0, size, size, RGBA, UB, memAddress(data));
            expected[i] = ints(data, size * size);
            copies[i] = texture(T2D);
            GlTextures.glCopyTexImage2D(T2D, 0, 0x8058, 0, 0, size, size, 0);
            memFree(data);
        }
        delete(source);
        for (int i = 0; i < 20; i++) {
            int other = texture(T2D);
            ByteBuffer data = random(size * size * 4);
            image(0x8058, size, size, RGBA, UB, data);
            memFree(data);
            delete(other);
        }
        equal(serial, Frames.serial, "all in one submission");
        for (int i = 0; i < rounds; i++) {
            GlTextures.glBindTexture(T2D, copies[i]);
            same(expected[i], pixels(0, size * size), 0, "reuse in one submission " + i);
            delete(copies[i]);
        }
        noError("reuse");
        GlFramebuffers.glBindFramebuffer(FBO, 0);
    }

    private static void rectangles() {
        int size = 16;
        int texture = texture(T2D);
        image(0x8058, size, size, RGBA, UB, null);
        framebuffer();
        GlFramebuffers.glFramebufferTexture2D(FBO, COLOR0, T2D, texture, 0);
        ByteBuffer data = random(4 * 4 * 4);
        GlFramebuffers.glWindowPos2i(3, 5);
        GlFramebuffers.nglDrawPixels(4, 4, RGBA, UB, memAddress(data));
        int[] model = new int[size * size];
        for (int i = 0; i < 16; i++) model[(5 + i / 4) * size + 3 + i % 4] = data.getInt(i * 4);
        same(model, read(size, size), 0, "glDrawPixels");
        GlFramebuffers.glWindowPos2i(9, 1);
        GlFramebuffers.glCopyPixels(3, 5, 4, 4, 0x1800);
        for (int i = 0; i < 16; i++) model[(1 + i / 4) * size + 9 + i % 4] = data.getInt(i * 4);
        same(model, read(size, size), 0, "glCopyPixels");
        store(0x0CF5, 1);
        GlState.colorR = GlState.colorG = GlState.colorB = GlState.colorA = 1;
        ByteBuffer bits = memAlloc(2);
        bits.put(0, (byte) 0b10110000).put(1, (byte) 0b01000000);
        GlFramebuffers.glWindowPos2i(0, 14);
        GlFramebuffers.nglBitmap(4, 2, 0, 0, 5, 0, memAddress(bits));
        for (int at : new int[]{14 * size, 14 * size + 2, 14 * size + 3, 15 * size + 1}) model[at] = -1;
        same(model, read(size, size), 0, "glBitmap");
        store(0x0CF5, 4);
        noError("rectangles");
        GlFramebuffers.glBindFramebuffer(FBO, 0);
        delete(texture);
        memFree(data);
        memFree(bits);
    }

    private static int level(int target, int level, int name) {
        GlTextures.nglGetTexLevelParameteriv(target, level, name, OUT);
        return memGetInt(OUT);
    }

    private static int parameter(int name) {
        GlTextures.nglGetTexParameteriv(T2D, name, OUT);
        return memGetInt(OUT);
    }

    private static void queries() {
        GlTextures.nglTexImage2D(0x8064, 0, RGBA, 4096, 4096, 0, RGBA, UB, 0);
        equal(4096, level(0x8064, 0, 0x1000), "proxy width");
        GlTextures.nglTexImage2D(0x8064, 0, RGBA, 1 << 20, 16, 0, RGBA, UB, 0);
        equal(0, level(0x8064, 0, 0x1000), "proxy width of an oversized texture");
        noError("proxy");
        int texture = texture(T2D);
        equal(0x2702, parameter(0x2801), "default min filter");
        equal(0x2901, parameter(0x2802), "default wrap");
        equal(1000, parameter(0x813D), "default max level");
        image(RGBA, 20, 10, BGRA, REV, null);
        equal(20, level(T2D, 0, 0x1000), "width");
        equal(10, level(T2D, 0, 0x1001), "height");
        equal(8, level(T2D, 0, 0x805F), "alpha size");
        equal(0, level(T2D, 1, 0x1000), "width of a missing level");
        GlTextures.glTexParameterf(T2D, 0x2801, 0x2601);
        equal(0x2601, parameter(0x2801), "min filter set as a float");
        for (int i = 0; i < 4; i++) memPutFloat(OUT + 64 + i * 4L, i / 4f);
        GlTextures.nglTexParameterfv(T2D, 0x1004, OUT + 64);
        GlTextures.nglGetTexParameterfv(T2D, 0x1004, OUT);
        equal(0.75f, memGetFloat(OUT + 12), "border color");
        for (int i = 0; i < 4; i++) memPutInt(OUT + 64 + i * 4L, i == 3 ? 1 : 0x1903);
        GlTextures.nglTexParameteriv(T2D, 0x8E46, OUT + 64);
        equal(0x1903, parameter(0x8E44), "swizzle");
        equal(1, parameter(0x8E45), "swizzle one");
        int list = GlLists.glGenLists(1);
        GlLists.glNewList(list, 0x1300);
        for (int i = 0; i < 4; i++) memPutFloat(OUT + 64 + i * 4L, 0.5f);
        GlTextures.nglTexParameterfv(T2D, 0x1004, OUT + 64);
        GlLists.glEndList();
        memPutFloat(OUT + 64, 0f);
        GlTextures.nglGetTexParameterfv(T2D, 0x1004, OUT);
        equal(0f, memGetFloat(OUT), "border color while only recorded");
        GlLists.glCallList(list);
        GlTextures.nglGetTexParameterfv(T2D, 0x1004, OUT);
        equal(0.5f, memGetFloat(OUT), "border color from a display list");
        noError("parameters");
        check(GlTextures.glIsTexture(texture), "glIsTexture");
        delete(texture);
        check(!GlTextures.glIsTexture(texture), "glIsTexture after delete");
        GlTextures.glBindTexture(T2D, 777);
        check(GlTextures.glIsTexture(777), "bind of a made up name");
        delete(777);
        noError("names");
    }

    private static void maskedOutputs() {
        int size = 8;
        int[] textures = new int[3];
        framebuffer();
        for (int i = 0; i < 3; i++) {
            textures[i] = texture(T2D);
            image(0x8058, size, size, RGBA, UB, null);
            GlFramebuffers.glFramebufferTexture2D(FBO, COLOR0 + i, T2D, textures[i], 0);
        }
        // Output 1 goes nowhere, which leaves a hole between the attachments.
        for (int i = 0; i < 3; i++) memPutInt(OUT + i * 4L, i == 1 ? 0 : COLOR0 + i);
        GlFramebuffers.nglDrawBuffers(3, OUT);
        GlFixed.glClearColor(1, 1, 1, 1);
        GlFixed.glColorMask(false, true, false, true);
        GlFramebuffers.glClear(0x4000);
        GlFixed.glColorMask(true, true, true, true);
        for (int i = 0; i < 3; i++) {
            int[] expected = new int[size * size];
            if (i != 1) Arrays.fill(expected, 0xFF00FF00);
            GlTextures.glBindTexture(T2D, textures[i]);
            same(expected, pixels(0, expected.length), 0, "masked clear of attachment " + i);
        }
        noError("masked outputs");
        GlFramebuffers.glBindFramebuffer(FBO, 0);
        GlFixed.glClearColor(0, 0, 1, 1);
        GlFramebuffers.glClear(0x4000);
        int[] blue = new int[64 * 48];
        Arrays.fill(blue, 0xFFFF0000);
        same(blue, read(64, 48), 0, "default framebuffer clear");
        for (int name : textures) delete(name);
    }

    /** Images only get attachment usage once they are attached, with the contents they had. */
    private static void pascal() {
        boolean pascal = Vk.pascal;
        Vk.pascal = true;
        ByteBuffer data = random(32 * 32 * 4);
        try {
            int sampled = texture(T2D);
            image(0x8058, 32, 32, RGBA, UB, data);
            int uploaded = texture(T2D);
            GlTextures.glTexParameteri(T2D, 0x813D, 2);
            image(0x8058, 32, 32, RGBA, UB, data);
            GlTextures.glGenerateMipmap(T2D);
            int[] level = pixels(2, 64);
            check(!dedicated(sampled) && !dedicated(uploaded), "sampled textures share memory");
            int framebuffer = framebuffer();
            GlFramebuffers.glFramebufferTexture2D(FBO, COLOR0, T2D, uploaded, 0);
            check(dedicated(uploaded), "an attached texture has its own memory");
            equal(0x8CD5, GlFramebuffers.glCheckFramebufferStatus(FBO), "status after attaching an uploaded texture");
            same(ints(data, 1024), read(32, 32), 0, "contents after attaching");
            same(level, pixels(2, 64), 0, "mipmaps after attaching");
            int empty = texture(T2D);
            image(0x8058, 32, 32, RGBA, UB, null);
            GlFramebuffers.glFramebufferTexture2D(FBO, COLOR0, T2D, empty, 0);
            same(new int[1024], read(32, 32), 0, "an empty texture stays clear");
            GlFramebuffers.glBindFramebuffer(FBO, 0);
            memPutInt(OUT, framebuffer);
            GlFramebuffers.nglDeleteFramebuffers(1, OUT);
            for (int name : new int[]{sampled, uploaded, empty}) delete(name);
            noError("pascal");
        } finally {
            Vk.pascal = pascal;
            memFree(data);
        }
    }

    private static boolean dedicated(int name) {
        try (VmaAllocationInfo2 info = VmaAllocationInfo2.calloc()) {
            GlTextures.glBindTexture(T2D, name);
            Vma.vmaGetAllocationInfo2(Vk.vma, GlTextures.resolve(0, T2D).allocation, info);
            return info.dedicatedMemory();
        }
    }

    private static int allocations() {
        try (VmaTotalStatistics statistics = VmaTotalStatistics.calloc()) {
            Vma.vmaCalculateStatistics(Vk.vma, statistics);
            return statistics.total().statistics().allocationCount();
        }
    }

    /** Orphaned, resized and deleted textures must give their memory back. */
    private static void leaks() {
        ByteBuffer data = random(64 * 64 * 4);
        int kept = texture(T2D), before = 0;
        for (int frame = 0; frame < 300; frame++) {
            for (int i = 0; i < 4; i++) {
                GlTextures.glBindTexture(T2D, kept);
                image(0x8058, 32 + frame % 3 * 16, 32, RGBA, UB, data);
                int fbo = framebuffer();
                GlFramebuffers.glFramebufferTexture2D(FBO, COLOR0, T2D, kept, 0);
                int gone = texture(T2D);
                GlTextures.glCopyTexImage2D(T2D, 0, 0x8058, 0, 0, 32, 32, 0);
                GlTextures.glGenerateMipmap(T2D);
                delete(gone);
                GlFramebuffers.glBindFramebuffer(FBO, 0);
                memPutInt(OUT, fbo);
                GlFramebuffers.nglDeleteFramebuffers(1, OUT);
            }
            Frames.present();
            if (frame == 100) before = allocations();
        }
        int after = allocations();
        // Deletions still in flight on a slow driver account for a few dozen; one leak per round would be 800.
        check(after <= before + 100, "allocations grow from " + before + " to " + after);
        noError("leaks");
        delete(kept);
        memFree(data);
    }

    private static void speed() {
        int texture = texture(T2D);
        GlTextures.glTexParameteri(T2D, 0x813D, 4);
        for (int l = 0; l <= 4; l++) GlTextures.nglTexImage2D(T2D, l, RGBA, 1024 >> l, 1024 >> l, 0, BGRA, REV, 0);
        ByteBuffer tile = random(16 * 16 * 4);
        long best = Long.MAX_VALUE;
        for (int frame = 0; frame < 400; frame++) {
            long start = System.nanoTime();
            for (int i = 0; i < 200; i++) GlTextures.nglTexSubImage2D(T2D, 0, i % 64 * 16, i / 64 * 16, 16, 16, BGRA, REV, memAddress(tile));
            best = Math.min(best, System.nanoTime() - start);
            Frames.present();
        }
        System.out.println("200 atlas tiles of 16x16: " + best / 1000 + " us CPU");
        GlTextures.resolve(0, T2D);
        long sum = 0;
        for (int round = 0; round < 5; round++) {
            long start = System.nanoTime();
            for (int i = 0; i < 10_000_000; i++) sum += GlTextures.resolve(0, T2D).sampleView + GlTextures.resolvedSampler;
            if (round == 4) System.out.println("resolve: " + (System.nanoTime() - start) / 10_000_000.0 + " ns" + (sum == 1 ? " " : ""));
        }
        delete(texture);
        memFree(tile);
    }

    public static void main(String[] args) {
        Vk.init(0);
        GlFramebuffers.resizeDefault(64, 48);
        Runnable[] tests = {Main::formats, Main::integerFormats, Main::depthFormats, Main::subImages, Main::targets, Main::mipmaps, Main::compressed, Main::clears, Main::blits,
                Main::depthBlits, Main::pixelBuffers, Main::reuse, Main::rectangles, Main::queries, Main::maskedOutputs, Main::leaks, Main::pascal, Interop::run, Sampling::run, Main::speed};
        boolean untimed = args.length == 1 && args[0].equals("untimed");
        String[] names = {"formats", "integer", "depth", "subImages", "targets", "mipmaps", "compressed", "clears", "blits", "depthBlits", "pixelBuffers", "reuse", "rectangles", "queries", "maskedOutputs", "leaks", "pascal",
                "interop", "sampling", "speed"};
        for (int i = 0; i < tests.length; i++) {
            if (untimed ? names[i].equals("speed") : args.length > 0 && !Arrays.asList(args).contains(names[i])) continue;
            int before = failed, checked = checks, errors = Vk.validationErrors;
            try {
                tests[i].run();
            } catch (RuntimeException | Error e) {
                failed++;
                e.printStackTrace(System.out);
            }
            Frames.present();
            System.out.println(names[i] + ": " + (checks - checked) + " checks, " + (failed - before) + " failed, " + (Vk.validationErrors - errors) + " validation errors");
        }
        for (int i = 0; i < 3; i++) Frames.present();
        System.out.println("textures: " + (checks - failed) + " passed, " + failed + " failed; validation errors " + Vk.validationErrors);
        System.exit(failed == 0 && Vk.validationErrors == 0 ? 0 : 1);
    }
}
