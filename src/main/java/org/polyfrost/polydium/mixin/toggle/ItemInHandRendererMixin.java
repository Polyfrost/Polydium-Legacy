package org.polyfrost.polydium.mixin.toggle;

import net.minecraft.client.render.ItemInHandRenderer;
import org.polyfrost.polydium.PolydiumConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Shader pipelines call this directly; the fire, water and suffocation overlays are a separate method.
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Inject(method = "renderInFirstPerson", at = @At("HEAD"), cancellable = true)
    private void polydium$hideHand(float tickDelta, CallbackInfo ci) {
        if (!PolydiumConfig.INSTANCE.renderHand) ci.cancel();
    }
}
