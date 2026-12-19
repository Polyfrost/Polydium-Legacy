package org.polyfrost.polydium.mixin.toggle;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.render.ItemInHandRenderer;
import org.polyfrost.polydium.PolydiumConfig;
import org.spongepowered.asm.mixin.Mixin;

// Shader pipelines call this directly; the fire, water and suffocation overlays are a separate method.
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @WrapMethod(method = "renderInFirstPerson")
    private void polydium$inline$hideHand(float tickDelta, Operation<Void> original) {
        if (PolydiumConfig.INSTANCE.renderHand) original.call(tickDelta);
    }
}
