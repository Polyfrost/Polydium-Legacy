package org.polyfrost.polydium.mixin.toggle;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.polyfrost.polydium.PolydiumConfig;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    // Only the world uses this overload; the player in the inventory goes through the one with coordinates.
    @WrapMethod(method = "render(Lnet/minecraft/world/entity/Entity;FZ)Z")
    private boolean polydium$inline$hideEntities(Entity entity, float tickDelta, boolean skipHitbox, Operation<Boolean> original) {
        return PolydiumConfig.INSTANCE.renderEntities && original.call(entity, tickDelta, skipHitbox);
    }

    @WrapMethod(method = "renderNameTag")
    private void polydium$inline$hideNameTags(Entity entity, float tickDelta, Operation<Void> original) {
        if (PolydiumConfig.INSTANCE.renderEntities) original.call(entity, tickDelta);
    }
}
