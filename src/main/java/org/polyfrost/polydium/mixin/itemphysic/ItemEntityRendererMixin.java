package org.polyfrost.polydium.mixin.itemphysic;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.HashMap;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import org.polyfrost.polydium.client.ItemYawMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
    // O-ItemPhysicLite creates this map to keep one angle per item, and never removes the angles of items that are gone.
    @SuppressWarnings("NonApiType") // the handler has to use the type that the constructor call creates
    @ModifyExpressionValue(method = "<init>", at = @At(value = "NEW", target = "()Ljava/util/HashMap;", remap = false), require = 0)
    private HashMap<Object, Object> polydium$dropOldestYaws(HashMap<Object, Object> original) {
        return new ItemYawMap();
    }
}
