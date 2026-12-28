package org.polyfrost.polydium.mixin.vulkan;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.platform.GLX;
import org.polyfrost.polydium.vulkan.vk.Swapchain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public abstract class MainLoopMixin {
    // Loading screens update the display on their own and may stay up for seconds, so only these frames can be left out.
    @WrapOperation(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;updateDisplay()V"))
    private void polydium$anotherFrameFollows(Minecraft minecraft, Operation<Void> original) {
        Swapchain.keepWindow = !GLX.useFbo();
        Swapchain.anotherFrameFollows = true;
        try {
            original.call(minecraft);
        } finally {
            Swapchain.anotherFrameFollows = false;
        }
    }
}
