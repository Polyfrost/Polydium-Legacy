package org.polyfrost.polydium.mixin.glmirror;

import org.lwjgl.util.glu.GLU;
import org.polyfrost.polydium.client.GlStateMirror;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GLU.class, remap = false)
public abstract class GLUMixin {
    @Inject(method = "gluOrtho2D", at = @At("TAIL"))
    private static void polydium$ortho2D(float left, float right, float bottom, float top, CallbackInfo ci) {
        GlStateMirror.ortho(left, right, bottom, top, -1, 1);
    }
}
