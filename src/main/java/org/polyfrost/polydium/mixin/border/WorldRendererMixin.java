package org.polyfrost.polydium.mixin.border;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.border.WorldBorder;
import org.lwjgl.opengl.GL11;
import org.polyfrost.polydium.client.ShaderPacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class WorldRendererMixin {
    @Unique
    private double polydium$minX, polydium$maxX, polydium$minZ, polydium$maxZ;

    @Inject(method = "renderWorldBorder", at = @At("HEAD"))
    private void polydium$resetBorder(Entity camera, float tickDelta, CallbackInfo ci) {
        this.polydium$minX = this.polydium$maxX = this.polydium$minZ = this.polydium$maxZ = Double.NaN;
    }

    @WrapOperation(method = "renderWorldBorder", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/border/WorldBorder;getMinX()D"))
    private double polydium$minX(WorldBorder border, Operation<Double> original) {
        if (Double.isNaN(this.polydium$minX)) this.polydium$minX = original.call(border);
        return this.polydium$minX;
    }

    @WrapOperation(method = "renderWorldBorder", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/border/WorldBorder;getMaxX()D"))
    private double polydium$maxX(WorldBorder border, Operation<Double> original) {
        if (Double.isNaN(this.polydium$maxX)) this.polydium$maxX = original.call(border);
        return this.polydium$maxX;
    }

    @WrapOperation(method = "renderWorldBorder", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/border/WorldBorder;getMinZ()D"))
    private double polydium$minZ(WorldBorder border, Operation<Double> original) {
        if (Double.isNaN(this.polydium$minZ)) this.polydium$minZ = original.call(border);
        return this.polydium$minZ;
    }

    @WrapOperation(method = "renderWorldBorder", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/border/WorldBorder;getMaxZ()D"))
    private double polydium$maxZ(WorldBorder border, Operation<Double> original) {
        if (Double.isNaN(this.polydium$maxZ)) this.polydium$maxZ = original.call(border);
        return this.polydium$maxZ;
    }

    // An end this low leaves the wall loops empty. The color is read here because other mods can change it.
    // Shader packs can write their own alpha.
    @ModifyExpressionValue(method = "renderWorldBorder", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;ceil(D)I"), require = 2)
    private int polydium$skipInvisibleWalls(int end) {
        GlStateManager.Alpha test = GlStateManager.ALPHA_TEST;
        boolean invisible = test.state.enabled && test.func == GL11.GL_GREATER && GlStateManager.COLOR.a <= test.ref;
        return invisible && !ShaderPacks.active() ? Integer.MIN_VALUE : end;
    }
}
