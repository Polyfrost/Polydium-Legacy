package org.polyfrost.polydium;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Writer;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class PolydiumConfig {
    private static final Logger LOGGER = LogManager.getLogger("Polydium");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("polydium.json");

    public static final PolydiumConfig INSTANCE = load();

    public boolean particleCollision = true;
    public boolean entityBlockCaching = true;
    public boolean hudCaching = true;
    public int hudFps = 60;
    public boolean hudAutoDisable = true;
    public boolean connectSrvLookup = true;
    public boolean preciseFrameLimiter = true;
    public boolean worldBorderCaching = true;
    public boolean tickCulling = true;
    public boolean hologramFastPath = true;
    public boolean entityShadowCache = true;
    public boolean glStateMirror = true;
    public boolean lateInputPolling = true;
    public boolean mainLoopSavings = true;
    public boolean lightingStateCache = true;
    public boolean tabListCaching = true;
    public boolean skipEmptyParticles = true;
    public boolean guiScaleCaching = true;
    public boolean postPassSavings = true;
    public boolean endSkyBatching = true;
    public boolean skipEmptyVignette = true;
    public boolean soundReloadBackoff = true;
    public boolean nameStripFastPath = true;
    public boolean playerInfoCaching = true;
    public int lightmapRate = 20;
    public static final int FOG_COLOR_RATE_MAX = 240;
    public static final int WINDOW_CHECK_RATE_MAX = 60;

    // The max values mean every frame, like vanilla.
    public int fogColorRate = FOG_COLOR_RATE_MAX;
    public int windowCheckRate = WINDOW_CHECK_RATE_MAX;
    public boolean renderEntities = true;
    public boolean renderBlockEntities = true;
    public boolean renderHand = true;
    public boolean renderBlockOutline = true;
    public boolean renderBlockBreaking = true;
    public boolean renderWorldBorder = true;
    public boolean renderHud = true;
    public Boolean directRenderingAutoValue = null;
    public boolean directRenderingUserSet = false;

    private transient JsonObject unknownKeys = new JsonObject();

    private static PolydiumConfig load() {
        PolydiumConfig config = null;
        boolean failed = false;
        if (Files.isRegularFile(PATH)) {
            try {
                String text = Files.readString(PATH);
                config = GSON.fromJson(text, PolydiumConfig.class);
                JsonElement json = new JsonParser().parse(text);
                if (config != null && json.isJsonObject()) {
                    config.unknownKeys = unknownKeys(json.getAsJsonObject());
                }
            } catch (IOException | JsonParseException exception) {
                LOGGER.warn("Could not read Polydium config, using defaults without saving", exception);
                failed = true;
            }
        }
        if (config == null) {
            config = new PolydiumConfig();
        }
        if (!failed) {
            config.save();
        }
        return config;
    }

    public void save() {
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(PATH)) {
                GSON.toJson(toJson(), writer);
            }
        } catch (IOException exception) {
            LOGGER.warn("Could not save Polydium config", exception);
        }
    }

    private JsonObject toJson() {
        JsonObject json = GSON.toJsonTree(this).getAsJsonObject();
        for (Map.Entry<String, JsonElement> entry : unknownKeys.entrySet()) {
            if (!json.has(entry.getKey())) json.add(entry.getKey(), entry.getValue());
        }
        return json;
    }

    private static JsonObject unknownKeys(JsonObject json) {
        JsonObject unknown = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            if (!isOwnKey(entry.getKey())) unknown.add(entry.getKey(), entry.getValue());
        }
        return unknown;
    }

    private static boolean isOwnKey(String key) {
        for (Field field : PolydiumConfig.class.getDeclaredFields()) {
            int modifiers = field.getModifiers();
            if (!Modifier.isStatic(modifiers) && !Modifier.isTransient(modifiers) && field.getName().equals(key)) return true;
        }
        return false;
    }
}
