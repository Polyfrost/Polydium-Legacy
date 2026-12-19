package org.polyfrost.polydium.mixin.lighting;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Ported from awruff's FPS mod with permission
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    // Uploading a texture resets its filter.
    @Unique
    private boolean polydium$lightMapUploaded = true;

    @Inject(method = "updateLightMap", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/DynamicTexture;upload()V"))
    private void polydium$lightMapUploaded(float tickDelta, CallbackInfo ci) {
        this.polydium$lightMapUploaded = true;
    }

    @WrapWithCondition(method = "enableLightMap", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glTexParameteri(III)V", remap = false))
    private boolean polydium$lightMapFilterOnce(int target, int parameter, int value) {
        return this.polydium$lightMapUploaded;
    }

    @Inject(method = "enableLightMap", at = @At("TAIL"))
    private void polydium$lightMapFilterSent(CallbackInfo ci) {
        this.polydium$lightMapUploaded = false;
    }
}
