package org.polyfrost.polydium.mixin;

import com.llamalad7.mixinextras.utils.MixinInternals;
import java.io.IOException;
import org.objectweb.asm.tree.ClassNode;
import org.polyfrost.mixin.PolyfrostMixinPlugin;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.early.OperationInliner;
import org.spongepowered.asm.service.MixinService;

public class PolydiumMixinPlugin extends PolyfrostMixinPlugin {
    private static final String PACKAGE = "org.polyfrost.polydium.mixin.";

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (!super.shouldApplyMixin(targetClassName, mixinClassName)) return false;
        PolydiumConfig config = PolydiumConfig.INSTANCE;
        String feature = mixinClassName.substring(PACKAGE.length(), mixinClassName.indexOf('.', PACKAGE.length()));
        return switch (feature) {
            case "particle" -> config.particleCollision;
            case "entity" -> config.entityBlockCaching;
            case "world" -> config.particleCollision || config.entityBlockCaching;
            case "hud" -> config.hudCaching;
            case "srv" -> config.connectSrvLookup;
            case "limiter" -> config.preciseFrameLimiter;
            case "border" -> config.worldBorderCaching;
            case "tick" -> config.tickCulling;
            case "hologram" -> config.hologramFastPath;
            case "shadow" -> config.entityShadowCache;
            case "glmirror" -> config.glStateMirror && !classExists("dev.rdh.argentum.impl.render.GlStateMirror");
            case "mainloop" -> config.mainLoopSavings;
            case "lighting" -> config.lightingStateCache;
            case "tablist" -> config.tabListCaching;
            case "emptyparticles" -> config.skipEmptyParticles;
            case "guiscale" -> config.guiScaleCaching;
            case "directrendering" -> hasBooleanField("dev.rdh.argentum.impl.config.ArgentumConfig", "directRendering");
            case "postpass" -> config.postPassSavings;
            case "endsky" -> config.endSkyBatching;
            case "vignette" -> config.skipEmptyVignette;
            case "soundfix" -> config.soundReloadBackoff && hasBooleanField("io.github.moehreag.soundfix.sounds.SoundEngine", "loaded");
            case "namestrip" -> config.nameStripFastPath;
            case "itemphysic" -> classExists("xyz.tryfle.oitemphysic.mixin.ItemEntityRendererMixin");
            default -> true;
        };
    }

    private static boolean classExists(String name) {
        try {
            MixinService.getService().getBytecodeProvider().getClassNode(name);
            return true;
        } catch (ClassNotFoundException | IOException e) {
            return false;
        }
    }

    private static boolean hasBooleanField(String className, String field) {
        try {
            ClassNode node = MixinService.getService().getBytecodeProvider().getClassNode(className);
            return node.fields.stream().anyMatch(f -> f.name.equals(field) && f.desc.equals("Z"));
        } catch (ClassNotFoundException | IOException e) {
            return false;
        }
    }

    @Override
    public void onLoad(String mixinPackage) {
        super.onLoad(mixinPackage);
        MixinInternals.registerExtension(new OperationInliner("inline"));
    }
}
