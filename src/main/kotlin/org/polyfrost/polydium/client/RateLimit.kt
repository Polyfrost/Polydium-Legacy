package org.polyfrost.polydium.client

import kotlin.math.max

class RateLimit {
    private var last = System.nanoTime() - 1_000_000_000L

    fun due(rate: Int, max: Int): Boolean {
        if (rate >= max) return true
        val now = System.nanoTime()
        val interval = 1_000_000_000L / max(1, rate)
        val elapsed = now - last
        if (elapsed < interval) return false
        // Keeping the leftover time stops rates between tick multiples from rounding down to every other tick.
        last = if (elapsed < 2 * interval) last + interval else now
        return true
    }
}
