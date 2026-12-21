package org.polyfrost.polydium.mixin.toggle;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import org.polyfrost.polydium.PolydiumConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    @Inject(method = "render(Lnet/minecraft/block/entity/BlockEntity;FI)V", at = @At("HEAD"), cancellable = true)
    private void polydium$hideBlockEntities(BlockEntity blockEntity, float tickDelta, int blockMiningProgress, CallbackInfo ci) {
        if (!PolydiumConfig.INSTANCE.renderBlockEntities) ci.cancel();
    }
}
