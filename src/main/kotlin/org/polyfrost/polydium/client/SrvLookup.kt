package org.polyfrost.polydium.client

import net.fabricmc.loader.api.FabricLoader
import org.apache.logging.log4j.LogManager
import java.util.function.BiConsumer

object SrvLookup {
    @JvmField
    val DEFERRED: ThreadLocal<Array<String?>> = ThreadLocal()

    private val AVAILABLE = probe()

    @JvmStatic
    fun available(): Boolean = AVAILABLE

    @JvmStatic
    fun resolve(host: String, done: BiConsumer<String, Int>) {
        NettySrv.resolve(host, done)
    }

    private fun probe(): Boolean {
        if (!FabricLoader.getInstance().isModLoaded("sarcio")) {
            return false
        }
        return try {
            NettySrv.init()
            true
        } catch (t: Throwable) {
            LogManager.getLogger("Polydium").warn("Sarcio DNS resolver unavailable, using vanilla SRV lookup", t)
            false
        }
    }
}
