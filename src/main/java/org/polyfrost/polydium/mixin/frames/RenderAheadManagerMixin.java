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
@Mixin(targets = "org.embeddedt.embeddium.impl.render.frame.RenderAheadManager", remap = false)
public abstract class RenderAheadManagerMixin {
    @Inject(method = "endFrame", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$fenceOnShownFrames(CallbackInfo ci) {
        if (ShownFrames.skips(PolydiumConfig.INSTANCE.argentumOnShownFrames)) ci.cancel();
    }
}
