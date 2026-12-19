package org.polyfrost.polydium.mixin.hud;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.render.Window;
import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.polyfrost.polydium.client.HudCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Gui.class)
public abstract class GameGuiMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderVignette(FLnet/minecraft/client/render/Window;)V"))
    private void polydium$inline$skipCachedVignette(Gui gui, float brightness, Window window, Operation<Void> original) {
        if (HudCache.capturing) {
            HudCache.vignette = true;
            GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
            return;
        }
        HudCache.beginLive();
        original.call(gui, brightness, window);
        HudCache.endLive();
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderPumpkinOverlay(Lnet/minecraft/client/render/Window;)V"))
    private void polydium$inline$skipCachedPumpkin(Gui gui, Window window, Operation<Void> original) {
        if (HudCache.capturing) {
            HudCache.pumpkin = true;
            return;
        }
        HudCache.beginLive();
        original.call(gui, window);
        HudCache.endLive();
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderNauseaOverlay(FLnet/minecraft/client/render/Window;)V"))
    private void polydium$inline$skipCachedPortal(Gui gui, float portalTime, Window window, Operation<Void> original) {
        if (HudCache.capturing) {
            HudCache.portal = true;
            return;
        }
        HudCache.beginLive();
        original.call(gui, portalTime, window);
        HudCache.endLive();
    }
}
