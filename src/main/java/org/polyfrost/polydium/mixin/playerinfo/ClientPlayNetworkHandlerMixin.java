package org.polyfrost.polydium.mixin.playerinfo;

import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import org.polyfrost.polydium.client.PlayerListRevision;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
    // The packet first arrives on the network thread, which throws before it gets here.
    @Inject(method = "handlePlayerInfo", at = @At("RETURN"))
    private void polydium$playerListChanged(CallbackInfo ci) {
        PlayerListRevision.current++;
    }
}
