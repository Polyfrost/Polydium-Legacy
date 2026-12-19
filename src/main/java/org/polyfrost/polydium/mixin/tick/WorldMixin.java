package org.polyfrost.polydium.mixin.tick;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.entity.living.mob.monster.CreeperEntity;
import net.minecraft.entity.living.mob.monster.boss.Boss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.polyfrost.polydium.client.TickCulling;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Level.class)
public abstract class WorldMixin {
    @Unique
    private static final double ALWAYS_TICK_DISTANCE_SQ = 6.0 * 6.0;

    @Shadow
    @Final
    public boolean isClient;

    @WrapOperation(method = "tickEntity(Lnet/minecraft/world/entity/Entity;Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;tick()V"))
    private void polydium$inline$skipCulledTick(Entity entity, Operation<Void> original) {
        if (this.isClient && entity instanceof LivingEntity living && polydium$canSkip(living)) {
            polydium$culledTick(living);
        } else {
            original.call(entity);
        }
    }

    // the camera entity is compared by instance
    @SuppressWarnings("ReferenceEquality")
    @Unique
    private static boolean polydium$canSkip(LivingEntity entity) {
        if (entity.polydium$wasRendered() || entity.rider != null || entity.vehicle != null
                || entity instanceof Boss || entity instanceof Player || entity instanceof CreeperEntity || entity.getHealth() <= 0.0F) {
            return false;
        }
        Entity camera = Minecraft.getInstance().getCameraEntity();
        return camera != null && entity != camera && entity.squaredDistanceTo(camera) >= ALWAYS_TICK_DISTANCE_SQ;
    }

    @Unique
    private static void polydium$culledTick(LivingEntity entity) {
        entity.lastWalkDistance = entity.walkDistance;
        entity.lastX = entity.x;
        entity.lastY = entity.y;
        entity.lastZ = entity.z;
        entity.lastAttackAnimationProgress = entity.attackAnimationProgress;
        entity.lastTilt = entity.tilt;
        entity.lastWalkAnimationSpeed = entity.walkAnimationSpeed;
        entity.lastTotalWalkDistance = entity.totalWalkDistance;
        entity.lastBodyYaw = entity.bodyYaw;
        entity.lastHeadYaw = entity.headYaw;
        if (entity.hurtTime > 0) {
            entity.hurtTime--;
        }
        if (entity.lerpSteps > 0) {
            double x = entity.x + (entity.lerpX - entity.x) / entity.lerpSteps;
            double y = entity.y + (entity.lerpY - entity.y) / entity.lerpSteps;
            double z = entity.z + (entity.lerpZ - entity.z) / entity.lerpSteps;
            entity.yRot = (float) (entity.yRot + Mth.wrapDegrees(entity.lerpYaw - entity.yRot) / entity.lerpSteps) % 360.0F;
            entity.xRot = (float) (entity.xRot + (entity.lerpPitch - entity.xRot) / entity.lerpSteps) % 360.0F;
            entity.lerpSteps--;
            entity.setPosition(x, y, z);
        }
    }
}
