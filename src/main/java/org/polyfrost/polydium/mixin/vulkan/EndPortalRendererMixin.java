package org.polyfrost.polydium.mixin.vulkan;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.rdh.argentum.impl.Argentum;
import dev.rdh.argentum.impl.render.environment.EndPortalRenderer;
import org.embeddedt.embeddium.impl.gl.shader.GlProgram;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkFogMode;
import org.polyfrost.polydium.client.Preloaded;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = EndPortalRenderer.class, remap = false)
public abstract class EndPortalRendererMixin implements Preloaded {
    /** Argentum draws the first of the 16 layers alone and merges the rest, building a program for every count on the way. */
    @Unique
    private static final int polydium$MERGED_LAYERS = 15;

    @Unique
    private boolean polydium$preloading;

    @Shadow
    private GlProgram<?> program(int count) {
        throw new AssertionError();
    }

    /** The fog is not set up yet. Worlds use linear fog unless the camera is in a liquid. */
    @ModifyExpressionValue(method = "program", at = @At(value = "INVOKE", target = "Ldev/rdh/argentum/impl/render/environment/EndPortalRenderer$CapturedFog;getFogMode()Lorg/embeddedt/embeddium/impl/render/chunk/shader/ChunkFogMode;"))
    private ChunkFogMode polydium$usualFog(ChunkFogMode mode) {
        return this.polydium$preloading ? ChunkFogMode.SMOOTH : mode;
    }

    @Override
    public void polydium$preload() {
        if (!Argentum.CONFIG.fasterEndPortals) return;
        this.polydium$preloading = true;
        try {
            for (int count = 1; count <= polydium$MERGED_LAYERS; count++) this.program(count);
        } finally {
            this.polydium$preloading = false;
        }
    }
}
