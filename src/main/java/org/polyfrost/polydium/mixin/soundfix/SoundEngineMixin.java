package org.polyfrost.polydium.mixin.soundfix;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "io.github.moehreag.soundfix.sounds.SoundEngine", remap = false)
public abstract class SoundEngineMixin {
    @Unique
    private static final long POLYDIUM$RETRY_NANOS = 5_000_000_000L;

    @Shadow
    private boolean loaded;

    @Unique
    private boolean polydium$failed;

    @Unique
    private long polydium$failedAt;

    @Inject(method = "reload", at = @At("RETURN"), require = 0, expect = 0)
    private void polydium$noteFailedReload(CallbackInfo ci) {
        this.polydium$failed = !this.loaded;
        this.polydium$failedAt = System.nanoTime();
    }

    // After a failed open the engine keeps polling the closed device, which reads as lost on every tick.
    // Each of those checks also lists all audio devices, so the whole check waits and not only the reload.
    @Inject(method = "shouldChangeDevice", at = @At("HEAD"), cancellable = true, order = 1100, require = 0, expect = 0)
    private void polydium$waitAfterFailure(CallbackInfoReturnable<Boolean> cir) {
        if (this.polydium$failed && !this.loaded && System.nanoTime() - this.polydium$failedAt < POLYDIUM$RETRY_NANOS) cir.setReturnValue(false);
    }
}
