package org.polyfrost.polydium.mixin.vulkan;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.platform.GLX;
import org.polyfrost.polydium.vulkan.vk.Swapchain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MainLoopMixin {
    @Inject(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;updateDisplay()V"))
    private void polydium$keepWindow(CallbackInfo ci) {
        Swapchain.keepWindow = !GLX.useFbo();
    }
}
