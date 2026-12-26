package org.polyfrost.polydium.mixin.rates;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.GameRenderer;
import com.mojang.blaze3d.platform.GlStateManager;
import org.objectweb.asm.Opcodes;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.RateLimit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Ported from awruff's FPS mod with permission
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow
    private float fogRed;

    @Shadow
    private float fogGreen;

    @Shadow
    private float fogBlue;

    @Unique
    private final RateLimit polydium$lightMapLimit = new RateLimit();

    @Unique
    private final RateLimit polydium$fogColorLimit = new RateLimit();

    @ModifyExpressionValue(method = "updateLightMap", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/GameRenderer;lightMapDirty:Z", opcode = Opcodes.GETFIELD))
    private boolean polydium$limitLightMap(boolean dirty) {
        // Vanilla rebuilds it once per tick, so 20/s already matches vanilla.
        return dirty && this.polydium$lightMapLimit.due(PolydiumConfig.INSTANCE.lightmapRate, 20);
    }

    @Inject(method = "setupClearColor", at = @At("HEAD"), cancellable = true)
    private void polydium$limitFogColor(float tickDelta, CallbackInfo ci) {
        if (!this.polydium$fogColorLimit.due(PolydiumConfig.INSTANCE.fogColorRate, PolydiumConfig.FOG_COLOR_RATE_MAX)) {
            GlStateManager.clearColor(this.fogRed, this.fogGreen, this.fogBlue, 0.0F);
            ci.cancel();
        }
    }
}
