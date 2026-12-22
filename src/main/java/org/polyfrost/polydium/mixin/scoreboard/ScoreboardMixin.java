package org.polyfrost.polydium.mixin.scoreboard;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Objective;
import net.minecraft.scoreboard.ScoreboardScore;
import org.jspecify.annotations.Nullable;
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
    private Map<String, Map<Objective, ScoreboardScore>> scores;

    @Unique
    private final Map<Objective, Map<String, ScoreboardScore>> polydium$scoresByObjective = new HashMap<>();

    @Inject(method = "getScore", at = @At("RETURN"))
    private void polydium$indexScore(String owner, Objective objective, CallbackInfoReturnable<ScoreboardScore> cir) {
        polydium$scoresByObjective.computeIfAbsent(objective, o -> new HashMap<>()).put(owner, cir.getReturnValue());
    }

    // an index entry is stale once its score object was replaced
    @SuppressWarnings("ReferenceEquality")
    @WrapMethod(method = "getScores(Lnet/minecraft/world/scores/Objective;)Ljava/util/Collection;")
    private Collection<ScoreboardScore> polydium$inline$indexedScores(Objective objective, Operation<Collection<ScoreboardScore>> original) {
        Map<String, ScoreboardScore> indexed = polydium$scoresByObjective.get(objective);
        if (indexed == null) {
            // getScore indexes every score it creates, so this vanilla scan over all owners only runs for empty objectives
            return original.call(objective);
        }
        List<ScoreboardScore> list = new ArrayList<>();
        for (Iterator<Map.Entry<String, ScoreboardScore>> it = indexed.entrySet().iterator(); it.hasNext();) {
            Map.Entry<String, ScoreboardScore> entry = it.next();
            Map<Objective, ScoreboardScore> owned = scores.get(entry.getKey());
            if (owned != null && owned.get(objective) == entry.getValue()) {
                list.add(entry.getValue());
            } else {
                it.remove();
            }
        }
        list.sort(ScoreboardScore.COMPARATOR);
        return list;
    }

    @Inject(method = "removeScore", at = @At("HEAD"))
    private void polydium$unindexScore(String owner, @Nullable Objective objective, CallbackInfo ci) {
        if (objective == null) {
            Map<Objective, ScoreboardScore> owned = scores.get(owner);
            if (owned != null) {
                for (Objective ownedObjective : owned.keySet()) {
                    polydium$unindex(owner, ownedObjective);
                }
            }
        } else {
            polydium$unindex(owner, objective);
        }
    }

    @Unique
    private void polydium$unindex(String owner, Objective objective) {
        Map<String, ScoreboardScore> indexed = polydium$scoresByObjective.get(objective);
        if (indexed != null && indexed.remove(owner) != null && indexed.isEmpty()) {
            polydium$scoresByObjective.remove(objective);
        }
    }

    @Inject(method = "removeObjective", at = @At("HEAD"))
    private void polydium$unindexObjective(Objective objective, CallbackInfo ci) {
        polydium$scoresByObjective.remove(objective);
    }
}
