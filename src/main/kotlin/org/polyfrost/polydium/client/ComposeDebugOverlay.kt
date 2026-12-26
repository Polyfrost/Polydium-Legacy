package org.polyfrost.polydium.client

import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.gui.components.DebugScreenOverlay
import org.apache.logging.log4j.LogManager
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType

internal object ComposeDebugOverlay {
    private val DEFER = find()

    @JvmStatic
    fun defer(overlay: DebugScreenOverlay) {
        if (DEFER == null) return
        try {
            DEFER.invoke(overlay)
        } catch (t: Throwable) {
            LogManager.getLogger("Polydium").error("Could not hand F3 to PolyCompose", t)
        }
    }

    private fun find(): MethodHandle? {
        if (!FabricLoader.getInstance().isModLoaded("polycompose")) return null
        return try {
            val host = Class.forName("org.polyfrost.compose.minecraft.render.gl.GlHost")
            val instance = host.getField("INSTANCE").get(null)
            MethodHandles.publicLookup()
                .findVirtual(host, "deferDebugScreen", MethodType.methodType(Boolean::class.java, DebugScreenOverlay::class.java))
                .bindTo(instance)
        } catch (e: ReflectiveOperationException) {
            unavailable(e)
        } catch (e: LinkageError) {
            unavailable(e)
        }
    }

    private fun unavailable(e: Throwable): MethodHandle? {
        LogManager.getLogger("Polydium").warn("PolyCompose F3 hand-off unavailable", e)
        return null
    }
}
