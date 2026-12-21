package org.polyfrost.polydium.mixin.gldedupe;

import net.minecraft.client.render.texture.TextureUtil;
import org.polyfrost.polydium.client.GlCallDedupe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Ported from awruff's FPS mod with permission
@Mixin(TextureUtil.class)
public abstract class TextureUtilMixin {
    @Inject(method = "setTextureFilter", at = @At("HEAD"))
    private static void polydium$filterOverwritten(boolean blur, boolean mipmap, CallbackInfo ci) {
        GlCallDedupe.filterGeneration++;
    }
}
