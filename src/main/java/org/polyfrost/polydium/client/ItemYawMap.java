package org.polyfrost.polydium.client;

import java.util.LinkedHashMap;
import java.util.Map;

/** Keeps the angles of the items drawn most recently. */
public final class ItemYawMap extends LinkedHashMap<Object, Object> {
    private static final int MAX_ITEMS = 4096;

    public ItemYawMap() {
        super(16, 0.75F, true);
    }

    @Override
    protected boolean removeEldestEntry(Map.Entry<Object, Object> eldest) {
        return this.size() > MAX_ITEMS;
    }
}
