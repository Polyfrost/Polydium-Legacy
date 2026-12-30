package org.polyfrost.polydium.mixin.mainloop;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.twitch.TwitchStream;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.ShownFrames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Unique
    private static final long LISTENER_INTERVAL_NANOS = 10_000_000L;

    @Unique
    private long polydium$lastListenerUpdate = System.nanoTime() - LISTENER_INTERVAL_NANOS;

    @Unique
    private @Nullable LocalPlayer polydium$wallPlayer;

    @Unique
    private int polydium$wallTick;

    @Unique
    private double polydium$wallX, polydium$wallY, polydium$wallZ;

    @Unique
    private boolean polydium$inWall;

    // Every update queues two commands and interrupts the sound thread.
    @WrapWithCondition(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundManager;updateListener(Lnet/minecraft/world/entity/player/Player;F)V"))
    private boolean polydium$limitListenerUpdates(SoundManager soundManager, @Nullable Player player, float tickDelta) {
        // A skipped frame must not use up the interval.
        if (ShownFrames.skips(PolydiumConfig.INSTANCE.soundOnShownFrames)) return false;
        long now = System.nanoTime();
        if (now - this.polydium$lastListenerUpdate < LISTENER_INTERVAL_NANOS) return false;
        this.polydium$lastListenerUpdate = now;
        return true;
    }

    // the cached player is compared by instance
    @SuppressWarnings("ReferenceEquality")
    @WrapOperation(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isInWall()Z"))
    private boolean polydium$inWallOncePerTick(LocalPlayer player, Operation<Boolean> original) {
        // A skipped check must not be cached for the next shown frame.
        if (ShownFrames.skips(PolydiumConfig.INSTANCE.inWallOnShownFrames)) return false;
        if (player != this.polydium$wallPlayer || player.tickCount != this.polydium$wallTick
                || player.x != this.polydium$wallX || player.y != this.polydium$wallY || player.z != this.polydium$wallZ) {
            this.polydium$inWall = original.call(player);
            this.polydium$wallPlayer = player;
            this.polydium$wallTick = player.tickCount;
            this.polydium$wallX = player.x;
            this.polydium$wallY = player.y;
            this.polydium$wallZ = player.z;
        }
        return this.polydium$inWall;
    }

    // The cached player holds the old world, so drop it when the world goes away.
    @Inject(method = "setWorld(Lnet/minecraft/client/multiplayer/ClientLevel;Ljava/lang/String;)V", at = @At("HEAD"))
    private void polydium$forgetWallPlayer(CallbackInfo ci) {
        this.polydium$wallPlayer = null;
    }

    // The Twitch integration no longer works, but its overlay still pays for a GUI setup and a depth clear.
    @WrapWithCondition(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderStreamOverlay(F)V"))
    private boolean polydium$skipStreamOverlay(GameRenderer renderer, float tickDelta) {
        return false;
    }

    @WrapWithCondition(method = "runGame", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/twitch/TwitchStream;update()V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/twitch/TwitchStream;submit()V")
    }, require = 2)
    private boolean polydium$skipStreamUpdates(TwitchStream stream) {
        return false;
    }
}
