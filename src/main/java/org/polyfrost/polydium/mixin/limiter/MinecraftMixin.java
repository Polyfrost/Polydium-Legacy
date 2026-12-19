package org.polyfrost.polydium.mixin.limiter;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.PreciseFrameLimiter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @WrapWithCondition(method = "runGame", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/Display;sync(I)V", remap = false))
    private boolean polydium$preciseSync(int fps) {
        PreciseFrameLimiter.limit(fps);
        return false;
    }
}
