package org.polyfrost.polydium.mixin.scoreboard;

import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ScoreboardScore;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mixin(Scoreboard.class)
public abstract class ScoreboardMixin {
    @Unique
    private final Map<ScoreboardObjective, Map<String, ScoreboardScore>> polydium$scoresByObjective = new HashMap<>();

    @Inject(method = "getScore", at = @At("RETURN"))
    private void polydium$indexScore(String owner, ScoreboardObjective objective, CallbackInfoReturnable<ScoreboardScore> cir) {
        polydium$scoresByObjective.computeIfAbsent(objective, o -> new HashMap<>()).putIfAbsent(owner, cir.getReturnValue());
    }

    @Inject(method = "getScores(Lnet/minecraft/scoreboard/ScoreboardObjective;)Ljava/util/Collection;", at = @At("HEAD"), cancellable = true)
    private void polydium$indexedScores(ScoreboardObjective objective, CallbackInfoReturnable<Collection<ScoreboardScore>> cir) {
        Map<String, ScoreboardScore> scores = polydium$scoresByObjective.get(objective);
        List<ScoreboardScore> list = scores == null ? new ArrayList<>() : new ArrayList<>(scores.values());
        list.sort(ScoreboardScore.COMPARATOR);
        cir.setReturnValue(list);
    }

    @Inject(method = "removeScore", at = @At("HEAD"))
    private void polydium$unindexScore(String owner, ScoreboardObjective objective, CallbackInfo ci) {
        if (objective == null) {
            polydium$scoresByObjective.values().removeIf(scores -> scores.remove(owner) != null && scores.isEmpty());
        } else {
            Map<String, ScoreboardScore> scores = polydium$scoresByObjective.get(objective);
            if (scores != null && scores.remove(owner) != null && scores.isEmpty()) {
                polydium$scoresByObjective.remove(objective);
            }
        }
    }

    @Inject(method = "removeObjective", at = @At("HEAD"))
    private void polydium$unindexObjective(ScoreboardObjective objective, CallbackInfo ci) {
        polydium$scoresByObjective.remove(objective);
    }
}
