package org.polyfrost.polydium.mixin.vulkan;

import net.minecraft.client.Minecraft;
import net.minecraft.util.crash.CrashReport;
import org.polyfrost.polydium.client.VulkanPrompt;
import org.polyfrost.polydium.early.EarlyVulkan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "runGame", at = @At("TAIL"))
    private void polydium$graphicsApiNotices(CallbackInfo ci) {
        VulkanPrompt.frameDone((Minecraft) (Object) this);
    }

    @Inject(method = "gameCrashed", at = @At("HEAD"))
    private void polydium$keepVulkanOnJavaCrash(CrashReport report, CallbackInfo ci) {
        EarlyVulkan.crashed(report.getException());
    }
}
