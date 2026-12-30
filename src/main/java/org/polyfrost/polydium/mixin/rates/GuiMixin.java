package org.polyfrost.polydium.mixin.rates;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Collection;
import net.minecraft.client.gui.Gui;
import net.minecraft.scoreboard.ScoreboardScore;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.RateLimit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

// Ported from awruff's FPS mod with permission
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Unique
    private final RateLimit polydium$sidebarLimit = new RateLimit();

    @Unique
    private @Nullable Objective polydium$objective;

    @Unique
    private @Nullable Collection<ScoreboardScore> polydium$scores;

    // the objective is compared by instance
    @SuppressWarnings("ReferenceEquality")
    @WrapOperation(method = "renderScoreboardObjective", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/scores/Scoreboard;getScores(Lnet/minecraft/world/scores/Objective;)Ljava/util/Collection;"))
    private Collection<ScoreboardScore> polydium$limitSidebar(Scoreboard scoreboard, Objective objective, Operation<Collection<ScoreboardScore>> original) {
        int rate = PolydiumConfig.INSTANCE.sidebarRate;
        if (rate >= PolydiumConfig.SIDEBAR_RATE_MAX) return original.call(scoreboard, objective);
        Collection<ScoreboardScore> scores = this.polydium$scores;
        if (this.polydium$sidebarLimit.due(rate, PolydiumConfig.SIDEBAR_RATE_MAX) || scores == null || objective != this.polydium$objective) {
            scores = original.call(scoreboard, objective);
            this.polydium$scores = scores;
            this.polydium$objective = objective;
        }
        return scores;
    }
}
