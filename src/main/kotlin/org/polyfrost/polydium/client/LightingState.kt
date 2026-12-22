package org.polyfrost.polydium.client

object LightingState {
    // The constant light colors are sent once per frame instead of once per call, so a mod changing them with raw GL
    // can only affect the frame it does so in.
    @JvmField
    var lightsSent = false
}
