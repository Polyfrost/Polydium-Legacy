package org.polyfrost.polydium.client

object TickCulling {
    @JvmField
    var frame = 0
}

interface RenderedEntity {
    fun `polydium$wasRendered`(): Boolean = throw UnsupportedOperationException()

    fun `polydium$markRendered`(): Unit = throw UnsupportedOperationException()
}
