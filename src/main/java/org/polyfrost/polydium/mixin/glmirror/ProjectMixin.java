package org.polyfrost.polydium.mixin.glmirror;

import java.nio.IntBuffer;
import org.lwjgl.util.glu.Project;
import org.polyfrost.polydium.client.GlStateMirror;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * These methods multiply the current matrix through GL11 directly. Their early returns leave it unchanged, so only
 * the last return is hooked.
 */
@Mixin(value = Project.class, remap = false)
public abstract class ProjectMixin {
    @Inject(method = "gluPerspective", at = @At("TAIL"))
    private static void polydium$perspective(float fov, float aspect, float near, float far, CallbackInfo ci) {
        GlStateMirror.perspective(fov, aspect, near, far);
    }

    @Inject(method = "gluLookAt", at = @At("TAIL"))
    private static void polydium$lookAt(float eyeX, float eyeY, float eyeZ, float centerX, float centerY, float centerZ, float upX, float upY, float upZ, CallbackInfo ci) {
        GlStateMirror.lookAt(eyeX, eyeY, eyeZ, centerX, centerY, centerZ, upX, upY, upZ);
    }

    @Inject(method = "gluPickMatrix", at = @At("TAIL"))
    private static void polydium$pickMatrix(float x, float y, float width, float height, IntBuffer viewport, CallbackInfo ci) {
        int p = viewport.position();
        int viewWidth = viewport.get(p + 2);
        int viewHeight = viewport.get(p + 3);
        GlStateMirror.translate((viewWidth - 2 * (x - viewport.get(p))) / width, (viewHeight - 2 * (y - viewport.get(p + 1))) / height, 0);
        GlStateMirror.scale(viewWidth / width, viewHeight / height, 1);
    }
}
