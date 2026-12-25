package org.polyfrost.polydium.mixin;

import com.llamalad7.mixinextras.utils.MixinInternals;
import java.io.IOException;
import org.apache.logging.log4j.LogManager;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.polyfrost.mixin.PolyfrostMixinPlugin;
import org.polyfrost.polydium.PolydiumConfig;
import org.polyfrost.polydium.client.ItemYawMap;
import org.polyfrost.polydium.early.OperationInliner;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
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

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        super.postApply(targetClassName, targetClass, mixinClassName, mixinInfo);
        if (mixinClassName.startsWith("itemphysic.", PACKAGE.length()) && !capItemYaws(targetClass)) {
            LogManager.getLogger("Polydium").warn("Could not limit how many item angles O-ItemPhysicLite keeps, so its memory use will grow with every dropped item");
        }
    }

    // O-ItemPhysicLite keeps one angle per item in this map, and never removes the angles of items that are gone
    private static boolean capItemYaws(ClassNode renderer) {
        for (MethodNode method : renderer.methods) {
            if (!method.name.equals("<init>")) continue;
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof FieldInsnNode field && field.getOpcode() == Opcodes.PUTFIELD
                        && field.name.equals("oitemphysic$groundYaws") && field.desc.equals("Ljava/util/Map;")) {
                    String map = Type.getInternalName(ItemYawMap.class);
                    InsnList replacement = new InsnList();
                    replacement.add(new InsnNode(Opcodes.POP));
                    replacement.add(new TypeInsnNode(Opcodes.NEW, map));
                    replacement.add(new InsnNode(Opcodes.DUP));
                    replacement.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, map, "<init>", "()V", false));
                    method.instructions.insertBefore(field, replacement);
                    return true;
                }
            }
        }
        return false;
    }
}
