package org.polyfrost.polydium.mixin.frames;

import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.ShownFrames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Ported from awruff's FPS mod with permission
@Pseudo
@Mixin(targets = "org.polyfrost.compose.minecraft.render.gl.GlHost", remap = false)
public abstract class GlHostMixin {
    @Inject(method = {"draw(I)V", "blitHud()V"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$drawOnShownFrames(CallbackInfo ci) {
        if (ShownFrames.skips(PolydiumConfig.INSTANCE.oneConfigOnShownFrames)) ci.cancel();
    }
}
