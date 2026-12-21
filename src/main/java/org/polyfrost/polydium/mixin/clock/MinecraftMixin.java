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
        FrameClock.nanos = System.nanoTime();
        FrameClock.millis = Minecraft.getTime();
    }

    // The calls in between measure how long ticks and rendering take for the profiler chart, so they need the real time.
    @WrapOperation(method = "runGame", at = {
            @At(value = "INVOKE", target = "Ljava/lang/System;nanoTime()J", ordinal = 0, remap = false),
            @At(value = "INVOKE", target = "Ljava/lang/System;nanoTime()J", ordinal = 4, remap = false)
    }, require = 2)
    private long polydium$shareNanos(Operation<Long> original) {
        return FrameClock.nanos;
    }

    @WrapOperation(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getTime()J"))
    private long polydium$shareMillis(Operation<Long> original) {
        return FrameClock.millis;
    }
}
