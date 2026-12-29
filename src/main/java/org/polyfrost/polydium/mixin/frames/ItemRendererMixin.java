package org.polyfrost.polydium.mixin.frames;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.entity.ItemRenderer;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.ShownFrames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Ported from awruff's FPS mod with permission
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    @WrapOperation(method = "renderEnchantmentGlint", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getTime()J"))
    private long polydium$shareMillis(Operation<Long> original) {
        return PolydiumConfig.INSTANCE.shareClock ? ShownFrames.millis : original.call();
    }
}
