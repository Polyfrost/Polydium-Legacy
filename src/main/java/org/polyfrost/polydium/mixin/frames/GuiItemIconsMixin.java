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
@Mixin(targets = "dev.rdh.argentum.impl.render.gui.hud.item.GuiItemIcons", remap = false)
public abstract class GuiItemIconsMixin {
    // Also resets the matrices tracked while items were drawn, so it may only be skipped if the GUI was.
    @Inject(method = "endFrame", at = @At("HEAD"), cancellable = true, require = 0)
    private static void polydium$upkeepOnShownFrames(CallbackInfo ci) {
        PolydiumConfig config = PolydiumConfig.INSTANCE;
        if (ShownFrames.skips(config.argentumOnShownFrames && config.guiOnShownFrames)) ci.cancel();
    }
}
