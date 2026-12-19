package org.polyfrost.polydium.client;

public final class TickCulling {
    public static int frame;

    private TickCulling() {
    }

    public interface Rendered {
        default boolean polydium$wasRendered() {
            throw new UnsupportedOperationException();
        }

        default void polydium$markRendered() {
            throw new UnsupportedOperationException();
        }
    }
}
