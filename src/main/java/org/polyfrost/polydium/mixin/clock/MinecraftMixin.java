package org.polyfrost.polydium.mixin.clock;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.FrameClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Ported from awruff's FPS mod with permission
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "runGame", at = @At("HEAD"))
    private void polydium$readClock(CallbackInfo ci) {
        FrameClock.millis = Minecraft.getTime();
    }

    @WrapOperation(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getTime()J"))
    private long polydium$shareMillis(Operation<Long> original) {
        return FrameClock.millis;
    }
}
