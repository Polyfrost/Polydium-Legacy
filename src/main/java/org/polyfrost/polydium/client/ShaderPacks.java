package org.polyfrost.polydium.client;

import java.util.function.BooleanSupplier;
import net.fabricmc.loader.api.FabricLoader;

public final class ShaderPacks {
    private static final boolean OLD_CERA = FabricLoader.getInstance().isModLoaded("cera");

    private ShaderPacks() {
    }

    public static boolean active() {
        if (FabricLoader.getInstance().getObjectShare().get("cera:shaders") instanceof BooleanSupplier active) return active.getAsBoolean();
        // Cera before 1.1.0 has shader packs but does not say whether one is on.
        return OLD_CERA;
    }
}
