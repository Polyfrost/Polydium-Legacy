package org.polyfrost.polydium.mixin.toggle;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GameRenderer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import org.polyfrost.polydium.PolydiumConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

// Applied after hud.GameRendererMixin so a hidden HUD never reaches the HUD cache.
@Mixin(value = GameRenderer.class, priority = 1100)
public abstract class GameRendererMixin {
    @Shadow
    public abstract void setupGuiState();

    @WrapOperation(method = "render(FJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;render(F)V"))
    private void polydium$hideHud(Gui gui, float tickDelta, Operation<Void> original) {
        if (PolydiumConfig.INSTANCE.renderHud) {
            original.call(gui, tickDelta);
        } else {
            // An open screen draws with the projection the HUD sets up.
            this.setupGuiState();
        }
    }

    @WrapWithCondition(method = "render(IFJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderBlockOutline(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/HitResult;IF)V"), require = 2)
    private boolean polydium$hideBlockOutline(LevelRenderer renderer, Player player, HitResult target, int mode, float tickDelta) {
        return PolydiumConfig.INSTANCE.renderBlockOutline;
    }

    @WrapWithCondition(method = "render(IFJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderMiningProgress(Lnet/minecraft/client/render/vertex/Tesselator;Lcom/mojang/blaze3d/vertex/BufferBuilder;Lnet/minecraft/world/entity/Entity;F)V"))
    private boolean polydium$hideBlockBreaking(LevelRenderer renderer, Tesselator tesselator, BufferBuilder buffer, Entity camera, float tickDelta) {
        return PolydiumConfig.INSTANCE.renderBlockBreaking;
    }

    @WrapWithCondition(method = "render(IFJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderAxisIndicators(F)V"))
    private boolean polydium$hideAxisIndicators(GameRenderer renderer, float tickDelta) {
        return PolydiumConfig.INSTANCE.renderHud;
    }

    @WrapWithCondition(method = "render(IFJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderWorldBorder(Lnet/minecraft/world/entity/Entity;F)V"))
    private boolean polydium$hideWorldBorder(LevelRenderer renderer, Entity camera, float tickDelta) {
        return PolydiumConfig.INSTANCE.renderWorldBorder;
    }
}
