package org.polyfrost.polydium.mixin.itemphysic;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
    @Unique
    private static final int POLYDIUM$MAX_YAWS = 4096;

    // O-ItemPhysicLite creates this map to keep one angle per item, and never removes the angles of items that are gone.
    @ModifyExpressionValue(method = "<init>", at = @At(value = "NEW", target = "()Ljava/util/HashMap;", remap = false), require = 0)
    private HashMap<Object, Object> polydium$dropOldestYaws(HashMap<Object, Object> original) {
        return new LinkedHashMap<Object, Object>(16, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Object, Object> eldest) {
                return this.size() > POLYDIUM$MAX_YAWS;
            }
        };
    }
}
