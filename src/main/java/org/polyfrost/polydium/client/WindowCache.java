package org.polyfrost.polydium.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.Window;

// Ported from awruff's FPS mod with permission
public final class WindowCache {
    private static Window window;
    private static int width;
    private static int height;
    private static int guiScale;
    private static boolean unicode;
    private static Screen screen;

    private WindowCache() {
    }

    // The screen is part of the key because mods can give single screens their own scale.
    public static Window get(Minecraft minecraft, Operation<Window> original) {
        boolean nowUnicode = minecraft.isUnicode();
        if (window == null || width != minecraft.width || height != minecraft.height || guiScale != minecraft.options.guiScale
                || unicode != nowUnicode || screen != minecraft.screen) {
            window = original.call(minecraft);
            width = minecraft.width;
            height = minecraft.height;
            guiScale = minecraft.options.guiScale;
            unicode = nowUnicode;
            screen = minecraft.screen;
        }
        return window;
    }
}
