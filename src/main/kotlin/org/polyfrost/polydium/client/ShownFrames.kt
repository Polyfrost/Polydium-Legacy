package org.polyfrost.polydium.client

import net.minecraft.client.Minecraft
import org.lwjgl.opengl.Display
import org.polyfrost.polydium.PolydiumConfig

// Ported from awruff's FPS mod with permission
object ShownFrames {
    private const val MIN_FPS = 5

    private val shownLimit = RateLimit()
    private val pollLimit = RateLimit()
    private var refreshRate = 0

    @JvmField
    var shown = true

    // The time this frame started, for "Read the Clock Once".
    @JvmField
    var nanos = 0L

    @JvmField
    var millis = 0L

    @JvmStatic
    fun startFrame() {
        nanos = System.nanoTime()
        millis = Minecraft.getTime()
        shown = !PolydiumConfig.INSTANCE.displayDecoupler || shownLimit.due(shownFps(), Int.MAX_VALUE)
    }

    @JvmStatic
    fun skips(onlyShown: Boolean): Boolean = onlyShown && !shown

    @JvmStatic
    fun pollDue(): Boolean {
        val rate = PolydiumConfig.INSTANCE.inputPollRate
        return rate <= 0 || pollLimit.due(rate, Int.MAX_VALUE)
    }

    fun shownFps(): Int {
        val fps = PolydiumConfig.INSTANCE.shownFps
        return if (fps <= 0) refreshRate() else fps.coerceIn(MIN_FPS, refreshRate())
    }

    // Some displays report 0 or 1.
    fun refreshRate(): Int {
        if (refreshRate == 0) {
            val reported = Display.getDesktopDisplayMode()?.frequency ?: 0
            refreshRate = if (reported > MIN_FPS) reported else 60
        }
        return refreshRate
    }
}
