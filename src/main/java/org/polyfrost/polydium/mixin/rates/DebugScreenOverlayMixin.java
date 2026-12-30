package org.polyfrost.polydium.mixin.rates;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.jspecify.annotations.Nullable;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.RateLimit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

// Ported from awruff's FPS mod with permission
@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayMixin {
    @Unique
    private final RateLimit polydium$gameInfoLimit = new RateLimit();

    @Unique
    private final RateLimit polydium$systemInfoLimit = new RateLimit();

    @Unique
    private @Nullable List<String> polydium$gameInfo;

    @Unique
    private @Nullable List<String> polydium$systemInfo;

    // The callers add lines to the returned list.
    @AllowInjector.OriginalCall(reason = "Returns the lines the original, with every other mod's changes, built last time")
    @WrapMethod(method = "getGameInfo")
    private List<String> polydium$limitGameInfo(Operation<List<String>> original) {
        int rate = PolydiumConfig.INSTANCE.debugRate;
        if (rate >= PolydiumConfig.DEBUG_RATE_MAX) return original.call();
        List<String> info = this.polydium$gameInfo;
        if (this.polydium$gameInfoLimit.due(rate, PolydiumConfig.DEBUG_RATE_MAX) || info == null) {
            info = original.call();
            this.polydium$gameInfo = info;
        }
        return new ArrayList<>(info);
    }

    @AllowInjector.OriginalCall(reason = "Returns the lines the original, with every other mod's changes, built last time")
    @WrapMethod(method = "getSystemInfo")
    private List<String> polydium$limitSystemInfo(Operation<List<String>> original) {
        int rate = PolydiumConfig.INSTANCE.debugRate;
        if (rate >= PolydiumConfig.DEBUG_RATE_MAX) return original.call();
        List<String> info = this.polydium$systemInfo;
        if (this.polydium$systemInfoLimit.due(rate, PolydiumConfig.DEBUG_RATE_MAX) || info == null) {
            info = original.call();
            this.polydium$systemInfo = info;
        }
        return new ArrayList<>(info);
    }
}
