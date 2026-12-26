package org.polyfrost.polydium.client;

import java.io.IOException;

/** Argentum renderers that can build their shaders before the first frame that needs them. */
// Java while the renderer is in development
@SuppressWarnings("PreferKotlin")
public interface Preloaded {
    void polydium$preload() throws IOException;
}
