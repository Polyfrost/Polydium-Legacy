package org.polyfrost.polydium.vulkan.bridge;

import static org.lwjgl.system.MemoryUtil.nmemAllocChecked;
import static org.lwjgl.system.MemoryUtil.nmemFree;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/** Native copies of Java arrays for the array overloads of GL functions. Small ones reuse one scratch block. */
// the segments cover blocks this class allocated itself
@SuppressWarnings("restricted")
public final class Arrays {
    private static final int SCRATCH_SIZE = 65536;
    private static final long SCRATCH = nmemAllocChecked(SCRATCH_SIZE);
    private static int used;

    private Arrays() {
    }

    private static long allocate(long bytes) {
        int start = used + 15 & -16;
        if (start + bytes > SCRATCH_SIZE) return nmemAllocChecked(bytes);
        used = start + (int) bytes;
        return SCRATCH + start;
    }

    private static void release(long address) {
        if (address >= SCRATCH && address < SCRATCH + SCRATCH_SIZE) used = 0;
        else nmemFree(address);
    }

    public static long in(float[] array) {
        if (array == null) return 0;
        long address = allocate((long) array.length << 2);
        MemorySegment.copy(array, 0, MemorySegment.ofAddress(address).reinterpret((long) array.length << 2), ValueLayout.JAVA_FLOAT, 0, array.length);
        return address;
    }

    public static void out(long address, float[] array) {
        if (array == null) return;
        MemorySegment.copy(MemorySegment.ofAddress(address).reinterpret((long) array.length << 2), ValueLayout.JAVA_FLOAT, 0, array, 0, array.length);
        release(address);
    }

    public static void free(long address, float[] array) {
        if (array != null) release(address);
    }

    public static long in(int[] array) {
        if (array == null) return 0;
        long address = allocate((long) array.length << 2);
        MemorySegment.copy(array, 0, MemorySegment.ofAddress(address).reinterpret((long) array.length << 2), ValueLayout.JAVA_INT, 0, array.length);
        return address;
    }

    public static void out(long address, int[] array) {
        if (array == null) return;
        MemorySegment.copy(MemorySegment.ofAddress(address).reinterpret((long) array.length << 2), ValueLayout.JAVA_INT, 0, array, 0, array.length);
        release(address);
    }

    public static void free(long address, int[] array) {
        if (array != null) release(address);
    }

    public static long in(short[] array) {
        if (array == null) return 0;
        long address = allocate((long) array.length << 1);
        MemorySegment.copy(array, 0, MemorySegment.ofAddress(address).reinterpret((long) array.length << 1), ValueLayout.JAVA_SHORT, 0, array.length);
        return address;
    }

    public static void out(long address, short[] array) {
        if (array == null) return;
        MemorySegment.copy(MemorySegment.ofAddress(address).reinterpret((long) array.length << 1), ValueLayout.JAVA_SHORT, 0, array, 0, array.length);
        release(address);
    }

    public static void free(long address, short[] array) {
        if (array != null) release(address);
    }

    public static long in(double[] array) {
        if (array == null) return 0;
        long address = allocate((long) array.length << 3);
        MemorySegment.copy(array, 0, MemorySegment.ofAddress(address).reinterpret((long) array.length << 3), ValueLayout.JAVA_DOUBLE, 0, array.length);
        return address;
    }

    public static void out(long address, double[] array) {
        if (array == null) return;
        MemorySegment.copy(MemorySegment.ofAddress(address).reinterpret((long) array.length << 3), ValueLayout.JAVA_DOUBLE, 0, array, 0, array.length);
        release(address);
    }

    public static void free(long address, double[] array) {
        if (array != null) release(address);
    }

    public static long in(long[] array) {
        if (array == null) return 0;
        long address = allocate((long) array.length << 3);
        MemorySegment.copy(array, 0, MemorySegment.ofAddress(address).reinterpret((long) array.length << 3), ValueLayout.JAVA_LONG, 0, array.length);
        return address;
    }

    public static void out(long address, long[] array) {
        if (array == null) return;
        MemorySegment.copy(MemorySegment.ofAddress(address).reinterpret((long) array.length << 3), ValueLayout.JAVA_LONG, 0, array, 0, array.length);
        release(address);
    }

    public static void free(long address, long[] array) {
        if (array != null) release(address);
    }
}
