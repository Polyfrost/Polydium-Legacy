package org.polyfrost.polydium.mixin.toggle;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.polyfrost.polydium.PolydiumConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Ported from awruff's FPS mod with permission
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "renderNameTag(Lnet/minecraft/world/entity/LivingEntity;DDD)V", at = @At("HEAD"), cancellable = true)
    private void polydium$hideNameTags(CallbackInfo ci) {
        if (!PolydiumConfig.INSTANCE.renderNameTags) ci.cancel();
    }
}
