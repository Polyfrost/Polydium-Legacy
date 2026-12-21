package org.polyfrost.polydium.mixin.lighting;

import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.LightingState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "runGame", at = @At("HEAD"))
    private void polydium$resendLights(CallbackInfo ci) {
        LightingState.lightsSent = false;
    }
}
