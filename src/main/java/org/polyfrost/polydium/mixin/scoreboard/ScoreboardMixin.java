package org.polyfrost.polydium.mixin.scoreboard;

import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ScoreboardScore;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Mixin(Scoreboard.class)
public abstract class ScoreboardMixin {
    @Shadow
    @Final
    private Map<String, Map<ScoreboardObjective, ScoreboardScore>> scores;

    @Unique
    private final Map<ScoreboardObjective, Map<String, ScoreboardScore>> polydium$scoresByObjective = new HashMap<>();

    @Inject(method = "getScore", at = @At("RETURN"))
    private void polydium$indexScore(String owner, ScoreboardObjective objective, CallbackInfoReturnable<ScoreboardScore> cir) {
        polydium$scoresByObjective.computeIfAbsent(objective, o -> new HashMap<>()).put(owner, cir.getReturnValue());
    }

    @Inject(method = "getScores(Lnet/minecraft/scoreboard/ScoreboardObjective;)Ljava/util/Collection;", at = @At("HEAD"), cancellable = true)
    private void polydium$indexedScores(ScoreboardObjective objective, CallbackInfoReturnable<Collection<ScoreboardScore>> cir) {
        List<ScoreboardScore> list = new ArrayList<>();
        Map<String, ScoreboardScore> indexed = polydium$scoresByObjective.get(objective);
        if (indexed != null) {
            for (Iterator<Map.Entry<String, ScoreboardScore>> it = indexed.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<String, ScoreboardScore> entry = it.next();
                Map<ScoreboardObjective, ScoreboardScore> owned = scores.get(entry.getKey());
                if (owned != null && owned.get(objective) == entry.getValue()) {
                    list.add(entry.getValue());
                } else {
                    it.remove();
                }
            }
        }
        list.sort(ScoreboardScore.COMPARATOR);
        cir.setReturnValue(list);
    }

    @Inject(method = "removeScore", at = @At("HEAD"))
    private void polydium$unindexScore(String owner, ScoreboardObjective objective, CallbackInfo ci) {
        if (objective == null) {
            Map<ScoreboardObjective, ScoreboardScore> owned = scores.get(owner);
            if (owned != null) {
                for (ScoreboardObjective ownedObjective : owned.keySet()) {
                    polydium$unindex(owner, ownedObjective);
                }
            }
        } else {
            polydium$unindex(owner, objective);
        }
    }

    @Unique
    private void polydium$unindex(String owner, ScoreboardObjective objective) {
        Map<String, ScoreboardScore> indexed = polydium$scoresByObjective.get(objective);
        if (indexed != null && indexed.remove(owner) != null && indexed.isEmpty()) {
            polydium$scoresByObjective.remove(objective);
        }
    }

    @Inject(method = "removeObjective", at = @At("HEAD"))
    private void polydium$unindexObjective(ScoreboardObjective objective, CallbackInfo ci) {
        polydium$scoresByObjective.remove(objective);
    }
}
