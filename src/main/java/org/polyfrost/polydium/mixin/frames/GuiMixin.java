package org.polyfrost.polydium.mixin.frames;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.ShownFrames;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Ported from awruff's FPS mod with permission
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "render", at = @At("TAIL"))
    private void polydium$fpsCounter(float tickDelta, CallbackInfo ci) {
        if (PolydiumConfig.INSTANCE.fpsCounter && !this.minecraft.options.debugEnabled) {
            this.minecraft.font.drawWithShadow(Minecraft.getCurrentFps() + " fps", 2.0F, 2.0F, 0xFFFFFF);
        }
    }

    @WrapOperation(method = "renderStatusBars", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getTime()J"))
    private long polydium$shareMillis(Operation<Long> original) {
        return PolydiumConfig.INSTANCE.shareClock ? ShownFrames.millis : original.call();
    }
}
