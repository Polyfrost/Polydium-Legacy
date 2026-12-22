package org.polyfrost.polydium.mixin;

import com.llamalad7.mixinextras.utils.MixinInternals;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.early.OperationInliner;
import org.polyfrost.polydium.vulkan.bridge.VulkanLauncher;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

public class PolydiumMixinPlugin implements IMixinConfigPlugin {
    private static final String PACKAGE = "org.polyfrost.polydium.mixin.";
    private static boolean vulkan;

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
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
            case "glmirror" -> config.glStateMirror && !vulkan && !classExists("dev.rdh.argentum.impl.render.GlStateMirror");
            case "mainloop" -> config.mainLoopSavings;
            case "lighting" -> config.lightingStateCache;
            case "tablist" -> config.tabListCaching;
            case "emptyparticles" -> config.skipEmptyParticles;
            case "guiscale" -> config.guiScaleCaching;
            // Crash recovery and the prompt that offers Vulkan also have to work on OpenGL.
            case "vulkan" -> vulkan || mixinClassName.endsWith(".MinecraftMixin");
            case "directrendering" -> argentumHasPrimitiveDirectRendering();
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

    private static boolean argentumHasPrimitiveDirectRendering() {
        try {
            ClassNode node = MixinService.getService().getBytecodeProvider()
                    .getClassNode("dev.rdh.argentum.impl.config.ArgentumConfig");
            return node.fields.stream().anyMatch(f -> f.name.equals("directRendering") && f.desc.equals("Z"));
        } catch (ClassNotFoundException | IOException e) {
            return false;
        }
    }

    @Override
    public void onLoad(String mixinPackage) {
        MixinInternals.registerExtension(new OperationInliner("inline"));
        VulkanLauncher.install();
        vulkan = VulkanLauncher.active();
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
