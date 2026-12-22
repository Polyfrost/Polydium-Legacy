package org.polyfrost.polydium.client;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.fabricmc.api.ClientModInitializer;
import org.embeddedt.embeddium.impl.gui.framework.TextComponent;
import org.polyfrost.polydium.PolydiumConfig;
import org.taumc.celeritas.api.OptionGUIConstructionEvent;
import org.taumc.celeritas.api.options.OptionIdentifier;
import org.taumc.celeritas.api.options.control.SliderControl;
import org.taumc.celeritas.api.options.control.TickBoxControl;
import org.taumc.celeritas.api.options.structure.Option;
import org.taumc.celeritas.api.options.structure.OptionFlag;
import org.taumc.celeritas.api.options.structure.OptionGroup;
import org.taumc.celeritas.api.options.structure.OptionImpl;
import org.taumc.celeritas.api.options.structure.OptionPage;
import org.taumc.celeritas.api.options.structure.OptionStorage;

// Ported from awruff's FPS mod with permission
public final class PolydiumOptions implements ClientModInitializer, OptionStorage<PolydiumConfig> {
    private static final PolydiumOptions STORAGE = new PolydiumOptions();

    @Override
    public void onInitializeClient() {
        OptionGUIConstructionEvent.BUS.addListener(event -> event.addPage(page()));
    }

    private static OptionPage page() {
        return new OptionPage(OptionIdentifier.create("polydium", "options"), TextComponent.literal("Polydium"), List.of(
                group("renderer",
                        toggle("vulkan", "Vulkan", "Draws the game with Vulkan instead of OpenGL. Turns itself off if the game could not open a window with it.", c -> c.vulkan, (c, v) -> c.vulkan = v, OptionFlag.REQUIRES_GAME_RESTART)),
                group("input",
                        toggle("late_input_polling", "Late Input Polling", "Reads mouse and keyboard again right before each frame when an FPS limit is making the game wait. Needs the precise frame limiter.", c -> c.lateInputPolling, (c, v) -> c.lateInputPolling = v)),
                group("world",
                        toggle("render_entities", "Entities", "Mobs, players, items and other entities in the world. Item frames Argentum bakes into terrain always draw.", c -> c.renderEntities, (c, v) -> c.renderEntities = v),
                        toggle("render_block_entities", "Block Entities", "Signs, banners, skulls and other block entities. Ones Argentum bakes into terrain always draw.", c -> c.renderBlockEntities, (c, v) -> c.renderBlockEntities = v),
                        toggle("render_world_border", "World Border", "The world border wall.", c -> c.renderWorldBorder, (c, v) -> c.renderWorldBorder = v)),
                group("rates",
                        slider("lightmap_rate", "Lightmap Updates", "How many times a second the lightmap gets rebuilt and uploaded. Vanilla does it every tick (20/s). Lower values make torch flicker and light changes look steppier.", 20, "20/s", c -> c.lightmapRate, (c, v) -> c.lightmapRate = v),
                        slider("fog_color_rate", "Fog Color Updates", "How many times a second the fog and sky clear color gets worked out again. Lower values make the fog lag a little when you dive into water or turn toward a sunset.", PolydiumConfig.FOG_COLOR_RATE_MAX, "Every frame", c -> c.fogColorRate, (c, v) -> c.fogColorRate = v),
                        slider("window_check_rate", "Window Size Checks", "How many times a second the game checks whether the window was resized. Lower values make the game react a little later to a resize.", PolydiumConfig.WINDOW_CHECK_RATE_MAX, "Every frame", c -> c.windowCheckRate, (c, v) -> c.windowCheckRate = v)),
                group("overlay",
                        toggle("render_hand", "Hand", "Your hand and held item in first person.", c -> c.renderHand, (c, v) -> c.renderHand = v),
                        toggle("render_block_outline", "Block Outline", "The outline around the block you're looking at.", c -> c.renderBlockOutline, (c, v) -> c.renderBlockOutline = v),
                        toggle("render_block_breaking", "Block Breaking", "The cracks on blocks being mined.", c -> c.renderBlockBreaking, (c, v) -> c.renderBlockBreaking = v),
                        toggle("render_hud", "HUD", "Hotbar, health, chat, crosshair, the F3 screen and the rest of the in-game overlay. Screens like the inventory still draw.", c -> c.renderHud, (c, v) -> c.renderHud = v))));
    }

    private static OptionGroup group(String path, Option<?>... options) {
        OptionGroup.Builder builder = OptionGroup.createBuilder().setId(OptionIdentifier.create("polydium", path));
        for (Option<?> option : options) {
            builder.add(option);
        }
        return builder.build();
    }

    private static Option<Boolean> toggle(String path, String name, String tooltip, Function<PolydiumConfig, Boolean> getter, BiConsumer<PolydiumConfig, Boolean> setter, OptionFlag... flags) {
        return OptionImpl.createBuilder(boolean.class, STORAGE)
                .setId(OptionIdentifier.create("polydium", path).cast())
                .setName(TextComponent.literal(name))
                .setTooltip(TextComponent.literal(tooltip))
                .setControl(TickBoxControl::new)
                .setFlags(flags)
                .setBinding(setter, getter)
                .build();
    }

    private static Option<Integer> slider(String path, String name, String tooltip, int max, String maxLabel, Function<PolydiumConfig, Integer> getter, BiConsumer<PolydiumConfig, Integer> setter) {
        return OptionImpl.createBuilder(int.class, STORAGE)
                .setId(OptionIdentifier.create("polydium", path).cast())
                .setName(TextComponent.literal(name))
                .setTooltip(TextComponent.literal(tooltip))
                .setControl(o -> new SliderControl(o, 1, max, 1, v -> TextComponent.literal(v == max ? maxLabel : v + "/s")))
                .setBinding(setter, c -> Math.clamp(getter.apply(c), 1, max))
                .build();
    }

    @Override
    public PolydiumConfig getData() {
        return PolydiumConfig.INSTANCE;
    }

    @Override
    public void save() {
        PolydiumConfig.INSTANCE.save();
    }
}
