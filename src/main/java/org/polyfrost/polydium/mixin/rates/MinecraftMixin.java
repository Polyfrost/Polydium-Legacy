package org.polyfrost.polydium.mixin.rates;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.Display;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.RateLimit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

// Ported from awruff's FPS mod with permission
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow
    public int width;

    @Shadow
    public int height;

    @Unique
    private final RateLimit polydium$windowLimit = new RateLimit();

    // LWJGL only reports a resize until the next poll, so the size is compared too in case a skipped check missed it.
    @WrapOperation(method = "updateWindow", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/Display;wasResized()Z", remap = false))
    private boolean polydium$limitWindowChecks(Operation<Boolean> original) {
        return this.polydium$windowLimit.due(PolydiumConfig.INSTANCE.windowCheckRate, PolydiumConfig.WINDOW_CHECK_RATE_MAX)
                && (original.call() || Display.getWidth() != this.width || Display.getHeight() != this.height);
    }
}
