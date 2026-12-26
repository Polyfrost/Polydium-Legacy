package org.polyfrost.polydium.mixin.particle;

import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.material.Material;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.util.Mth;
import net.minecraft.world.gen.WorldGeneratorType;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.ParticleCollisions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Shadow
    protected boolean inCobweb;

    @Unique
    private ParticleCollisions.@Nullable Memo polydium$memo;

    @Shadow
    protected abstract void checkBlockCollisions();

    // world generator types are singletons
    @SuppressWarnings("ReferenceEquality")
    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void polydium$moveParticle(double dx, double dy, double dz, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof Particle && !self.noClip && self.world.getGeneratorType() != WorldGeneratorType.DEBUG_ALL_BLOCK_STATES) {
            this.polydium$collide(self, dx, dy, dz);
            ci.cancel();
        }
    }

    // apart from the injector so that stays small enough to inline, which removes its CallbackInfo
    @Unique
    private void polydium$collide(Entity self, double dx, double dy, double dz) {
        ParticleCollisions.Memo memo = this.polydium$memo;
        if (memo == null) {
            memo = new ParticleCollisions.Memo();
            this.polydium$memo = memo;
        }

        if (this.inCobweb) {
            this.inCobweb = false;
            dx *= 0.25;
            dy *= 0.05;
            dz *= 0.25;
            self.velocityX = 0.0;
            self.velocityY = 0.0;
            self.velocityZ = 0.0;
        }

        double wantX = dx, wantY = dy, wantZ = dz;
        AABB shape = self.getBoundingBox();
        List<AABB> boxes = ParticleCollisions.collect(self.world, self, shape.expanded(dx, dy, dz), memo);
        if (boxes == null) {
            shape = shape.moved(dx, dy, dz);
        } else {
            for (AABB box : boxes) dy = box.intersectY(shape, dy);
            shape = shape.moved(0.0, dy, 0.0);
            for (AABB box : boxes) dx = box.intersectX(shape, dx);
            shape = shape.moved(dx, 0.0, 0.0);
            for (AABB box : boxes) dz = box.intersectZ(shape, dz);
            shape = shape.moved(0.0, 0.0, dz);
        }
        self.setShape(shape);
        self.x = (shape.minX + shape.maxX) / 2.0;
        self.y = shape.minY;
        self.z = (shape.minZ + shape.maxZ) / 2.0;

        self.collidingHorizontally = wantX != dx || wantZ != dz;
        self.collidingVertically = wantY != dy;
        self.onGround = self.collidingVertically && wantY < 0.0;
        self.colliding = self.collidingHorizontally || self.collidingVertically;
        if (wantX != dx) self.velocityX = 0.0;
        if (wantZ != dz) self.velocityZ = 0.0;
        if (wantY != dy) {
            polydium$landingBlock(self).beforeCollision(self.world, self);
        }
        this.checkBlockCollisions();
    }

    // materials are singletons
    @SuppressWarnings("ReferenceEquality")
    @Unique
    private static Block polydium$landingBlock(Entity self) {
        BlockPos pos = new BlockPos(Mth.floor(self.x), Mth.floor(self.y - 0.2F), Mth.floor(self.z));
        Block block = self.world.getBlockState(pos).getBlock();
        if (block.getMaterial() == Material.AIR) {
            Block below = self.world.getBlockState(pos.below()).getBlock();
            if (below instanceof FenceBlock || below instanceof WallBlock || below instanceof FenceGateBlock) {
                return below;
            }
        }
        return block;
    }
}
