package org.polyfrost.polydium.client

import net.fabricmc.api.ClientModInitializer
import org.embeddedt.embeddium.impl.gui.framework.TextComponent
import org.polyfrost.polydium.PolydiumConfig
import org.polyfrost.polydium.early.EarlyVulkan
import org.polyfrost.polydium.vulkan.vk.Swapchain
import org.taumc.celeritas.api.OptionGUIConstructionEvent
import org.taumc.celeritas.api.options.OptionIdentifier
import org.taumc.celeritas.api.options.control.CyclingControl
import org.taumc.celeritas.api.options.control.SliderControl
import org.taumc.celeritas.api.options.control.TickBoxControl
import org.taumc.celeritas.api.options.structure.Option
import org.taumc.celeritas.api.options.structure.OptionFlag
import org.taumc.celeritas.api.options.structure.OptionGroup
import org.taumc.celeritas.api.options.structure.OptionImpl
import org.taumc.celeritas.api.options.structure.OptionPage
import org.taumc.celeritas.api.options.structure.OptionStorage
import java.util.Locale
import kotlin.reflect.KMutableProperty1

// Ported from awruff's FPS mod with permission
object PolydiumOptions : ClientModInitializer, OptionStorage<PolydiumConfig> {
    private const val NEEDS_DECOUPLER = "Needs the Display Decoupler."

    override fun onInitializeClient() {
        OptionGUIConstructionEvent.BUS.addListener { event ->
            event.addPage(page())
            event.addPage(framesPage())
        }
    }

    private fun page(): OptionPage = OptionPage(
        OptionIdentifier.create("polydium", "options"),
        TextComponent.literal("Polydium"),
        listOf(
            group(
                "renderer",
                graphicsApi(),
                toggle("early_acquire", "Early Swapchain Acquire", "With vsync off on Vulkan, takes the next screen image right after the GPU wait instead of after the client tick.", PolydiumConfig::earlyAcquire) { Swapchain.earlyAcquire = it },
                framesInFlight(),
            ),
            group(
                "input",
                toggle("late_input_polling", "Late Input Polling", "Reads mouse and keyboard again right before each frame when an FPS limit is making the game wait. Needs the precise frame limiter.", PolydiumConfig::lateInputPolling),
            ),
            group(
                "world",
                toggle("render_entities", "Entities", "Mobs, players, items and other entities in the world. Item frames Argentum bakes into terrain always draw.", PolydiumConfig::renderEntities),
                slider("entity_distance", "Entity Distance", "How far away mobs, players, items and other entities are drawn, along with their name tags. Never draws them farther than vanilla. Does not affect bosses, block entities, or item frames Argentum bakes into terrain.", PolydiumConfig.ENTITY_DISTANCE_MAX, "Vanilla", PolydiumConfig::entityDistance, PolydiumConfig.ENTITY_DISTANCE_MIN, 8, " blocks"),
                toggle("render_block_entities", "Block Entities", "Signs, banners, skulls and other block entities. Ones Argentum bakes into terrain always draw.", PolydiumConfig::renderBlockEntities),
                toggle("render_particles", "Particles", "Particles. They still spawn and tick.", PolydiumConfig::renderParticles),
                toggle("render_name_tags", "Name Tags", "Names above players and named entities.", PolydiumConfig::renderNameTags),
                toggle("render_sky", "Sky", "Sky, sun, moon and stars.", PolydiumConfig::renderSky),
                toggle("render_clouds", "Clouds", "Clouds.", PolydiumConfig::renderClouds),
                toggle("render_weather", "Weather", "Rain and snow. The sound and splashes stay.", PolydiumConfig::renderWeather),
                toggle("render_world_border", "World Border", "The world border wall.", PolydiumConfig::renderWorldBorder),
            ),
            group(
                "rates",
                slider("lightmap_rate", "Lightmap Updates", "How many times a second the lightmap gets rebuilt and uploaded. Vanilla does it every tick (20/s). Lower values make torch flicker and light changes look steppier.", 20, "20/s", PolydiumConfig::lightmapRate),
                slider("fog_color_rate", "Fog Color Updates", "How many times a second the fog and sky clear color gets worked out again. Lower values make the fog lag a little when you dive into water or turn toward a sunset.", PolydiumConfig.FOG_COLOR_RATE_MAX, "Every frame", PolydiumConfig::fogColorRate),
                slider("window_check_rate", "Window Size Checks", "How many times a second the game checks whether the window was resized. Lower values make the game react a little later to a resize.", PolydiumConfig.WINDOW_CHECK_RATE_MAX, "Every frame", PolydiumConfig::windowCheckRate),
                slider("lighting_rate", "Lighting Setup", "How many times a second item and entity lighting colors are sent to the driver. They never change in vanilla. Light directions are always sent. Needs lightingStateCache in polydium.json.", PolydiumConfig.LIGHTING_RATE_MAX, "Every frame", PolydiumConfig::lightingRate),
                slider("debug_rate", "Debug Screen Updates", "How many times a second the text on the debug screen (F3) gets rebuilt. It still draws every frame.", PolydiumConfig.DEBUG_RATE_MAX, "Every frame", PolydiumConfig::debugRate),
                slider("tab_list_rate", "Tab List Sorting", "How many times a second the player list gets sorted again. Pings still update live. Needs tabListCaching in polydium.json.", PolydiumConfig.TAB_LIST_RATE_MAX, "Every frame", PolydiumConfig::tabListRate),
                slider("sidebar_rate", "Sidebar Sorting", "How many times a second the scoreboard sidebar gets collected and sorted again. Scores still update live, only who's listed and their order wait.", PolydiumConfig.SIDEBAR_RATE_MAX, "Every frame", PolydiumConfig::sidebarRate),
            ),
            group(
                "overlay",
                toggle("render_hand", "Hand", "Your hand and held item in first person.", PolydiumConfig::renderHand),
                toggle("render_block_outline", "Block Outline", "The outline around the block you're looking at.", PolydiumConfig::renderBlockOutline),
                toggle("render_block_breaking", "Block Breaking", "The cracks on blocks being mined.", PolydiumConfig::renderBlockBreaking),
                toggle("render_hud", "HUD", "Hotbar, health, chat, crosshair, the F3 screen and the rest of the in-game overlay. Screens like the inventory still draw.", PolydiumConfig::renderHud),
                toggle("fps_counter", "FPS Counter", "Shows the FPS in the top left corner when the debug screen is closed.", PolydiumConfig::fpsCounter),
            ),
        ),
    )

    private enum class GraphicsApi {
        DEFAULT,
        OPENGL,
        VULKAN,
        ;

        companion object {
            fun saved(): GraphicsApi = when (EarlyVulkan.graphicsApi()) {
                "opengl" -> OPENGL
                "vulkan" -> VULKAN
                else -> DEFAULT
            }
        }
    }

    private fun graphicsApi(): Option<GraphicsApi> {
        var tooltip = "Which graphics API to use for rendering. Leave as Default unless you have a specific need to change this!" +
            "\n\nPrefer Vulkan: Experimental. Might reduce performance or cause instability on some systems."
        val reason = EarlyVulkan.unavailableReason()
        if (reason != null) tooltip += "\n\n§cVulkan can't start on this device, so OpenGL is used: $reason"
        val names = arrayOf(TextComponent.literal("Default"), TextComponent.literal("Prefer OpenGL"), TextComponent.literal("Prefer Vulkan"))
        return OptionImpl.createBuilder(GraphicsApi::class.java, this)
            .setId(OptionIdentifier.create("polydium", "graphics_api").cast())
            .setName(TextComponent.literal("Graphics API"))
            .setTooltip(TextComponent.literal(tooltip))
            .setControl { CyclingControl(it, GraphicsApi::class.java, names) }
            .setFlags(OptionFlag.REQUIRES_GAME_RESTART)
            .setBinding({ _, value -> EarlyVulkan.pick(value.name.lowercase(Locale.ROOT)) }, { GraphicsApi.saved() })
            .build()
    }

    private fun framesInFlight(): Option<Int> =
        OptionImpl.createBuilder(Int::class.java, this)
            .setId(OptionIdentifier.create("polydium", "frames_in_flight").cast())
            .setName(TextComponent.literal("Vulkan Frames In Flight"))
            .setTooltip(TextComponent.literal("How many frames the CPU may queue ahead of the GPU on Vulkan. Higher can raise FPS at the cost of input latency. Applies after restarting the game."))
            .setControl { SliderControl(it, 2, 4, 1) { value -> TextComponent.literal(value.toString()) } }
            .setFlags(OptionFlag.REQUIRES_GAME_RESTART)
            .setBinding({ config, value -> config.framesInFlight = value }, { config -> config.framesInFlight.coerceIn(2, 4) })
            .build()

    private fun shownLabel(fps: Int): String = when (fps) {
        ShownFrames.maxShownFps() -> "Default ($fps/s)"
        ShownFrames.refreshRate() -> "Display ($fps/s)"
        else -> "$fps/s"
    }

    private fun framesPage(): OptionPage {
        val maxShown = ShownFrames.maxShownFps()
        return OptionPage(
            OptionIdentifier.create("polydium", "frames"),
            TextComponent.literal("Frame Pacing"),
            listOf(
                group(
                    "display",
                    toggle("display_decoupler", "Display Decoupler", "Runs the game as fast as possible, but only sends some of those frames to the screen. Ignores the FPS limit, and the FPS counter also counts frames you never see. Uses a lot more power. Turn VSync off with this.\nOriginally made by notahero04, brought up by MCBYT.", PolydiumConfig::displayDecoupler),
                    slider("shown_fps", "Shown Frames", "How many frames a second get sent to the screen while the Display Decoupler is on. Below this FPS, every frame is sent. Lower gives a higher FPS counter, but can look less smooth. With VSync on, never more than the refresh rate.", 5..maxShown, 1, { shownLabel(it) }, { config, value -> config.shownFps = if (value == maxShown) 0 else value }, { ShownFrames.shownFps() }),
                    slider("input_poll_rate", "Input Polls", "How many times a second frames that aren't sent to the screen check for mouse, keyboard and window events. Shown frames always check.", 0..1000, 50, { if (it == 0) "Every frame" else "$it/s" }, { config, value -> config.inputPollRate = value }, { it.inputPollRate.coerceIn(0, 1000) / 50 * 50 }),
                ),
                group(
                    "shown_frames",
                    toggle("world_on_shown_frames", "World on Shown Frames", "Frames that won't be sent to the screen skip drawing the world. They still tick, read input and move the camera. $NEEDS_DECOUPLER", PolydiumConfig::worldOnShownFrames),
                    toggle("gui_on_shown_frames", "GUI on Shown Frames", "The HUD and open screens like chat, inventories and menus only draw on frames sent to the screen. $NEEDS_DECOUPLER", PolydiumConfig::guiOnShownFrames),
                    toggle("oneconfig_on_shown_frames", "OneConfig on Shown Frames", "OneConfig's HUD, notifications and screens only draw on frames sent to the screen. $NEEDS_DECOUPLER", PolydiumConfig::oneConfigOnShownFrames),
                    toggle("toast_on_shown_frames", "Achievement Popups on Shown Frames", "Achievement popups only draw on frames sent to the screen. $NEEDS_DECOUPLER", PolydiumConfig::toastOnShownFrames),
                    toggle("post_process_on_shown_frames", "Post Processing on Shown Frames", "The spectator glow outline and shader effects like spectating a creeper only run on frames sent to the screen. $NEEDS_DECOUPLER", PolydiumConfig::postProcessOnShownFrames),
                    toggle("blit_on_shown_frames", "Final Copy on Shown Frames", "The finished frame is only copied to the screen's buffer on frames that get sent. $NEEDS_DECOUPLER", PolydiumConfig::blitOnShownFrames),
                    toggle("argentum_on_shown_frames", "Argentum Upkeep on Shown Frames", "Argentum's GPU fence only runs on frames sent to the screen, and so does its GUI item upkeep if GUI on Shown Frames is on. Skipping fences lets the CPU queue more frames ahead of the GPU. $NEEDS_DECOUPLER", PolydiumConfig::argentumOnShownFrames),
                    toggle("pick_on_shown_frames", "What You're Looking At", "Only works out what the crosshair points at on frames you see. Ticks still check it before every attack and use. $NEEDS_DECOUPLER", PolydiumConfig::pickOnShownFrames),
                    toggle("in_wall_on_shown_frames", "In-Wall Check on Shown Frames", "The check that forces first person while your head is inside a block only runs on frames sent to the screen. $NEEDS_DECOUPLER", PolydiumConfig::inWallOnShownFrames),
                    toggle("sound_on_shown_frames", "Sound on Shown Frames", "Where your ears are only gets updated when a frame is sent to the screen. $NEEDS_DECOUPLER\nOriginally made by waitlists.", PolydiumConfig::soundOnShownFrames),
                ),
                group(
                    "loop",
                    toggle("skip_yield", "No Pause Between Frames", "Doesn't give other programs a turn on the CPU after every frame.", PolydiumConfig::skipYield),
                    toggle("share_clock", "Read the Clock Once", "Reads the clock once at the start of each frame and shares it with the frame timer, unfocused pause check, enchantment glint and health bar. The F3 frame graph and unfocused pause check become less exact.", PolydiumConfig::shareClock),
                    toggle("only_send_changes", "Only Send Changes", "Texture filtering and the viewport size are only sent to the driver when they change. Can cause glitches with mods that change them directly.", PolydiumConfig::onlySendChanges),
                ),
            ),
        )
    }

    private fun group(path: String, vararg options: Option<*>): OptionGroup {
        val builder = OptionGroup.createBuilder().setId(OptionIdentifier.create("polydium", path))
        for (option in options) {
            builder.add(option)
        }
        return builder.build()
    }

    private fun toggle(path: String, name: String, tooltip: String, property: KMutableProperty1<PolydiumConfig, Boolean>, onSet: (Boolean) -> Unit = {}): Option<Boolean> =
        OptionImpl.createBuilder(Boolean::class.java, this)
            .setId(OptionIdentifier.create("polydium", path).cast())
            .setName(TextComponent.literal(name))
            .setTooltip(TextComponent.literal(tooltip))
            .setControl { TickBoxControl(it) }
            .setBinding(
                { config, value ->
                    property.set(config, value)
                    onSet(value)
                },
                { config -> property.get(config) },
            )
            .build()

    private fun slider(path: String, name: String, tooltip: String, max: Int, maxLabel: String, property: KMutableProperty1<PolydiumConfig, Int>, min: Int = 1, step: Int = 1, unit: String = "/s"): Option<Int> =
        slider(path, name, tooltip, min..max, step, { if (it == max) maxLabel else "$it$unit" }, { config, value -> property.set(config, value) }, { property.get(it).coerceIn(min, max) })

    private fun slider(path: String, name: String, tooltip: String, range: IntRange, step: Int, label: (Int) -> String, setter: (PolydiumConfig, Int) -> Unit, getter: (PolydiumConfig) -> Int): Option<Int> =
        OptionImpl.createBuilder(Int::class.java, this)
            .setId(OptionIdentifier.create("polydium", path).cast())
            .setName(TextComponent.literal(name))
            .setTooltip(TextComponent.literal(tooltip))
            .setControl { SliderControl(it, range.first, range.last, step) { value -> TextComponent.literal(label(value)) } }
            .setBinding(setter, getter)
            .build()

    override fun getData(): PolydiumConfig = PolydiumConfig.INSTANCE

    override fun save() {
        PolydiumConfig.INSTANCE.save()
    }
}
