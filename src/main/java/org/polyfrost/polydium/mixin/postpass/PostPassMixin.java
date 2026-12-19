package org.polyfrost.polydium.mixin.postpass;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.Effect;
import net.minecraft.client.render.PostPass;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.resource.manager.ResourceManager;
import net.minecraft.resources.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.lwjgl.util.vector.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PostPass.class)
public abstract class PostPassMixin {
    // How every vanilla post vertex shader places the quad.
    @Unique
    private static final Pattern POLYDIUM$PLAIN_QUAD = Pattern.compile(
            "vec4 outPos = ProjMat \\* vec4\\(Position\\.xy, 0\\.0, 1\\.0\\);\\s*gl_Position = vec4\\(outPos\\.xy, 0\\.2, 1\\.0\\);");

    @Shadow
    @Final
    private Effect effect;

    @Shadow
    @Final
    public RenderTarget inTarget;

    @Shadow
    @Final
    private List<Object> auxAssets;

    @Shadow
    private Matrix4f shaderOrthoMatrix;

    @Unique
    private boolean polydium$writesWholeQuad;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void polydium$inspectShaders(ResourceManager resources, String name, RenderTarget in, RenderTarget out, CallbackInfo ci) {
        try {
            String vertex = polydium$source(resources, this.effect.getVertexProgram().getName() + ".vsh");
            String fragment = polydium$source(resources, this.effect.getFragmentProgram().getName() + ".fsh");
            this.polydium$writesWholeQuad = POLYDIUM$PLAIN_QUAD.matcher(vertex).find()
                    && vertex.indexOf("gl_Position") == vertex.lastIndexOf("gl_Position")
                    && !fragment.contains("discard");
        } catch (IOException e) {
            this.polydium$writesWholeQuad = false;
        }
    }

    @Unique
    private static String polydium$source(ResourceManager resources, String file) throws IOException {
        try (InputStream stream = resources.getResource(new ResourceLocation("shaders/program/" + file)).asStream()) {
            return IOUtils.toString(stream, StandardCharsets.UTF_8);
        }
    }

    // The output target is bound before anything draws.
    @WrapWithCondition(method = "process", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;unbindWrite()V", ordinal = 0))
    private boolean polydium$skipFirstUnbind(RenderTarget target) {
        return false;
    }

    // Runs after the effect set its blend state. Tile-based Mac GPUs load the old contents when there is no clear, which can cost more.
    // The targets are compared by identity.
    @SuppressWarnings("ReferenceEquality")
    @WrapWithCondition(method = "process", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;clear()V"))
    private boolean polydium$clearIfVisible(RenderTarget target) {
        return Minecraft.IS_MAC
                || !this.polydium$writesWholeQuad
                || GlStateManager.BLEND.state.enabled
                || target == Minecraft.getInstance().getMainRenderTarget()
                || target == this.inTarget
                || this.auxAssets.contains(target)
                || !polydium$fills(this.shaderOrthoMatrix, target);
    }

    // The matrix is usually sized for the screen, so the quad only covers part of a smaller target.
    @Unique
    private static boolean polydium$fills(Matrix4f matrix, RenderTarget target) {
        return matrix.m00 == 2.0F / target.width && matrix.m11 == 2.0F / -target.height && matrix.m03 == -1.0F && matrix.m13 == 1.0F;
    }
}
