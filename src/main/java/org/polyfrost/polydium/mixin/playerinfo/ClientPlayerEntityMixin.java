package org.polyfrost.polydium.mixin.playerinfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.UUID;
import net.minecraft.client.entity.living.player.ClientPlayerEntity;
import net.minecraft.client.network.PlayerInfo;
import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import org.polyfrost.polydium.client.PlayerListRevision;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    @Unique
    private ClientPlayNetworkHandler polydium$infoSource;

    @Unique
    private int polydium$infoRevision;

    @Unique
    private PlayerInfo polydium$info;

    // Vanilla's own cached field never notices that a player left the tab list, so it cannot be used here.
    @WrapOperation(method = "isSpectator", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/handler/ClientPlayNetworkHandler;getOnlinePlayer(Ljava/util/UUID;)Lnet/minecraft/client/network/PlayerInfo;"))
    private PlayerInfo polydium$reuseInfo(ClientPlayNetworkHandler handler, UUID id, Operation<PlayerInfo> original) {
        int revision = PlayerListRevision.current;
        if (handler == null || handler != this.polydium$infoSource || revision != this.polydium$infoRevision) {
            this.polydium$info = original.call(handler, id);
            this.polydium$infoSource = handler;
            this.polydium$infoRevision = revision;
        }
        return this.polydium$info;
    }
}
