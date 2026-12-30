package org.polyfrost.polydium.client

// Ported from awruff's FPS mod with permission
object SentState {
    // Bumped when TextureUtil changes a filter behind AbstractTexture's back.
    @JvmField
    var filterGeneration = 0

    private var known = false
    private var x = 0
    private var y = 0
    private var width = 0
    private var height = 0

    @JvmStatic
    fun forgetViewport() {
        known = false
    }

    @JvmStatic
    fun viewportChanged(x: Int, y: Int, width: Int, height: Int): Boolean {
        if (known && x == this.x && y == this.y && width == this.width && height == this.height) return false
        known = true
        this.x = x
        this.y = y
        this.width = width
        this.height = height
        return true
    }
}
