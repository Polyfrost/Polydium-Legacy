package org.polyfrost.polydium.mixin.frames;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.PostChain;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.ShownFrames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Ported from awruff's FPS mod with permission
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @WrapWithCondition(method = "render(FJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderWorld(FJ)V"))
    private boolean polydium$worldOnShownFrames(GameRenderer renderer, float tickDelta, long renderTimeLimit) {
        return !ShownFrames.skips(PolydiumConfig.INSTANCE.worldOnShownFrames);
    }

    @WrapWithCondition(method = "renderWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;pick(F)V"))
    private boolean polydium$pickOnShownFrames(GameRenderer renderer, float tickDelta) {
        return !ShownFrames.skips(PolydiumConfig.INSTANCE.pickOnShownFrames);
    }

    @WrapWithCondition(method = "render(FJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderEntityOutlines()V"))
    private boolean polydium$outlinesOnShownFrames(LevelRenderer renderer) {
        return !ShownFrames.skips(PolydiumConfig.INSTANCE.postProcessOnShownFrames);
    }

    @WrapWithCondition(method = "render(FJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PostChain;process(F)V"))
    private boolean polydium$postChainOnShownFrames(PostChain chain, float tickDelta) {
        return !ShownFrames.skips(PolydiumConfig.INSTANCE.postProcessOnShownFrames);
    }

    // The HUD half of this option is in toggle.GameRendererMixin, which runs outside the HUD cache.
    @WrapWithCondition(method = "render(FJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;render(IIF)V"))
    private boolean polydium$screenOnShownFrames(Screen screen, int mouseX, int mouseY, float tickDelta) {
        return !ShownFrames.skips(PolydiumConfig.INSTANCE.guiOnShownFrames);
    }

    @WrapOperation(method = "render(FJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getTime()J"))
    private long polydium$shareMillis(Operation<Long> original) {
        return PolydiumConfig.INSTANCE.shareClock ? ShownFrames.millis : original.call();
    }
}
