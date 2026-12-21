package org.polyfrost.polydium.mixin.glmirror;

import org.lwjgl.util.glu.Project;
import org.polyfrost.polydium.client.GlStateMirror;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Project.class, remap = false)
public abstract class ProjectMixin {
    @Inject(method = "gluPerspective", at = @At("TAIL"))
    private static void polydium$perspective(float fov, float aspect, float near, float far, CallbackInfo ci) {
        GlStateMirror.perspective(fov, aspect, near, far);
    }
}
