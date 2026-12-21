package org.polyfrost.polydium.mixin.toggle;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.PolydiumConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @WrapWithCondition(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;renderProfilerChart(J)V"))
    private boolean polydium$hideProfilerChart(Minecraft minecraft, long tickTime) {
        return PolydiumConfig.INSTANCE.renderHud;
    }
}
