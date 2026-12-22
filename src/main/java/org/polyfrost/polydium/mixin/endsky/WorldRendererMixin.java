package org.polyfrost.polydium.mixin.endsky;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.client.render.vertex.VertexFormat;
import net.minecraft.client.render.world.WorldRenderer;
import org.polyfrost.polydium.client.ShaderPacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Draws all six faces at once by rotating the vertices here instead of through the matrix stack.
// Shader packs can read the unrotated position, so they get the vanilla draws.
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    @Unique
    private boolean polydium$vanillaFaces;

    // Read once, so every hook below agrees for the whole sky
    @Inject(method = "renderEndSky", at = @At("HEAD"))
    private void polydium$checkShaderPack(CallbackInfo ci) {
        this.polydium$vanillaFaces = ShaderPacks.active();
    }

    @WrapWithCondition(method = "renderEndSky", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;pushMatrix()V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;popMatrix()V")
    }, require = 2)
    private boolean polydium$skipFaceMatrix() {
        return this.polydium$vanillaFaces;
    }

    @WrapWithCondition(method = "renderEndSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;rotatef(FFFF)V"), require = 5)
    private boolean polydium$skipFaceRotation(float angle, float x, float y, float z) {
        return this.polydium$vanillaFaces;
    }

    @WrapWithCondition(method = "renderEndSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/vertex/BufferBuilder;begin(ILnet/minecraft/client/render/vertex/VertexFormat;)V"))
    private boolean polydium$beginOnce(BufferBuilder buffer, int mode, VertexFormat format, @Local(ordinal = 0) int face) {
        return face == 0 || this.polydium$vanillaFaces;
    }

    @WrapOperation(method = "renderEndSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/vertex/BufferBuilder;vertex(DDD)Lnet/minecraft/client/render/vertex/BufferBuilder;"), require = 4)
    private BufferBuilder polydium$rotateVertex(BufferBuilder buffer, double x, double y, double z, Operation<BufferBuilder> original, @Local(ordinal = 0) int face) {
        if (this.polydium$vanillaFaces) return original.call(buffer, x, y, z);
        return switch (face) {
            case 1 -> original.call(buffer, x, -z, y);
            case 2 -> original.call(buffer, x, z, -y);
            case 3 -> original.call(buffer, x, -y, -z);
            case 4 -> original.call(buffer, -y, x, z);
            case 5 -> original.call(buffer, y, -x, z);
            default -> original.call(buffer, x, y, z);
        };
    }

    @WrapWithCondition(method = "renderEndSky", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/vertex/Tesselator;end()V"))
    private boolean polydium$drawOnce(Tesselator tesselator, @Local(ordinal = 0) int face) {
        return face == 5 || this.polydium$vanillaFaces;
    }
}
