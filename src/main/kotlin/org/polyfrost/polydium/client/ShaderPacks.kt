package org.polyfrost.polydium.client

import net.fabricmc.loader.api.FabricLoader
import java.util.function.BooleanSupplier

object ShaderPacks {
    private val OLD_CERA = FabricLoader.getInstance().isModLoaded("cera")

    @JvmStatic
    fun active(): Boolean {
        val active = FabricLoader.getInstance().objectShare.get("cera:shaders")
        if (active is BooleanSupplier) return active.asBoolean
        // Cera before 1.1.0 has shader packs but does not say whether one is on.
        return OLD_CERA
    }
}
