package org.polyfrost.polydium.mixin.namestrip;

import net.minecraft.ChatFormatting;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatFormatting.class)
public abstract class FormattingMixin {
    @Inject(method = "stripFormatting", at = @At("HEAD"), cancellable = true, order = 1100)
    private static void polydium$skipPlainText(@Nullable String text, CallbackInfoReturnable<String> cir) {
        if (text != null && text.indexOf('\u00a7') < 0) cir.setReturnValue(text);
    }
}
