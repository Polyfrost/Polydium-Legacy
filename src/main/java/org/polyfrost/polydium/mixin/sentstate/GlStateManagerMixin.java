package org.polyfrost.polydium.mixin.sentstate;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.platform.GlStateManager;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.SentState;
import org.polyfrost.polydium.client.ShaderPacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Ported from awruff's FPS mod with permission
@Mixin(GlStateManager.class)
public abstract class GlStateManagerMixin {
    @WrapWithCondition(method = "viewport", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glViewport(IIII)V", remap = false))
    private static boolean polydium$viewportOnChange(int x, int y, int width, int height) {
        // Tracked while the option is off too, so turning it on mid-frame starts from the right viewport.
        boolean changed = SentState.viewportChanged(x, y, width, height);
        return changed || !PolydiumConfig.INSTANCE.onlySendChanges || ShaderPacks.active();
    }
}
