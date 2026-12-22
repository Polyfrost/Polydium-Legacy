package org.polyfrost.polydium.client

import net.minecraft.block.FenceBlock
import net.minecraft.block.FenceGateBlock
import net.minecraft.block.MovingBlock
import net.minecraft.block.WallBlock
import net.minecraft.core.BlockPos
import net.minecraft.util.Mth
import net.minecraft.world.border.WorldBorder
import net.minecraft.world.entity.Entity
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.phys.AABB
import kotlin.math.max
import kotlin.math.min

object ParticleCollisions {
    @JvmStatic
    fun collect(world: Level, entity: Entity, swept: AABB, memo: Memo): List<AABB>? {
        val minX = Mth.floor(swept.minX)
        val maxX = Mth.floor(swept.maxX + 1.0)
        val minY = Mth.floor(swept.minY) - 1
        val maxY = Mth.floor(swept.maxY + 1.0)
        val minZ = Mth.floor(swept.minZ)
        val maxZ = Mth.floor(swept.maxZ + 1.0)

        val border = world.worldBorder
        val inside = world.isWithinBorder(border, entity)
        val borderStone = inside && !(
            minX + 1 > border.minX && maxX - 1 < border.maxX &&
                minZ + 1 > border.minZ && maxZ - 1 < border.maxZ
            )
        if (borderStone) {
            return slow(world, entity, swept, minX, minY, minZ, maxX, maxY, maxZ, border)
        }

        val minChunkX = minX shr 4
        val maxChunkX = (maxX - 1) shr 4
        val minChunkZ = minZ shr 4
        val maxChunkZ = (maxZ - 1) shr 4
        val stamp = BlockStamps.stamp(world, minChunkX, minChunkZ, maxChunkX, maxChunkZ)
        if (memo.matches(minX, minY, minZ, maxX, maxY, maxZ, stamp)) {
            return null
        }

        var candidates = false
        var boxes: MutableList<AABB>? = null
        val pos = BlockPos.MutableBlockPos()
        val fromY = max(minY, 0)
        val toY = min(maxY - 1, 255)
        for (cx in minChunkX..maxChunkX) {
            for (cz in minChunkZ..maxChunkZ) {
                if (!world.isChunkLoaded(pos.set(cx shl 4, 64, cz shl 4))) continue
                val chunk = world.getChunkAt(cx, cz)
                if (chunk.isEmpty) continue
                val sections = chunk.sections
                val x0 = max(minX, cx shl 4)
                val x1 = min(maxX - 1, (cx shl 4) + 15)
                val z0 = max(minZ, cz shl 4)
                val z1 = min(maxZ - 1, (cz shl 4) + 15)
                for (sy in (fromY shr 4)..(toY shr 4)) {
                    val section = sections[sy]
                    if (section == null || section.isEmpty) continue
                    val y0 = max(fromY, sy shl 4)
                    val y1 = min(toY, (sy shl 4) + 15)
                    for (y in y0..y1) {
                        for (z in z0..z1) {
                            for (x in x0..x1) {
                                val state = section.getBlockState(x and 15, y and 15, z and 15)
                                val block = state.block
                                if (block === Blocks.AIR || (y == minY && !reachesUp(block))) continue
                                candidates = true
                                if (boxes == null) boxes = ArrayList(4)
                                block.addCollisions(world, pos.set(x, y, z), state, swept, boxes, entity)
                            }
                        }
                    }
                }
            }
        }
        if (!candidates) {
            memo.remember(minX, minY, minZ, maxX, maxY, maxZ, stamp)
        }
        return if (boxes.isNullOrEmpty()) null else boxes
    }

    @JvmStatic
    private fun reachesUp(block: Block): Boolean =
        block is FenceBlock || block is WallBlock || block is FenceGateBlock || block is MovingBlock

    class Memo {
        private var stamp = -1L
        private var epoch = 0L
        private var minX = 0
        private var minY = 0
        private var minZ = 0
        private var maxX = 0
        private var maxY = 0
        private var maxZ = 0

        fun matches(minX: Int, minY: Int, minZ: Int, maxX: Int, maxY: Int, maxZ: Int, stamp: Long): Boolean =
            this.stamp == stamp && this.epoch == BlockStamps.epoch &&
                this.minX == minX && this.minY == minY && this.minZ == minZ &&
                this.maxX == maxX && this.maxY == maxY && this.maxZ == maxZ

        fun remember(minX: Int, minY: Int, minZ: Int, maxX: Int, maxY: Int, maxZ: Int, stamp: Long) {
            this.stamp = stamp
            this.epoch = BlockStamps.epoch
            this.minX = minX
            this.minY = minY
            this.minZ = minZ
            this.maxX = maxX
            this.maxY = maxY
            this.maxZ = maxZ
        }
    }

    @JvmStatic
    private fun slow(world: Level, entity: Entity, swept: AABB, minX: Int, minY: Int, minZ: Int, maxX: Int, maxY: Int, maxZ: Int, border: WorldBorder): List<AABB>? {
        val boxes = ArrayList<AABB>()
        val stone = Blocks.STONE.defaultState()
        val pos = BlockPos.MutableBlockPos()
        for (x in minX until maxX) {
            for (z in minZ until maxZ) {
                if (!world.isChunkLoaded(pos.set(x, 64, z))) continue
                for (y in minY until maxY) {
                    pos.set(x, y, z)
                    val state = if (border.contains(pos)) world.getBlockState(pos) else stone
                    state.block.addCollisions(world, pos, state, swept, boxes, entity)
                }
            }
        }
        return if (boxes.isEmpty()) null else boxes
    }
}
