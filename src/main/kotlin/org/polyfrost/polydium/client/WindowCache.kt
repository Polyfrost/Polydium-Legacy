package org.polyfrost.polydium.client

import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.render.Window

// Ported from awruff's FPS mod with permission
object WindowCache {
    private var window: Window? = null
    private var width = 0
    private var height = 0
    private var guiScale = 0
    private var unicode = false
    private var screen: Screen? = null

    // The screen is part of the key because mods can give single screens their own scale.
    @JvmStatic
    fun get(minecraft: Minecraft, original: Operation<Window>): Window {
        val nowUnicode = minecraft.isUnicode
        var window = window
        if (window == null || width != minecraft.width || height != minecraft.height || guiScale != minecraft.options.guiScale ||
            unicode != nowUnicode || screen !== minecraft.screen
        ) {
            window = original.call(minecraft)
            this.window = window
            width = minecraft.width
            height = minecraft.height
            guiScale = minecraft.options.guiScale
            unicode = nowUnicode
            screen = minecraft.screen
        }
        return window
    }
}
