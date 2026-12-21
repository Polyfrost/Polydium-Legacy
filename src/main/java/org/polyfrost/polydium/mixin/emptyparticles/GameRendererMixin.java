package org.polyfrost.polydium.mixin.emptyparticles;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleManager;
import net.minecraft.client.entity.particle.Particle;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Ported from awruff's FPS mod with permission
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow
    private Minecraft minecraft;

    @Unique
    private boolean polydium$hasParticles;

    @Inject(method = "render(IFJ)V", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=destroyProgress"))
    private void polydium$findParticles(CallbackInfo ci) {
        this.polydium$hasParticles = false;
        for (List<Particle>[] layer : this.minecraft.particleManager.particles) {
            for (List<Particle> particles : layer) {
                if (!particles.isEmpty()) {
                    this.polydium$hasParticles = true;
                    return;
                }
            }
        }
    }

    @WrapWithCondition(method = "render(IFJ)V", slice = @Slice(
            from = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=destroyProgress"),
            to = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=weather")
    ), at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;enableLightMap()V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;disableLightMap()V")
    }, require = 2)
    private boolean polydium$skipLightMap(GameRenderer renderer) {
        return this.polydium$hasParticles;
    }

    @WrapWithCondition(method = "render(IFJ)V", slice = @Slice(
            from = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=litParticles"),
            to = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=particles")
    ), at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/Lighting;turnOff()V"))
    private boolean polydium$skipLightingReset() {
        return this.polydium$hasParticles;
    }

    @WrapWithCondition(method = "render(IFJ)V", slice = @Slice(
            from = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=litParticles"),
            to = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args = "ldc=particles")
    ), at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;setupFog(IF)V"))
    private boolean polydium$skipFog(GameRenderer renderer, int mode, float tickDelta) {
        return this.polydium$hasParticles;
    }

    @WrapWithCondition(method = "render(IFJ)V", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/ParticleManager;renderLit(Lnet/minecraft/entity/Entity;F)V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/ParticleManager;render(Lnet/minecraft/entity/Entity;F)V")
    }, require = 2)
    private boolean polydium$skipEmptyRender(ParticleManager particleManager, Entity camera, float tickDelta) {
        return this.polydium$hasParticles;
    }
}
