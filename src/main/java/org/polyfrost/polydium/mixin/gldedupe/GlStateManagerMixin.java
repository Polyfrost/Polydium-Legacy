package org.polyfrost.polydium.mixin.gldedupe;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.render.platform.GlStateManager;
import org.polyfrost.polydium.client.GlCallDedupe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Ported from awruff's FPS mod with permission
@Mixin(GlStateManager.class)
public abstract class GlStateManagerMixin {
    @Shadow
    private static int texture;

    @Inject(method = "activeTexture", at = @At("TAIL"))
    private static void polydium$trackUnit(int unit, CallbackInfo ci) {
        GlCallDedupe.activeTexture(texture);
    }

    @Inject(method = "bindTexture", at = @At("HEAD"))
    private static void polydium$trackBinding(int id, CallbackInfo ci) {
        GlCallDedupe.bindTexture(texture, id);
    }

    @WrapWithCondition(method = "viewport", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glViewport(IIII)V", remap = false))
    private static boolean polydium$viewportOnChange(int x, int y, int width, int height) {
        return GlCallDedupe.viewportChanged(x, y, width, height);
    }
}
