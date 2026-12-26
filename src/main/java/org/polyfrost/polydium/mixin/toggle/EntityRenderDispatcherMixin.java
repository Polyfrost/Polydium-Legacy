package org.polyfrost.polydium.mixin.toggle;

import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.polyfrost.polydium.PolydiumConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    // Only the world uses this overload; the player in the inventory goes through the one with coordinates.
    @Inject(method = "render(Lnet/minecraft/world/entity/Entity;FZ)Z", at = @At("HEAD"), cancellable = true)
    private void polydium$hideEntities(Entity entity, float tickDelta, boolean skipHitbox, CallbackInfoReturnable<Boolean> cir) {
        if (!PolydiumConfig.INSTANCE.renderEntities) cir.setReturnValue(false);
    }

    @Inject(method = "renderNameTag", at = @At("HEAD"), cancellable = true)
    private void polydium$hideNameTags(Entity entity, float tickDelta, CallbackInfo ci) {
        if (!PolydiumConfig.INSTANCE.renderEntities) ci.cancel();
    }
}
