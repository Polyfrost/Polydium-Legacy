package org.polyfrost.polydium.client;

/** Counts tab list packets, so cached {@code PlayerInfo} lookups know when to look again. */
public final class PlayerListRevision {
    public static int current;

    private PlayerListRevision() {
    }
}
