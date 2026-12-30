package org.polyfrost.polydium.mixin.tablist;

import com.google.common.collect.Ordering;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.RateLimit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
    @Unique
    private @Nullable Iterable<PlayerInfo> polydium$players;

    @Unique
    private @Nullable List<PlayerInfo> polydium$sorted;

    @Unique
    private final RateLimit polydium$sortLimit = new RateLimit();

    // the player collection is compared by instance
    @SuppressWarnings("ReferenceEquality")
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Ordering;sortedCopy(Ljava/lang/Iterable;)Ljava/util/List;", remap = false))
    private List<PlayerInfo> polydium$reuseSortedPlayers(Ordering<PlayerInfo> ordering, Iterable<PlayerInfo> players, Operation<List<PlayerInfo>> original) {
        List<PlayerInfo> sorted = this.polydium$sorted;
        if (this.polydium$sortLimit.due(PolydiumConfig.INSTANCE.tabListRate, PolydiumConfig.TAB_LIST_RATE_MAX) || sorted == null || players != this.polydium$players
                || (players instanceof Collection<?> collection && collection.size() != sorted.size())) {
            sorted = original.call(ordering, players);
            this.polydium$sorted = sorted;
            this.polydium$players = players;
        }
        return sorted;
    }

    @Inject(method = "reset", at = @At("HEAD"))
    private void polydium$forgetPlayers(CallbackInfo ci) {
        this.polydium$players = null;
        this.polydium$sorted = null;
    }
}
