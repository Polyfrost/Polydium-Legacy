package org.polyfrost.polydium.vulkan.test.textures;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** GL pixel rules written from the spec tables with plain doubles, independent of the engine's converter. */
final class Reference {
    static final int UB = 0x1401, B = 0x1400, US = 0x1403, S = 0x1402, UI = 0x1405, I = 0x1404, F = 0x1406, HF = 0x140B;
    static final int[] PLAIN = {UB, B, US, S, UI, I, F, HF};
    /** type, bytes, then the field widths from the first component on; negative type marks "first component in the low bits". */
    static final int[][] PACKED3 = {{0x8032, 1, 0, 3, 3, 2}, {0x8362, 1, 1, 3, 3, 2}, {0x8363, 2, 0, 5, 6, 5}, {0x8364, 2, 1, 5, 6, 5}};
    static final int[][] PACKED4 = {{0x8033, 2, 0, 4, 4, 4, 4}, {0x8365, 2, 1, 4, 4, 4, 4}, {0x8034, 2, 0, 5, 5, 5, 1}, {0x8366, 2, 1, 5, 5, 5, 1},
            {0x8035, 4, 0, 8, 8, 8, 8}, {0x8367, 4, 1, 8, 8, 8, 8}, {0x8036, 4, 0, 10, 10, 10, 2}, {0x8368, 4, 1, 10, 10, 10, 2}};

    private Reference() {
    }

    static String components(int format) {
        return switch (format) {
            case 0x1908, 0x8D99 -> "RGBA";
            case 0x80E1, 0x8D9B -> "BGRA";
            case 0x8000 -> "ABGR";
            case 0x1907, 0x8D98 -> "RGB";
            case 0x80E0, 0x8D9A -> "BGR";
            case 0x1903, 0x8D94, 0x1902 -> "R";
            case 0x1904 -> "G";
            case 0x1905 -> "B";
            case 0x1906 -> "A";
            case 0x8227, 0x8228 -> "RG";
            case 0x1909 -> "L";
            case 0x190A -> "LA";
            default -> throw new IllegalArgumentException(Integer.toHexString(format));
        };
    }

    static int[] packed(int type) {
        for (int[] p : PACKED3) if (p[0] == type) return p;
        for (int[] p : PACKED4) if (p[0] == type) return p;
        return null;
    }

    static int size(int type) {
        return switch (type) {
            case UB, B -> 1;
            case US, S, HF -> 2;
            default -> 4;
        };
    }

    static int pixelSize(int format, int type) {
        int[] packed = packed(type);
        return packed != null ? packed[1] : size(type) * components(format).length();
    }

    private static long bits(ByteBuffer data, int at, int size, boolean swap) {
        long value = 0;
        boolean little = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;
        for (int i = 0; i < size; i++) value |= (data.get(at + i) & 0xFFL) << 8 * (little != swap ? i : size - 1 - i);
        return value;
    }

    static double[] raw(ByteBuffer data, int at, int format, int type, boolean swap, boolean integer) {
        int count = components(format).length();
        double[] out = new double[count];
        int[] p = packed(type);
        if (p != null) {
            long bits = bits(data, at, p[1], swap);
            int shift = p[2] == 1 ? 0 : p[1] * 8;
            for (int i = 0; i < count; i++) {
                int width = p[3 + i];
                if (p[2] == 0) shift -= width;
                long value = bits >> shift & (1L << width) - 1;
                if (p[2] == 1) shift += width;
                out[i] = integer ? value : (double) value / ((1L << width) - 1);
            }
            return out;
        }
        int size = size(type);
        for (int i = 0; i < count; i++) {
            long bits = bits(data, at + i * size, size, swap);
            out[i] = switch (type) {
                case UB -> integer ? bits : bits / 255.0;
                case US -> integer ? bits : bits / 65535.0;
                case UI -> integer ? bits : bits / 4294967295.0;
                case B -> integer ? (byte) bits : Math.max(-1, (byte) bits / 127.0);
                case S -> integer ? (short) bits : Math.max(-1, (short) bits / 32767.0);
                case I -> integer ? (int) bits : Math.max(-1, (int) bits / 2147483647.0);
                case F -> Float.intBitsToFloat((int) bits);
                default -> Float.float16ToFloat((short) bits);
            };
        }
        return out;
    }

    static double[] rgba(ByteBuffer data, int at, int format, int type, boolean swap, boolean integer) {
        double[] raw = raw(data, at, format, type, swap, integer);
        double[] out = {0, 0, 0, 1};
        String components = components(format);
        for (int i = 0; i < raw.length; i++) {
            char c = components.charAt(i);
            if (c == 'L') out[0] = out[1] = out[2] = raw[i];
            else out["RGBA".indexOf(c)] = raw[i];
        }
        return out;
    }

    /** What the texture holds, as glGetTexImage reports it in RGBA. */
    static double[] stored(double[] v, String base) {
        return switch (base) {
            case "RGB" -> new double[]{v[0], v[1], v[2], 1};
            case "R", "L", "I" -> new double[]{v[0], 0, 0, 1};
            case "RG" -> new double[]{v[0], v[1], 0, 1};
            case "A" -> new double[]{0, 0, 0, v[3]};
            case "LA" -> new double[]{v[0], 0, 0, v[3]};
            default -> v.clone();
        };
    }

    /** Range and step of the client type for one component. */
    static double[] expected(double[] rgba, int format, int type) {
        String components = components(format);
        double[] out = new double[components.length()];
        boolean signed = type == B || type == S || type == I, floating = type == F || type == HF;
        for (int i = 0; i < out.length; i++) {
            char c = components.charAt(i);
            double value = c == 'L' ? rgba[0] + rgba[1] + rgba[2] : rgba["RGBA".indexOf(c)];
            out[i] = floating ? value : Math.max(signed ? -1 : 0, Math.min(1, value));
        }
        return out;
    }

    static double step(int type, int component) {
        int[] p = packed(type);
        if (p != null) return 1.0 / ((1L << p[3 + component]) - 1);
        return switch (type) {
            case UB -> 1 / 255.0;
            case B -> 1 / 127.0;
            case US -> 1 / 65535.0;
            case S -> 1 / 32767.0;
            case HF -> 1 / 1024.0;
            default -> 1e-6;
        };
    }
}
