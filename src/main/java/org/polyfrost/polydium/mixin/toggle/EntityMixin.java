package org.polyfrost.polydium.mixin.toggle;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.living.mob.monster.boss.Boss;
import net.minecraft.world.entity.Entity;
import org.polyfrost.polydium.PolydiumConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class EntityMixin {
    // Subclasses override shouldRenderAtSqrDistance, so the limit goes on the call instead of in the method.
    // Boss renderers feed the boss bar, so a hidden boss would lose its bar.
    @WrapOperation(method = "shouldRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;shouldRenderAtSqrDistance(D)Z"))
    private boolean polydium$inline$limitDistance(Entity entity, double distanceSq, Operation<Boolean> original) {
        int limit = PolydiumConfig.INSTANCE.entityDistance;
        return (limit >= PolydiumConfig.ENTITY_DISTANCE_MAX || distanceSq < limit * limit || entity instanceof Boss) && original.call(entity, distanceSq);
    }
}
