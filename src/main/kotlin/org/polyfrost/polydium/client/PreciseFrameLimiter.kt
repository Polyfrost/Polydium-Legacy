package org.polyfrost.polydium.client

import java.util.concurrent.locks.LockSupport

object PreciseFrameLimiter {
    private const val SPIN_NANOS = 500_000L
    private var lastFrame = System.nanoTime()

    @JvmStatic
    fun limit(fps: Int): Boolean {
        if (fps <= 0) return false
        val due = due(lastFrame, System.nanoTime(), 1_000_000_000L / fps)
        var waited = false
        while (true) {
            val remaining = due - System.nanoTime()
            if (remaining <= 0L) break
            waited = true
            if (remaining > SPIN_NANOS) {
                LockSupport.parkNanos(remaining - SPIN_NANOS)
            } else {
                Thread.onSpinWait()
            }
        }
        lastFrame = due
        return waited
    }

    @JvmStatic
    private fun due(last: Long, now: Long, interval: Long): Long {
        val due = last + interval
        return if (now - due > interval) now else due
    }

    @JvmStatic
    fun main(args: Array<String>) {
        check(due(0L, 400L, 1000L) == 1000L) { "early frame waits for the schedule" }
        check(due(0L, 1500L, 1000L) == 1000L) { "late frame does not wait and keeps the schedule" }
        check(due(0L, 2000L, 1000L) == 1000L) { "exactly one interval behind keeps the schedule" }
        check(due(0L, 2001L, 1000L) == 2001L) { "more than one interval behind restarts" }
    }
}
