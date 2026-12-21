package org.polyfrost.polydium.mixin.lighting;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import java.nio.FloatBuffer;
import net.minecraft.client.render.platform.Lighting;
import org.lwjgl.opengl.GL11;
import org.polyfrost.polydium.client.LightingState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Lighting.class)
public abstract class LightingMixin {
    // GL transforms light positions by the current modelview matrix, so they always have to be sent.
    @WrapWithCondition(method = "turnOn", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glLight(IILjava/nio/FloatBuffer;)V", remap = false))
    private static boolean polydium$lightColorsOnce(int light, int parameter, FloatBuffer value) {
        return parameter == GL11.GL_POSITION || !LightingState.lightsSent;
    }

    @WrapWithCondition(method = "turnOn", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glLightModel(ILjava/nio/FloatBuffer;)V", remap = false))
    private static boolean polydium$ambientOnce(int parameter, FloatBuffer value) {
        return !LightingState.lightsSent;
    }

    @Inject(method = "turnOn", at = @At("TAIL"))
    private static void polydium$lightsSent(CallbackInfo ci) {
        LightingState.lightsSent = true;
    }
}
