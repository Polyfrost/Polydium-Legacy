package org.polyfrost.polydium.mixin.gldedupe;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.render.texture.AbstractTexture;
import org.polyfrost.polydium.client.GlCallDedupe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Ported from awruff's FPS mod with permission
@Mixin(AbstractTexture.class)
public abstract class AbstractTextureMixin {
    @Shadow
    protected int glId;

    @Shadow
    protected boolean blur;

    @Shadow
    protected boolean mipmap;

    @Unique
    private int polydium$sentGeneration = -1;

    @Unique
    private boolean polydium$skipFilter;

    @Inject(method = "setFilter", at = @At("HEAD"))
    private void polydium$checkFilter(boolean blur, boolean mipmap, CallbackInfo ci) {
        boolean bound = this.glId != -1 && GlCallDedupe.boundTexture() == this.glId;
        this.polydium$skipFilter = bound && this.polydium$sentGeneration == GlCallDedupe.filterGeneration && blur == this.blur && mipmap == this.mipmap;
        this.polydium$sentGeneration = bound ? GlCallDedupe.filterGeneration : -1;
    }

    @WrapWithCondition(method = "setFilter", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glTexParameteri(III)V", remap = false))
    private boolean polydium$filterOnChange(int target, int parameter, int value) {
        return !this.polydium$skipFilter;
    }

    @Inject(method = "clearGlId", at = @At("HEAD"))
    private void polydium$forgetFilter(CallbackInfo ci) {
        this.polydium$sentGeneration = -1;
    }
}
