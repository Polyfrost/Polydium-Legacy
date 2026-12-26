package org.polyfrost.polydium.client

import net.fabricmc.api.ClientModInitializer
import org.embeddedt.embeddium.impl.gui.framework.TextComponent
import org.polyfrost.polydium.PolydiumConfig
import org.taumc.celeritas.api.OptionGUIConstructionEvent
import org.taumc.celeritas.api.options.OptionIdentifier
import org.taumc.celeritas.api.options.control.SliderControl
import org.taumc.celeritas.api.options.control.TickBoxControl
import org.taumc.celeritas.api.options.structure.Option
import org.taumc.celeritas.api.options.structure.OptionGroup
import org.taumc.celeritas.api.options.structure.OptionImpl
import org.taumc.celeritas.api.options.structure.OptionPage
import org.taumc.celeritas.api.options.structure.OptionStorage
import kotlin.reflect.KMutableProperty1

// Ported from awruff's FPS mod with permission
object PolydiumOptions : ClientModInitializer, OptionStorage<PolydiumConfig> {
    override fun onInitializeClient() {
        OptionGUIConstructionEvent.BUS.addListener { event -> event.addPage(page()) }
    }

    private fun page(): OptionPage = OptionPage(
        OptionIdentifier.create("polydium", "options"),
        TextComponent.literal("Polydium"),
        listOf(
            group(
                "input",
                toggle("late_input_polling", "Late Input Polling", "Reads mouse and keyboard again right before each frame when an FPS limit is making the game wait. Needs the precise frame limiter. Does nothing with Legacy LWJGL3.", PolydiumConfig::lateInputPolling),
            ),
            group(
                "world",
                toggle("render_entities", "Entities", "Mobs, players, items and other entities in the world. Item frames Argentum bakes into terrain always draw.", PolydiumConfig::renderEntities),
                slider("entity_distance", "Entity Distance", "How far away mobs, players, items and other entities are drawn, along with their name tags. Never draws them farther than vanilla. Does not affect bosses, block entities, or item frames Argentum bakes into terrain.", PolydiumConfig.ENTITY_DISTANCE_MAX, "Vanilla", PolydiumConfig::entityDistance, PolydiumConfig.ENTITY_DISTANCE_MIN, 8, " blocks"),
                toggle("render_block_entities", "Block Entities", "Signs, banners, skulls and other block entities. Ones Argentum bakes into terrain always draw.", PolydiumConfig::renderBlockEntities),
                toggle("render_world_border", "World Border", "The world border wall.", PolydiumConfig::renderWorldBorder),
            ),
            group(
                "rates",
                slider("lightmap_rate", "Lightmap Updates", "How many times a second the lightmap gets rebuilt and uploaded. Vanilla does it every tick (20/s). Lower values make torch flicker and light changes look steppier.", 20, "20/s", PolydiumConfig::lightmapRate),
                slider("fog_color_rate", "Fog Color Updates", "How many times a second the fog and sky clear color gets worked out again. Lower values make the fog lag a little when you dive into water or turn toward a sunset.", PolydiumConfig.FOG_COLOR_RATE_MAX, "Every frame", PolydiumConfig::fogColorRate),
                slider("window_check_rate", "Window Size Checks", "How many times a second the game checks whether the window was resized. Lower values make the game react a little later to a resize.", PolydiumConfig.WINDOW_CHECK_RATE_MAX, "Every frame", PolydiumConfig::windowCheckRate),
            ),
            group(
                "overlay",
                toggle("render_hand", "Hand", "Your hand and held item in first person.", PolydiumConfig::renderHand),
                toggle("render_block_outline", "Block Outline", "The outline around the block you're looking at.", PolydiumConfig::renderBlockOutline),
                toggle("render_block_breaking", "Block Breaking", "The cracks on blocks being mined.", PolydiumConfig::renderBlockBreaking),
                toggle("render_hud", "HUD", "Hotbar, health, chat, crosshair, the F3 screen and the rest of the in-game overlay. Screens like the inventory still draw.", PolydiumConfig::renderHud),
            ),
        ),
    )

    private fun group(path: String, vararg options: Option<*>): OptionGroup {
        val builder = OptionGroup.createBuilder().setId(OptionIdentifier.create("polydium", path))
        for (option in options) {
            builder.add(option)
        }
        return builder.build()
    }

    private fun toggle(path: String, name: String, tooltip: String, property: KMutableProperty1<PolydiumConfig, Boolean>): Option<Boolean> =
        OptionImpl.createBuilder(Boolean::class.java, this)
            .setId(OptionIdentifier.create("polydium", path).cast())
            .setName(TextComponent.literal(name))
            .setTooltip(TextComponent.literal(tooltip))
            .setControl { TickBoxControl(it) }
            .setBinding({ config, value -> property.set(config, value) }, { config -> property.get(config) })
            .build()

    private fun slider(path: String, name: String, tooltip: String, max: Int, maxLabel: String, property: KMutableProperty1<PolydiumConfig, Int>, min: Int = 1, step: Int = 1, unit: String = "/s"): Option<Int> =
        OptionImpl.createBuilder(Int::class.java, this)
            .setId(OptionIdentifier.create("polydium", path).cast())
            .setName(TextComponent.literal(name))
            .setTooltip(TextComponent.literal(tooltip))
            .setControl { SliderControl(it, min, max, step) { value -> TextComponent.literal(if (value == max) maxLabel else "$value$unit") } }
            .setBinding({ config, value -> property.set(config, value) }, { config -> property.get(config).coerceIn(min, max) })
            .build()

    override fun getData(): PolydiumConfig = PolydiumConfig.INSTANCE

    override fun save() {
        PolydiumConfig.INSTANCE.save()
    }
}
