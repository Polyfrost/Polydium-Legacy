package org.polyfrost.polydium

import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import net.fabricmc.loader.api.FabricLoader
import org.apache.logging.log4j.LogManager
import java.io.IOException
import java.lang.reflect.Modifier
import java.nio.file.Files

// Gson saves the fields in this order.
class PolydiumConfig {
    @JvmField
    var earlyAcquire = true

    @JvmField
    var framesInFlight = 2

    @JvmField
    var particleCollision = true

    @JvmField
    var entityBlockCaching = true

    @JvmField
    var hudCaching = true

    @JvmField
    var hudFps = 60

    @JvmField
    var hudAutoDisable = true

    @JvmField
    var connectSrvLookup = true

    @JvmField
    var preciseFrameLimiter = true

    @JvmField
    var worldBorderCaching = true

    @JvmField
    var tickCulling = true

    @JvmField
    var hologramFastPath = true

    @JvmField
    var entityShadowCache = true

    @JvmField
    var lateInputPolling = true

    @JvmField
    var mainLoopSavings = true

    @JvmField
    var lightingStateCache = true

    @JvmField
    var tabListCaching = true

    @JvmField
    var skipEmptyParticles = true

    @JvmField
    var guiScaleCaching = true

    @JvmField
    var postPassSavings = true

    @JvmField
    var endSkyBatching = true

    @JvmField
    var skipEmptyVignette = true

    @JvmField
    var soundReloadBackoff = true

    @JvmField
    var nameStripFastPath = true

    @JvmField
    var lightmapRate = 20

    // The max values mean every frame, like vanilla.
    @JvmField
    var fogColorRate = FOG_COLOR_RATE_MAX

    @JvmField
    var windowCheckRate = WINDOW_CHECK_RATE_MAX

    @JvmField
    var lightingRate = LIGHTING_RATE_MAX

    @JvmField
    var debugRate = DEBUG_RATE_MAX

    @JvmField
    var tabListRate = 4

    @JvmField
    var sidebarRate = SIDEBAR_RATE_MAX

    @JvmField
    var displayDecoupler = false

    // 0 sends as many as the option allows, a few for every refresh of the display.
    @JvmField
    var shownFps = 0

    // 0 polls on every frame.
    @JvmField
    var inputPollRate = 500

    @JvmField
    var worldOnShownFrames = false

    @JvmField
    var guiOnShownFrames = false

    @JvmField
    var oneConfigOnShownFrames = false

    @JvmField
    var toastOnShownFrames = false

    @JvmField
    var postProcessOnShownFrames = false

    @JvmField
    var blitOnShownFrames = false

    @JvmField
    var argentumOnShownFrames = false

    @JvmField
    var pickOnShownFrames = false

    @JvmField
    var inWallOnShownFrames = false

    @JvmField
    var soundOnShownFrames = false

    @JvmField
    var skipYield = false

    @JvmField
    var shareClock = false

    @JvmField
    var onlySendChanges = false

    @JvmField
    var fpsCounter = false

    @JvmField
    var renderSky = true

    @JvmField
    var renderClouds = true

    @JvmField
    var renderWeather = true

    @JvmField
    var renderParticles = true

    @JvmField
    var renderNameTags = true

    @JvmField
    var renderEntities = true

    // In blocks. The max value means no limit, like vanilla.
    @JvmField
    var entityDistance = ENTITY_DISTANCE_MAX

    @JvmField
    var renderBlockEntities = true

    @JvmField
    var renderHand = true

    @JvmField
    var renderBlockOutline = true

    @JvmField
    var renderBlockBreaking = true

    @JvmField
    var renderWorldBorder = true

    @JvmField
    var renderHud = true

    @JvmField
    var directRenderingAutoValue: Boolean? = null

    @JvmField
    var directRenderingUserSet = false

    @Transient
    private var unknownKeys = JsonObject()

    fun save() {
        try {
            Files.createDirectories(PATH.parent)
            Files.newBufferedWriter(PATH).use { GSON.toJson(toJson(), it) }
        } catch (exception: IOException) {
            LOGGER.warn("Could not save Polydium config", exception)
        }
    }

    private fun toJson(): JsonObject {
        val json = GSON.toJsonTree(this).asJsonObject
        for ((key, value) in unknownKeys.entrySet()) {
            if (!json.has(key)) json.add(key, value)
        }
        return json
    }

    companion object {
        const val FOG_COLOR_RATE_MAX = 240
        const val WINDOW_CHECK_RATE_MAX = 60
        const val ENTITY_DISTANCE_MIN = 8
        const val ENTITY_DISTANCE_MAX = 128
        const val LIGHTING_RATE_MAX = 240
        const val DEBUG_RATE_MAX = 60
        const val TAB_LIST_RATE_MAX = 60
        const val SIDEBAR_RATE_MAX = 60

        private val LOGGER = LogManager.getLogger("Polydium")
        private val GSON = GsonBuilder().setPrettyPrinting().create()
        private val PATH = FabricLoader.getInstance().configDir.resolve("polydium.json")

        @JvmField
        val INSTANCE: PolydiumConfig = load()

        private fun load(): PolydiumConfig {
            var config: PolydiumConfig? = null
            if (Files.isRegularFile(PATH)) {
                try {
                    config = read()
                } catch (exception: IOException) {
                    return defaultsWithoutSaving(exception)
                } catch (exception: JsonParseException) {
                    return defaultsWithoutSaving(exception)
                }
            }
            return (config ?: PolydiumConfig()).also { it.save() }
        }

        private fun read(): PolydiumConfig? {
            val text = Files.readString(PATH)
            // not read from the parsed tree, which converts invalid numbers differently
            val config: PolydiumConfig? = GSON.fromJson(text, PolydiumConfig::class.java)
            // a limit of 0 would hide the player too
            config?.run { entityDistance = entityDistance.coerceIn(ENTITY_DISTANCE_MIN, ENTITY_DISTANCE_MAX) }
            val json: JsonElement? = GSON.fromJson(text, JsonElement::class.java)
            if (config != null && json != null && json.isJsonObject) {
                config.unknownKeys = unknownKeys(json.asJsonObject)
            }
            return config
        }

        private fun defaultsWithoutSaving(exception: Exception): PolydiumConfig {
            LOGGER.warn("Could not read Polydium config, using defaults without saving", exception)
            return PolydiumConfig()
        }

        private fun unknownKeys(json: JsonObject): JsonObject {
            val unknown = JsonObject()
            for ((key, value) in json.entrySet()) {
                if (!isOwnKey(key)) unknown.add(key, value)
            }
            return unknown
        }

        private fun isOwnKey(key: String): Boolean = PolydiumConfig::class.java.declaredFields.any {
            !Modifier.isStatic(it.modifiers) && !Modifier.isTransient(it.modifiers) && it.name == key
        }
    }
}
