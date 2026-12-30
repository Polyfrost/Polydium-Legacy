package org.polyfrost.polydium.mixin.toggle;

import net.minecraft.client.renderer.entity.EntityRenderer;
import org.polyfrost.polydium.PolydiumConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Ported from awruff's FPS mod with permission
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "renderNameTag(Lnet/minecraft/world/entity/Entity;Ljava/lang/String;DDDI)V", at = @At("HEAD"), cancellable = true)
    private void polydium$hideNameTags(CallbackInfo ci) {
        if (!PolydiumConfig.INSTANCE.renderNameTags) ci.cancel();
    }
}
