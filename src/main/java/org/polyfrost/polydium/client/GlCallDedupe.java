package org.polyfrost.polydium.client;

// Ported from awruff's FPS mod with permission
public final class GlCallDedupe {
    public static int filterGeneration;

    private static final int[] BOUND_TEXTURES = new int[8];
    private static int activeUnit;

    private static boolean viewportKnown;
    private static int viewportX;
    private static int viewportY;
    private static int viewportWidth;
    private static int viewportHeight;

    private GlCallDedupe() {
    }

    // Mods can change the viewport with raw GL, so the known value is only trusted within a frame.
    public static void forgetViewport() {
        viewportKnown = false;
    }

    public static boolean viewportChanged(int x, int y, int width, int height) {
        if (viewportKnown && x == viewportX && y == viewportY && width == viewportWidth && height == viewportHeight) {
            return false;
        }
        viewportKnown = true;
        viewportX = x;
        viewportY = y;
        viewportWidth = width;
        viewportHeight = height;
        return true;
    }

    public static void activeTexture(int unit) {
        activeUnit = unit;
    }

    public static void bindTexture(int unit, int id) {
        if (unit >= 0 && unit < BOUND_TEXTURES.length) BOUND_TEXTURES[unit] = id;
    }

    public static int boundTexture() {
        return activeUnit >= 0 && activeUnit < BOUND_TEXTURES.length ? BOUND_TEXTURES[activeUnit] : -1;
    }
}
