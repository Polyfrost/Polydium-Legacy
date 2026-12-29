package org.polyfrost.polydium.mixin.frames;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ToastGui;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.Display;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.SentState;
import org.polyfrost.polydium.client.ShownFrames;
import org.polyfrost.polydium.vulkan.bridge.VulkanLauncher;
import org.polyfrost.polydium.vulkan.vk.Frames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Ported from awruff's FPS mod with permission
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow
    protected abstract void updateWindow();

    @Inject(method = "runGame", at = @At("HEAD"))
    private void polydium$startFrame(CallbackInfo ci) {
        ShownFrames.startFrame();
        SentState.forgetViewport();
    }

    @WrapWithCondition(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;updateDisplay()V"))
    private boolean polydium$decoupleDisplay(Minecraft minecraft) {
        if (ShownFrames.shown) return true;
        if (VulkanLauncher.active()) Frames.endHidden();
        if (ShownFrames.pollDue()) {
            Display.processMessages();
            this.updateWindow();
        }
        return false;
    }

    // Argentum takes the screenshot at the end of this frame, so the frame has to be drawn in full.
    @Inject(method = "handleGuiKeyBindings", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Screenshot;take(Ljava/io/File;IILcom/mojang/blaze3d/pipeline/RenderTarget;)Lnet/minecraft/network/chat/Component;"))
    private void polydium$showScreenshotFrame(CallbackInfo ci) {
        ShownFrames.shown = true;
    }

    @WrapWithCondition(method = "runGame", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/Display;sync(I)V", remap = false))
    private boolean polydium$uncapWhileDecoupled(int fps) {
        return !PolydiumConfig.INSTANCE.displayDecoupler;
    }

    @WrapWithCondition(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundManager;updateListener(Lnet/minecraft/world/entity/player/Player;F)V"))
    private boolean polydium$soundOnShownFrames(SoundManager soundManager, @Nullable Player player, float tickDelta) {
        return !ShownFrames.skips(PolydiumConfig.INSTANCE.soundOnShownFrames);
    }

    @WrapOperation(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isInWall()Z"))
    private boolean polydium$inWallOnShownFrames(LocalPlayer player, Operation<Boolean> original) {
        return !ShownFrames.skips(PolydiumConfig.INSTANCE.inWallOnShownFrames) && original.call(player);
    }

    @WrapWithCondition(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/ToastGui;render()V"))
    private boolean polydium$toastOnShownFrames(ToastGui toast) {
        return !ShownFrames.skips(PolydiumConfig.INSTANCE.toastOnShownFrames);
    }

    @WrapWithCondition(method = "runGame", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;draw(II)V"))
    private boolean polydium$blitOnShownFrames(RenderTarget target, int width, int height) {
        return !ShownFrames.skips(PolydiumConfig.INSTANCE.blitOnShownFrames);
    }

    @WrapWithCondition(method = "runGame", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;yield()V", remap = false))
    private boolean polydium$skipYield() {
        return !PolydiumConfig.INSTANCE.skipYield;
    }

    @WrapOperation(method = "runGame", at = @At(value = "INVOKE", target = "Ljava/lang/System;nanoTime()J", remap = false))
    private long polydium$shareNanos(Operation<Long> original) {
        return PolydiumConfig.INSTANCE.shareClock ? ShownFrames.nanos : original.call();
    }

    @WrapOperation(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getTime()J"))
    private long polydium$shareMillis(Operation<Long> original) {
        return PolydiumConfig.INSTANCE.shareClock ? ShownFrames.millis : original.call();
    }
}
