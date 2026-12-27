package org.polyfrost.polydium.mixin.vulkan;

import dev.rdh.argentum.impl.Argentum;
import dev.rdh.argentum.impl.render.entity.instancing.ModelInstancer;
import org.polyfrost.polydium.client.Preloaded;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = ModelInstancer.class, remap = false)
public abstract class ModelInstancerMixin implements Preloaded {
    @Shadow
    private boolean initialize() {
        throw new AssertionError();
    }

    @Override
    public void polydium$preload() {
        if (Argentum.CONFIG.entityInstancing) this.initialize();
    }
}
