package org.polyfrost.polydium.mixin.toggle;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import org.polyfrost.polydium.PolydiumConfig;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    @WrapMethod(method = "render(Lnet/minecraft/world/level/block/entity/BlockEntity;FI)V")
    private void polydium$inline$hideBlockEntities(BlockEntity blockEntity, float tickDelta, int blockMiningProgress, Operation<Void> original) {
        PolydiumConfig config = PolydiumConfig.INSTANCE;
        // A nonnegative mining progress is the crack overlay pass for chests.
        if (config.renderBlockEntities && (blockMiningProgress < 0 || config.renderBlockBreaking)) original.call(blockEntity, tickDelta, blockMiningProgress);
    }
}
