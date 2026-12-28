package org.polyfrost.polydium.mixin.firework;

import net.minecraft.entity.FireworksEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FireworksEntity.class)
public abstract class FireworksEntityMixin extends Entity {
    @Unique
    private static final double MAX_SPEED_SQ = 64.0 * 64.0;

    protected FireworksEntityMixin(Level level) {
        super(level);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void polydium$removeRunaway(CallbackInfo ci) {
        if (this.world.isClient
                && this.velocityX * this.velocityX + this.velocityY * this.velocityY + this.velocityZ * this.velocityZ > MAX_SPEED_SQ) {
            this.remove();
        }
    }
}
