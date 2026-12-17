package org.polyfrost.polydium.early;

import com.llamalad7.mixinextras.utils.MixinInternals;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.ext.IExtension;
import org.spongepowered.asm.mixin.transformer.ext.ITargetClassContext;

import java.util.List;

abstract class LateExtension implements IExtension {
    @Override
    public boolean checkActive(MixinEnvironment environment) {
        return true;
    }

    // MixinExtras applies its late injectors and sugar in postApply, and registers its extensions whenever its service
    // takes over, which can happen after ours were registered
    @Override
    public void preApply(ITargetClassContext context) {
        synchronized (LateExtension.class) {
            List<IExtension> active = MixinInternals.getExtensions().getActiveExtensions();
            for (int i = active.indexOf(this) + 1; i < active.size(); i++) {
                if (active.get(i).getClass().getName().contains("mixinextras")) {
                    MixinInternals.unregisterExtension(this);
                    MixinInternals.registerExtension(this);
                    return;
                }
            }
        }
    }

    @Override
    public void export(MixinEnvironment env, String name, boolean force, ClassNode classNode) {
    }
}
