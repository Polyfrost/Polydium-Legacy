package org.polyfrost.polydium.client

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Runs without a GL context, so costs are measured on the CPU only.
 */
class AutoDisableTest {
    private var now = 1L
    private var spans = 0

    @BeforeEach
    fun reset() = AutoDisable.reset()

    @Test
    fun `measures few frames and uses the real recapture ratio`() {
        simulate(seconds = 10, overheadMicros = 200, drawMicros = 300, blitMicros = 0)

        assertFalse(AutoDisable.suppressed())
        assertTrue(spans in 1..300, "measured $spans spans")
    }

    @Test
    fun `disables caching when compositing costs more than the HUD`() {
        simulate(seconds = 10, overheadMicros = 0, drawMicros = 0, blitMicros = 200)

        assertTrue(AutoDisable.suppressed())
    }

    @Test
    fun `still decides at the lowest HUD rate`() {
        simulate(seconds = 80, overheadMicros = 0, drawMicros = 0, blitMicros = 200, hudFps = 1)

        assertTrue(AutoDisable.suppressed())
    }

    private fun simulate(seconds: Int, overheadMicros: Long, drawMicros: Long, blitMicros: Long, hudFps: Int = 60) {
        val framesPerCycle = FPS / hudFps
        for (frame in 0 until seconds * FPS) {
            now += 1_000_000_000L / FPS
            AutoDisable.tick(now, enabled = true, measurable = true, hudFps)
            if (AutoDisable.suppressed()) return
            if (frame % framesPerCycle == 0) {
                val pass = begin(AutoDisable.PASS)
                if (pass) spin(overheadMicros)
                if (begin(AutoDisable.DRAW) || pass) spin(drawMicros)
                AutoDisable.end(AutoDisable.DRAW)
                AutoDisable.end(AutoDisable.PASS)
                AutoDisable.onCycle()
            }
            if (begin(AutoDisable.BLIT)) spin(blitMicros)
            AutoDisable.end(AutoDisable.BLIT)
            AutoDisable.endFrame()
        }
    }

    private fun begin(kind: Int): Boolean = AutoDisable.begin(kind).also { if (it) spans++ }

    private fun spin(micros: Long) {
        val start = System.nanoTime()
        while (System.nanoTime() - start < micros * 1000) Thread.onSpinWait()
    }

    private companion object {
        const val FPS = 3000
    }
}
