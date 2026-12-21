package org.polyfrost.polydium.mixin.toggle;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GameGui;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.ItemInHandRenderer;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.client.render.world.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.world.HitResult;
import org.polyfrost.polydium.PolydiumConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

// Applied after hud.GameRendererMixin so a hidden HUD never reaches the HUD cache.
@Mixin(value = GameRenderer.class, priority = 1100)
public abstract class GameRendererMixin {
    @Shadow
    public abstract void setupGuiState();

    @WrapOperation(method = "render(FJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GameGui;render(F)V"))
    private void polydium$hideHud(GameGui gui, float tickDelta, Operation<Void> original) {
        if (PolydiumConfig.INSTANCE.renderHud) {
            original.call(gui, tickDelta);
        } else {
            // An open screen draws with the projection the HUD sets up.
            this.setupGuiState();
        }
    }

    // Hooked below renderItemInHand so the fire, water and suffocation overlays stay.
    @WrapWithCondition(method = "renderItemInHand(FI)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/ItemInHandRenderer;renderInFirstPerson(F)V"))
    private boolean polydium$hideHand(ItemInHandRenderer renderer, float tickDelta) {
        return PolydiumConfig.INSTANCE.renderHand;
    }

    @WrapWithCondition(method = "render(IFJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/world/WorldRenderer;renderBlockOutline(Lnet/minecraft/entity/living/player/PlayerEntity;Lnet/minecraft/world/HitResult;IF)V"), require = 2)
    private boolean polydium$hideBlockOutline(WorldRenderer renderer, PlayerEntity player, HitResult target, int mode, float tickDelta) {
        return PolydiumConfig.INSTANCE.renderBlockOutline;
    }

    @WrapWithCondition(method = "render(IFJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/world/WorldRenderer;renderMiningProgress(Lnet/minecraft/client/render/vertex/Tesselator;Lnet/minecraft/client/render/vertex/BufferBuilder;Lnet/minecraft/entity/Entity;F)V"))
    private boolean polydium$hideBlockBreaking(WorldRenderer renderer, Tesselator tesselator, BufferBuilder buffer, Entity camera, float tickDelta) {
        return PolydiumConfig.INSTANCE.renderBlockBreaking;
    }

    @WrapWithCondition(method = "render(IFJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/world/WorldRenderer;renderWorldBorder(Lnet/minecraft/entity/Entity;F)V"))
    private boolean polydium$hideWorldBorder(WorldRenderer renderer, Entity camera, float tickDelta) {
        return PolydiumConfig.INSTANCE.renderWorldBorder;
    }
}
