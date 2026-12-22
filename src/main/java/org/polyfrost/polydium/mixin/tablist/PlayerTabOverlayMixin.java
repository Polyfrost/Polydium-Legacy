package org.polyfrost.polydium.mixin.tablist;

import com.google.common.collect.Ordering;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
    @Unique
    private static final long SORT_INTERVAL_NANOS = 250_000_000L;

    @Unique
    private @Nullable Iterable<PlayerInfo> polydium$players;

    @Unique
    private @Nullable List<PlayerInfo> polydium$sorted;

    @Unique
    private long polydium$lastSort;

    // the player collection is compared by instance
    @SuppressWarnings("ReferenceEquality")
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Ordering;sortedCopy(Ljava/lang/Iterable;)Ljava/util/List;", remap = false))
    private List<PlayerInfo> polydium$reuseSortedPlayers(Ordering<PlayerInfo> ordering, Iterable<PlayerInfo> players, Operation<List<PlayerInfo>> original) {
        long now = System.nanoTime();
        List<PlayerInfo> sorted = this.polydium$sorted;
        if (sorted == null || players != this.polydium$players || now - this.polydium$lastSort >= SORT_INTERVAL_NANOS
                || (players instanceof Collection<?> collection && collection.size() != sorted.size())) {
            sorted = original.call(ordering, players);
            this.polydium$sorted = sorted;
            this.polydium$players = players;
            this.polydium$lastSort = now;
        }
        return sorted;
    }

    @Inject(method = "reset", at = @At("HEAD"))
    private void polydium$forgetPlayers(CallbackInfo ci) {
        this.polydium$players = null;
        this.polydium$sorted = null;
    }
}
