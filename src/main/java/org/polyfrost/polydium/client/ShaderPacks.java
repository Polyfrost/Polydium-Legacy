package org.polyfrost.polydium.client;

import java.util.function.BooleanSupplier;
import net.fabricmc.loader.api.FabricLoader;

public final class ShaderPacks {
    private ShaderPacks() {
    }

    public static boolean active() {
        return FabricLoader.getInstance().getObjectShare().get("cera:shaders") instanceof BooleanSupplier active && active.getAsBoolean();
    }
}
