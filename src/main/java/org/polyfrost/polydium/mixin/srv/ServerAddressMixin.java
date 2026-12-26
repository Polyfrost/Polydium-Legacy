package org.polyfrost.polydium.mixin.srv;

import net.minecraft.client.network.ServerAddress;
import org.polyfrost.polydium.client.SrvLookup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerAddress.class)
public abstract class ServerAddressMixin {
    @Inject(method = "parseAddress", at = @At("HEAD"), cancellable = true)
    private static void polydium$deferSrvLookup(String address, CallbackInfoReturnable<String[]> cir) {
        String[] deferred = SrvLookup.DEFERRED.get();
        if (deferred == null) {
            return;
        }
        deferred[0] = address;
        cir.setReturnValue(new String[]{address, "25565"});
    }
}
