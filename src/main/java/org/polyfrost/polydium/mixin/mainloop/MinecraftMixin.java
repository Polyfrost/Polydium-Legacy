package org.polyfrost.polydium.mixin.mainloop;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.sound.system.SoundManager;
import net.minecraft.client.twitch.TwitchStream;
import net.minecraft.entity.living.player.PlayerEntity;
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
    private LocalClientPlayerEntity polydium$wallPlayer;

    @Unique
    private int polydium$wallTick;

    @Unique
    private double polydium$wallX, polydium$wallY, polydium$wallZ;

    @Unique
    private boolean polydium$inWall;

    // Every update queues two commands and interrupts the sound thread.
    @WrapWithCondition(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sound/system/SoundManager;updateListener(Lnet/minecraft/entity/living/player/PlayerEntity;F)V"))
    private boolean polydium$limitListenerUpdates(SoundManager soundManager, PlayerEntity player, float tickDelta) {
        long now = System.nanoTime();
        if (now - this.polydium$lastListenerUpdate < LISTENER_INTERVAL_NANOS) return false;
        this.polydium$lastListenerUpdate = now;
        return true;
    }

    @WrapOperation(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/living/player/LocalClientPlayerEntity;isInWall()Z"))
    private boolean polydium$inWallOncePerTick(LocalClientPlayerEntity player, Operation<Boolean> original) {
        if (player != this.polydium$wallPlayer || player.ticks != this.polydium$wallTick
                || player.x != this.polydium$wallX || player.y != this.polydium$wallY || player.z != this.polydium$wallZ) {
            this.polydium$inWall = original.call(player);
            this.polydium$wallPlayer = player;
            this.polydium$wallTick = player.ticks;
            this.polydium$wallX = player.x;
            this.polydium$wallY = player.y;
            this.polydium$wallZ = player.z;
        }
        return this.polydium$inWall;
    }

    // The cached player holds the old world, so drop it when the world goes away.
    @Inject(method = "setWorld(Lnet/minecraft/client/world/ClientWorld;Ljava/lang/String;)V", at = @At("HEAD"))
    private void polydium$forgetWallPlayer(CallbackInfo ci) {
        this.polydium$wallPlayer = null;
    }

    // The Twitch integration no longer works, but its overlay still pays for a GUI setup and a depth clear.
    @WrapWithCondition(method = "runGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;renderStreamOverlay(F)V"))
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
