package org.polyfrost.polydium.mixin.itemphysic;

import net.minecraft.client.render.entity.ItemEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;

// Empty because injectors can't find O-ItemPhysicLite's field initializer, which Mixin merges after looking for targets.
// It makes Mixin call PolydiumMixinPlugin.postApply for this class.
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
}
