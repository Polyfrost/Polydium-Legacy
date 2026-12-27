package org.polyfrost.polydium.vulkan.bridge;

import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.transformers.TreeTransformer;
import pl.tomgirl.pylon.fabric.MixinTransformerDelegate;

/** Runs {@link GlRedirect} after Mixin. LWJGL's GL classes are too many and too uniform to target with mixins. */
final class GlTransformer<T extends TreeTransformer & IMixinTransformer> extends MixinTransformerDelegate<T> {
    private final GlRedirect redirect;

    // the delegate is the transformer Fabric Loader keeps in an untyped field
    @SuppressWarnings("unchecked")
    GlTransformer(Object delegate, GlRedirect redirect) {
        this.delegate = (T) delegate;
        this.redirect = redirect;
    }

    @Override
    public byte[] transformClassBytes(String name, String transformedName, byte[] bytes) {
        byte[] result = super.transformClassBytes(name, transformedName, bytes);
        return result != null && name.startsWith("org.lwjgl.opengl.") ? redirect.transform(result) : result;
    }
}
