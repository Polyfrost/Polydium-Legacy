package org.polyfrost.polydium.client;

public final class RateLimit {
    private long last = System.nanoTime() - 1_000_000_000L;

    public boolean due(int rate, int max) {
        if (rate >= max) return true;
        long now = System.nanoTime();
        if (now - last < 1_000_000_000L / Math.max(1, rate)) return false;
        last = now;
        return true;
    }
}
