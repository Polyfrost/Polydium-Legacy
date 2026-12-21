package org.polyfrost.polydium.client;

public final class RateLimit {
    private long last = System.nanoTime() - 1_000_000_000L;

    public boolean due(int rate, int max) {
        if (rate >= max) return true;
        long now = System.nanoTime();
        long interval = 1_000_000_000L / Math.max(1, rate);
        long elapsed = now - last;
        if (elapsed < interval) return false;
        // Keeping the leftover time stops rates between tick multiples from rounding down to every other tick.
        last = elapsed < 2 * interval ? last + interval : now;
        return true;
    }
}
