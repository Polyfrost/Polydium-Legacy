package org.polyfrost.polydium.mixin.limiter;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.Display;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.PreciseFrameLimiter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow
    protected abstract void updateWindow();

    // Legacy LWJGL3 has no Display.processMessages.
    @Unique
    private static boolean polydium$canPoll = true;

    @WrapOperation(method = "runGame", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/Display;sync(I)V", remap = false))
    private void polydium$preciseSync(int fps, Operation<Void> original) {
        // The game polls input before this wait, so without a second poll the next frame uses input as old as the wait.
        if (PreciseFrameLimiter.limit(fps) && PolydiumConfig.INSTANCE.lateInputPolling && polydium$canPoll) {
            try {
                Display.processMessages();
            } catch (NoSuchMethodError e) {
                polydium$canPoll = false;
                return;
            }
            this.updateWindow();
        }
    }
}
