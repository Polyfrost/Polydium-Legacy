package org.polyfrost.polydium.mixin.guiscale;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.render.Window;
import org.polyfrost.polydium.client.WindowCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Ported from awruff's FPS mod with permission
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @WrapOperation(method = {"render(FJ)V", "setupGuiState", "renderStreamOverlay"}, at = @At(value = "NEW", target = "(Lnet/minecraft/client/Minecraft;)Lnet/minecraft/client/render/Window;"))
    private Window polydium$cacheGuiScale(Minecraft minecraft, Operation<Window> original) {
        return WindowCache.get(minecraft, original);
    }
}
