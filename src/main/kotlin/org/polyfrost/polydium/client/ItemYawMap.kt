package org.polyfrost.polydium.client

private const val MAX_ITEMS = 4096

/**
 * Keeps the angles of the items drawn most recently.
 */
class ItemYawMap : LinkedHashMap<Any?, Any?>(16, 0.75F, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Any?, Any?>?): Boolean = size > MAX_ITEMS
}
