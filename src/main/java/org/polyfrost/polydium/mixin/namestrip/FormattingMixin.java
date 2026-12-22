package org.polyfrost.polydium.mixin.namestrip;

import net.minecraft.text.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Formatting.class)
public abstract class FormattingMixin {
    @Inject(method = "strip", at = @At("HEAD"), cancellable = true)
    private static void polydium$skipPlainText(String text, CallbackInfoReturnable<String> cir) {
        if (text != null && text.indexOf('\u00a7') < 0) cir.setReturnValue(text);
    }
}
