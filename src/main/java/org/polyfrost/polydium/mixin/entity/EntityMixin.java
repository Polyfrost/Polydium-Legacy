package org.polyfrost.polydium.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.block.material.Material;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.Level;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.polydium.client.BlockStamps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Unique
    private static final int LAVA = 1, WALL = 2, FIRE = 4, SUBMERGED = 8, NO_WATER = 16, NO_CONTACT = 32;

    @Shadow
    public Level world;

    @Shadow
    public boolean noClip;

    @Shadow
    protected boolean inWater;

    @Shadow
    public abstract AABB getBoundingBox();

    @Unique
    private double polydium$minX = Double.NaN, polydium$minY, polydium$minZ, polydium$maxX, polydium$maxY, polydium$maxZ;

    @Unique
    private long polydium$stamp, polydium$epoch;

    @Unique
    private int polydium$known, polydium$values;

    @Unique
    private boolean polydium$changed;

    @Unique
    private boolean polydium$cacheable() {
        return this.world != null && this.world.isClient && !((Object) this instanceof LocalPlayer);
    }

    @Unique
    private boolean polydium$validate() {
        if (!this.polydium$cacheable()) {
            return false;
        }
        AABB box = this.getBoundingBox();
        long stamp = BlockStamps.stamp(this.world, box);
        this.polydium$changed = box.minX != this.polydium$minX || box.minY != this.polydium$minY || box.minZ != this.polydium$minZ
                || box.maxX != this.polydium$maxX || box.maxY != this.polydium$maxY || box.maxZ != this.polydium$maxZ
                || stamp != this.polydium$stamp || BlockStamps.epoch != this.polydium$epoch;
        if (this.polydium$changed) {
            this.polydium$minX = box.minX;
            this.polydium$minY = box.minY;
            this.polydium$minZ = box.minZ;
            this.polydium$maxX = box.maxX;
            this.polydium$maxY = box.maxY;
            this.polydium$maxZ = box.maxZ;
            this.polydium$stamp = stamp;
            this.polydium$epoch = BlockStamps.epoch;
            this.polydium$known = 0;
        }
        return true;
    }

    // bit 0 marks a call that must not be cached
    @Unique
    private boolean polydium$hit(int bit) {
        return bit != 0 && this.polydium$validate() && (this.polydium$known & bit) != 0;
    }

    @Unique
    private boolean polydium$value(int bit) {
        return (this.polydium$values & bit) != 0;
    }

    @Unique
    private boolean polydium$store(int bit, boolean value) {
        if (this.polydium$cacheable()) {
            this.polydium$known |= bit;
            this.polydium$values = value ? this.polydium$values | bit : this.polydium$values & ~bit;
        }
        return value;
    }

    @AllowInjector.OriginalCall(reason = "Hot, stores the original's result, and no known mod hooks this method")
    @WrapMethod(method = "isInLava")
    private boolean polydium$inline$cacheLava(Operation<Boolean> original) {
        return this.polydium$hit(LAVA) ? this.polydium$value(LAVA) : this.polydium$store(LAVA, original.call());
    }

    @AllowInjector.OriginalCall(reason = "Hot, stores the original's result, and no known mod hooks this method")
    @WrapMethod(method = "isInWall")
    private boolean polydium$inline$cacheInWall(Operation<Boolean> original) {
        int bit = this.noClip || (Object) this instanceof Player ? 0 : WALL;
        return this.polydium$hit(bit) ? this.polydium$value(bit) : this.polydium$store(bit, original.call());
    }

    // materials are singletons
    @SuppressWarnings("ReferenceEquality")
    @AllowInjector.OriginalCall(reason = "Hot, stores the original's result, and no known mod hooks this method")
    @WrapMethod(method = "isSubmergedIn")
    private boolean polydium$inline$cacheSubmerged(Material liquid, Operation<Boolean> original) {
        int bit = liquid != Material.WATER || (Object) this instanceof Player ? 0 : SUBMERGED;
        return this.polydium$hit(bit) ? this.polydium$value(bit) : this.polydium$store(bit, original.call(liquid));
    }

    @WrapOperation(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;containsFireSource(Lnet/minecraft/world/phys/AABB;)Z"))
    private boolean polydium$inline$cacheFire(Level world, AABB bounds, Operation<Boolean> original) {
        return this.polydium$hit(FIRE) ? this.polydium$value(FIRE) : this.polydium$store(FIRE, original.call(world, bounds));
    }

    @AllowInjector.OriginalCall(reason = "Hot, stores the original's result, and no known mod hooks this method")
    @WrapMethod(method = "checkWaterCollisions")
    private boolean polydium$inline$cacheDry(Operation<Boolean> original) {
        if (this.polydium$hit(NO_WATER)) {
            this.inWater = false;
            return false;
        }
        boolean wet = original.call();
        if (!wet && this.polydium$cacheable()) {
            this.polydium$known |= NO_WATER;
        }
        return wet;
    }

    @AllowInjector.OriginalCall(reason = "Hot, stores the original's result, and no known mod hooks this method")
    @WrapMethod(method = "checkBlockCollisions")
    private void polydium$inline$cacheNoContact(Operation<Void> original) {
        if (this.polydium$hit(NO_CONTACT)) {
            return;
        }
        original.call();
        // the check costs as much as the call it saves, so it has to wait until the entity rests
        if (this.polydium$cacheable() && !this.polydium$changed && this.polydium$touchesOnlyAir()) {
            this.polydium$known |= NO_CONTACT;
        }
    }

    // blocks are singletons
    @SuppressWarnings("ReferenceEquality")
    @Unique
    private boolean polydium$touchesOnlyAir() {
        AABB box = this.getBoundingBox();
        BlockPos min = new BlockPos(box.minX + 0.001, box.minY + 0.001, box.minZ + 0.001);
        BlockPos max = new BlockPos(box.maxX - 0.001, box.maxY - 0.001, box.maxZ - 0.001);
        if (!this.world.isAreaLoaded(min, max)) {
            return true;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = min.getX(); x <= max.getX(); x++) {
            for (int y = min.getY(); y <= max.getY(); y++) {
                for (int z = min.getZ(); z <= max.getZ(); z++) {
                    if (this.world.getBlockState(pos.set(x, y, z)).getBlock() != Blocks.AIR) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
