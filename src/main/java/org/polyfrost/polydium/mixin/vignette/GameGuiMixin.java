package org.polyfrost.polydium.mixin.vignette;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GameGui;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.vertex.Tesselator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameGui.class)
public abstract class GameGuiMixin {
    // The vignette multiplies the screen by (1 - color). Below half of an 8-bit step that rounds back to the same pixel.
    @Unique
    private static final float POLYDIUM$MIN_VISIBLE = 0.5F / 255.0F;

    @WrapOperation(method = "renderVignette", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/vertex/Tesselator;end()V"))
    private void polydium$skipInvisibleVignette(Tesselator tesselator, Operation<Void> original) {
        GlStateManager.Color color = GlStateManager.COLOR;
        if (color.r < POLYDIUM$MIN_VISIBLE && color.g < POLYDIUM$MIN_VISIBLE && color.b < POLYDIUM$MIN_VISIBLE) {
            tesselator.getBuffer().end();
            tesselator.getBuffer().clear();
        } else {
            original.call(tesselator);
        }
    }
}
