package org.polyfrost.polydium.mixin.rates;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.platform.GlStateManager;
import org.objectweb.asm.Opcodes;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.RateLimit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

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

    @ModifyExpressionValue(method = "updateLightMap", at = @At(value = "FIELD", target = "Lnet/minecraft/client/render/GameRenderer;lightMapDirty:Z", opcode = Opcodes.GETFIELD))
    private boolean polydium$limitLightMap(boolean dirty) {
        // Vanilla rebuilds it once per tick, so 20/s already matches vanilla.
        return dirty && this.polydium$lightMapLimit.due(PolydiumConfig.INSTANCE.lightmapRate, 20);
    }

    @WrapMethod(method = "setupClearColor")
    private void polydium$limitFogColor(float tickDelta, Operation<Void> original) {
        if (this.polydium$fogColorLimit.due(PolydiumConfig.INSTANCE.fogColorRate, PolydiumConfig.FOG_COLOR_RATE_MAX)) {
            original.call(tickDelta);
        } else {
            GlStateManager.clearColor(this.fogRed, this.fogGreen, this.fogBlue, 0.0F);
        }
    }
}
