package org.polyfrost.polydium.client

import net.minecraft.util.Mth
import net.minecraft.world.level.Level
import net.minecraft.world.phys.AABB
import kotlin.math.max

object BlockStamps {
    private var counter = 0L

    @JvmField
    var epoch = 0L

    @JvmStatic
    fun next(): Long = ++counter

    @JvmStatic
    fun stamp(world: Level, box: AABB): Long = stamp(
        world,
        Mth.floor(box.minX - 1.0) shr 4,
        Mth.floor(box.minZ - 1.0) shr 4,
        Mth.floor(box.maxX + 1.0) shr 4,
        Mth.floor(box.maxZ + 1.0) shr 4,
    )

    @JvmStatic
    fun stamp(world: Level, minChunkX: Int, minChunkZ: Int, maxChunkX: Int, maxChunkZ: Int): Long {
        var max = 0L
        for (cx in minChunkX..maxChunkX) {
            for (cz in minChunkZ..maxChunkZ) {
                max = max(max, world.getChunkAt(cx, cz).`polydium$stamp`())
            }
        }
        return max
    }
}

interface StampedChunk {
    fun `polydium$stamp`(): Long = throw UnsupportedOperationException()
}
