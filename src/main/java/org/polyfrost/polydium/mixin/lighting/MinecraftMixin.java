package org.polyfrost.polydium.mixin.lighting;

import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.LightingState;
import org.polyfrost.polydium.client.RateLimit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Unique
    private final RateLimit polydium$lightingLimit = new RateLimit();

    @Inject(method = "runGame", at = @At("HEAD"))
    private void polydium$resendLights(CallbackInfo ci) {
        if (this.polydium$lightingLimit.due(PolydiumConfig.INSTANCE.lightingRate, PolydiumConfig.LIGHTING_RATE_MAX)) LightingState.lightsSent = false;
    }
}
