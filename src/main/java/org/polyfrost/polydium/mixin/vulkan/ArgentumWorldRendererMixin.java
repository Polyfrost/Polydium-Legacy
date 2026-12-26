package org.polyfrost.polydium.mixin.vulkan;

import dev.rdh.argentum.impl.render.entity.instancing.ModelInstancer;
import dev.rdh.argentum.impl.render.environment.ArgentumCloudRenderer;
import dev.rdh.argentum.impl.render.environment.EndPortalRenderer;
import dev.rdh.argentum.impl.render.terrain.ArgentumWorldRenderer;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.Preloaded;
import org.polyfrost.polydium.vulkan.vk.Vk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ArgentumWorldRenderer.class, remap = false)
public abstract class ArgentumWorldRendererMixin {
    @Shadow
    @Final
    private ModelInstancer modelInstancer;
    @Shadow
    @Final
    private ArgentumCloudRenderer cloudRenderer;
    @Shadow
    @Final
    private EndPortalRenderer endPortalRenderer;

    /** Argentum throws its shaders away in both, and would build them again in the middle of the game. */
    @Inject(method = {"setWorld", "reload"}, at = @At("TAIL"))
    private void polydium$preloadShaders(CallbackInfo ci) {
        if (Minecraft.getInstance().level == null) return;
        long begin = System.nanoTime();
        for (Object renderer : new Object[]{this.modelInstancer, this.cloudRenderer, this.endPortalRenderer}) {
            try {
                ((Preloaded) renderer).polydium$preload();
            } catch (IOException | RuntimeException e) {
                Vk.LOGGER.warn("Could not build shaders ahead of time", e);
            }
        }
        Vk.LOGGER.info("Built world shaders in {} ms", (System.nanoTime() - begin) / 1_000_000);
    }
}
