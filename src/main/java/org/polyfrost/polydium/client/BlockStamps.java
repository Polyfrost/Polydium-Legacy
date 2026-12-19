package org.polyfrost.polydium.client;

import net.minecraft.world.phys.AABB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

public final class BlockStamps {
    private static long counter;
    public static long epoch;

    private BlockStamps() {
    }

    public static long next() {
        return ++counter;
    }

    public static long stamp(Level world, AABB box) {
        return stamp(world, Mth.floor(box.minX - 1.0) >> 4, Mth.floor(box.minZ - 1.0) >> 4,
                Mth.floor(box.maxX + 1.0) >> 4, Mth.floor(box.maxZ + 1.0) >> 4);
    }

    public static long stamp(Level world, int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
        long max = 0;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                max = Math.max(max, world.getChunkAt(cx, cz).polydium$stamp());
            }
        }
        return max;
    }

    public interface Stamped {
        default long polydium$stamp() {
            throw new UnsupportedOperationException();
        }
    }
}
