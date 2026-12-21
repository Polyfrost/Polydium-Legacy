package org.polyfrost.polydium.mixin.gldedupe;

import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.GlCallDedupe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "runGame", at = @At("HEAD"))
    private void polydium$forgetViewport(CallbackInfo ci) {
        GlCallDedupe.forgetViewport();
    }
}
