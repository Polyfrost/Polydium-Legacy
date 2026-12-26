package org.polyfrost.polydium.client

import org.apache.logging.log4j.LogManager
import org.lwjgl.BufferUtils
import org.lwjgl.opengl.GL15
import org.lwjgl.opengl.GL33
import org.lwjgl.opengl.GLContext

internal object GpuTimer {
    const val PAIRS = 128
    private val LOGGER = LogManager.getLogger("Polydium")
    private const val MAX_ELAPSED_NANOS = 250_000_000L
    private val queries = IntArray(PAIRS * 2)
    private val elapsed = LongArray(PAIRS)
    private var initialized = false
    private var supported = false
    private var warned = false
    private var warnedInvalid = false
    private var counterMask = -1L

    @JvmStatic
    fun supported(): Boolean {
        if (!initialized) {
            initialized = true
            try {
                val caps = GLContext.getCapabilities()
                if (!caps.OpenGL33 && !caps.GL_ARB_timer_query) {
                    LOGGER.info("GPU timestamps are not supported, measuring HUD cost on the CPU only")
                    return false
                }
                val bits = GL15.glGetQueryi(GL33.GL_TIMESTAMP, GL15.GL_QUERY_COUNTER_BITS)
                if (bits <= 0) {
                    LOGGER.info("GPU timestamp counter has no bits, measuring HUD cost on the CPU only")
                    return false
                }
                if (bits < 64) {
                    counterMask = (1L shl bits) - 1
                }
                val ids = BufferUtils.createIntBuffer(queries.size)
                GL15.glGenQueries(ids)
                ids.get(queries)
                supported = true
            } catch (e: RuntimeException) {
                LOGGER.warn("GPU timestamps are unavailable, measuring HUD cost on the CPU only", e)
            }
        }
        return supported
    }

    @JvmStatic
    fun write(index: Int): Boolean {
        try {
            GL33.glQueryCounter(queries[index], GL33.GL_TIMESTAMP)
            return true
        } catch (e: RuntimeException) {
            if (!warned) {
                warned = true
                LOGGER.warn("Failed to write GPU timestamp, measuring CPU time only for that span", e)
            }
            return false
        }
    }

    @JvmStatic
    fun read(firstPair: Int, count: Int): Int {
        for (i in 0 until count) {
            val pair = firstPair + i
            if (GL15.glGetQueryObjecti(queries[pair * 2 + 1], GL15.GL_QUERY_RESULT_AVAILABLE) == 0) {
                return i
            }
            store(
                pair,
                (
                    GL33.glGetQueryObjecti64(queries[pair * 2 + 1], GL15.GL_QUERY_RESULT) -
                        GL33.glGetQueryObjecti64(queries[pair * 2], GL15.GL_QUERY_RESULT)
                    ) and counterMask,
            )
        }
        return count
    }

    @JvmStatic
    fun available(index: Int): Boolean = GL15.glGetQueryObjecti(queries[index], GL15.GL_QUERY_RESULT_AVAILABLE) != 0

    @JvmStatic
    fun elapsed(pair: Int): Long = elapsed[pair]

    @JvmStatic
    fun disable() {
        supported = false
    }

    @JvmStatic
    private fun store(pair: Int, nanos: Long) {
        if (nanos >= 0 && nanos <= MAX_ELAPSED_NANOS) {
            elapsed[pair] = nanos
            return
        }
        elapsed[pair] = -1
        if (!warnedInvalid) {
            warnedInvalid = true
            LOGGER.warn("GPU timer returned {} ns for one span, ignoring invalid GPU samples", nanos)
        }
    }
}
