package org.polyfrost.polydium.client

import org.apache.logging.log4j.LogManager
import kotlin.math.max
import kotlin.math.min

internal object AutoDisable {
    const val PASS = 0
    const val BLIT = 1
    const val HUD = 2
    const val DRAW = 3
    const val LIVE = 4

    private val LOGGER = LogManager.getLogger("Polydium")
    private const val WINDOW_NANOS = 1_000_000_000L
    private const val MAX_FRAME_GAP_NANOS = 250_000_000L
    private const val MIN_CYCLES = 5
    private const val AGREEING_WINDOWS = 3
    private const val MARGIN_NANOS = 20_000L
    private const val MAX_INVALID_GPU_WINDOWS = 10

    private const val WRITING = -1L
    private const val ABANDONED = -2L
    private const val SLOTS = GpuTimer.PAIRS
    private val slotKind = IntArray(SLOTS)
    private val slotEpoch = IntArray(SLOTS)
    private val slotCpu = LongArray(SLOTS)
    private val slotWritten = IntArray(SLOTS)
    private var head = 0
    private var tail = 0

    private val spanStart = LongArray(5)
    private val spanSlot = IntArray(5)
    private val spanActive = BooleanArray(5)

    private val cost = LongArray(5)
    private var epoch = 0
    private var windowStart = -1L
    private var windowEnd = -1L
    private var lastTick = 0L
    private var measuredNanos = 0L
    private var paused = false
    private var frames = 0
    private var cycles = 0
    private var votes = 0
    private var windowDirty = false
    private var invalidGpu = false
    private var invalidGpuWindows = 0
    private var warmingUp = false

    private var suppressed = false
    private var overhead = 0.0
    private var blitCost = 0.0

    @JvmStatic
    fun suppressed(): Boolean = suppressed

    @JvmStatic
    fun reset() {
        for (kind in spanActive.indices) {
            abandon(kind)
            spanActive[kind] = false
        }
        windowStart = -1
        epoch++
        votes = 0
        suppressed = false
    }

    @JvmStatic
    fun begin(kind: Int): Boolean {
        if (paused || windowStart < 0 || windowEnd >= 0 ||
            (if (kind == LIVE) suppressed && !spanActive[HUD] else suppressed != (kind == HUD))
        ) {
            return false
        }
        abandon(kind)
        var slot = allocateSlot()
        if (slot >= 0 && !GpuTimer.write(slot * 2)) {
            slotCpu[slot] = ABANDONED
            slot = -1
        }
        if (slot >= 0) {
            slotWritten[slot] = 1
        }
        spanActive[kind] = true
        spanSlot[kind] = slot
        spanStart[kind] = System.nanoTime()
        return true
    }

    @JvmStatic
    fun end(kind: Int) {
        if (!spanActive[kind]) return
        val slot = spanSlot[kind]
        val gpuWritten = slot >= 0 && GpuTimer.write(slot * 2 + 1)
        val cpu = System.nanoTime() - spanStart[kind]
        spanActive[kind] = false
        if (gpuWritten) {
            slotWritten[slot] = 2
            slotKind[slot] = kind
            slotEpoch[slot] = epoch
            slotCpu[slot] = cpu
            return
        }
        if (slot >= 0) {
            slotCpu[slot] = ABANDONED
        }
        if (GpuTimer.supported()) {
            windowDirty = true
            invalidGpu = true
        }
        cost[kind] += cpu
    }

    @JvmStatic
    fun onCycle() {
        if (!paused && windowEnd < 0) {
            cycles++
        }
    }

    @JvmStatic
    fun tick(enabled: Boolean, measurable: Boolean, hudFps: Int) {
        if (!enabled) {
            if (suppressed) {
                reset()
            }
            windowStart = -1
            votes = 0
            return
        }
        val now = System.nanoTime()
        val gap = now - lastTick
        lastTick = now
        val lastFrameMeasured = !paused
        paused = !measurable
        if (windowStart < 0) {
            if (paused) {
                return
            }
            startWindow(now)
            epoch++
            warmingUp = true
            return
        }
        if (windowEnd < 0) {
            if (lastFrameMeasured) {
                frames++
                measuredNanos += gap
                if (gap > MAX_FRAME_GAP_NANOS) {
                    windowDirty = true
                }
            }
            if (paused || measuredNanos < max(WINDOW_NANOS, MIN_CYCLES * 1_000_000_000L / hudFps)) {
                return
            }
            windowEnd = now
        }
        poll()
        if (tail != head) {
            if (now - windowEnd < WINDOW_NANOS) {
                return
            }
            epoch++
            windowDirty = true
            invalidGpu = true
        }
        if (!invalidGpu) {
            invalidGpuWindows = 0
        }
        if (invalidGpu && ++invalidGpuWindows == MAX_INVALID_GPU_WINDOWS) {
            LOGGER.warn("GPU timer keeps returning invalid or late samples, measuring HUD cost on the CPU only")
            GpuTimer.disable()
            tail = head
            switchMode(false)
        } else {
            evaluate(measuredNanos, hudFps)
        }
        startWindow(now)
    }

    @JvmStatic
    private fun abandon(kind: Int) {
        if (spanActive[kind] && spanSlot[kind] >= 0) {
            slotCpu[spanSlot[kind]] = ABANDONED
        }
    }

    @JvmStatic
    private fun allocateSlot(): Int {
        if (!GpuTimer.supported()) {
            return -1
        }
        if ((head + 1) % SLOTS == tail) {
            poll()
            if ((head + 1) % SLOTS == tail) {
                return -1
            }
        }
        val slot = head
        head = (head + 1) % SLOTS
        slotCpu[slot] = WRITING
        slotWritten[slot] = 0
        return slot
    }

    @JvmStatic
    private fun poll() {
        while (tail != head) {
            val cpu = slotCpu[tail]
            if (cpu == WRITING) {
                return
            }
            if (cpu == ABANDONED) {
                val written = slotWritten[tail]
                if (written > 0 && !GpuTimer.available(tail * 2 + written - 1)) {
                    return
                }
                tail = (tail + 1) % SLOTS
                continue
            }
            val limit = if (head > tail) head else SLOTS
            var run = 1
            while (tail + run < limit && slotCpu[tail + run] >= 0) {
                run++
            }
            val ready = GpuTimer.read(tail, run)
            for (slot in tail until tail + ready) {
                if (slotEpoch[slot] == epoch) {
                    val gpu = GpuTimer.elapsed(slot)
                    if (gpu < 0) {
                        windowDirty = true
                        invalidGpu = true
                    }
                    cost[slotKind[slot]] += max(slotCpu[slot], gpu)
                }
            }
            tail = (tail + ready) % SLOTS
            if (ready < run) {
                return
            }
        }
    }

    @JvmStatic
    private fun startWindow(now: Long) {
        windowStart = now
        windowEnd = -1
        frames = 0
        measuredNanos = 0
        cycles = 0
        windowDirty = false
        invalidGpu = false
        cost[PASS] = 0
        cost[BLIT] = 0
        cost[HUD] = 0
        cost[DRAW] = 0
        cost[LIVE] = 0
    }

    @JvmStatic
    private fun evaluate(elapsedNanos: Long, hudFps: Int) {
        if (warmingUp) {
            warmingUp = false
            return
        }
        if (frames == 0 || windowDirty) return
        if (!suppressed) {
            if (cycles < MIN_CYCLES) {
                votes = 0
                return
            }
            val draw = cost[DRAW] / cycles.toDouble()
            val cycleCost = cost[PASS] / cycles.toDouble()
            val cycleRatio = cycles / frames.toDouble()
            overhead = max(0.0, cycleCost - draw)
            blitCost = cost[BLIT] / frames.toDouble()
            val cached = cycleCost * cycleRatio + blitCost
            if (vote(draw - cached < -MARGIN_NANOS)) {
                LOGGER.info(
                    "Disabling HUD caching: HUD costs {} us per frame without it, {} us with it",
                    micros(draw),
                    micros(cached),
                )
                switchMode(true)
            }
        } else if (GpuTimer.supported()) {
            val hud = max(0.0, (cost[HUD] - cost[LIVE]) / frames.toDouble())
            val cycleRatio = min(1.0, hudFps * (elapsedNanos / 1e9) / frames)
            val cached = (hud + overhead) * cycleRatio + blitCost
            if (vote(hud - cached > MARGIN_NANOS)) {
                LOGGER.info(
                    "Enabling HUD caching: HUD costs {} us per frame without it, about {} us with it",
                    micros(hud),
                    micros(cached),
                )
                switchMode(false)
            }
        }
    }

    @JvmStatic
    private fun vote(wantsSwitch: Boolean): Boolean {
        votes = if (wantsSwitch) votes + 1 else 0
        return votes >= AGREEING_WINDOWS
    }

    @JvmStatic
    private fun switchMode(suppress: Boolean) {
        votes = 0
        epoch++
        warmingUp = true
        suppressed = suppress
    }

    @JvmStatic
    private fun micros(nanos: Double): Long = Math.round(nanos / 1000)
}
