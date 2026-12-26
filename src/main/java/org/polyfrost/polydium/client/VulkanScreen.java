package org.polyfrost.polydium.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.apache.logging.log4j.LogManager;
import org.jspecify.annotations.Nullable;

/** Title, text, picture, optional note and a row of buttons, centered as one block. */
// Java while the renderer is in development
@SuppressWarnings("PreferKotlin")
final class VulkanScreen extends Screen {
    private static final int SPACING = 8, BUTTON_WIDTH = 150, BUTTON_HEIGHT = 20, WHITE = 0xFFFFFF, YELLOW = 0xFFFF55;

    record Choice(String label, Runnable action) {
    }

    private final String title, text, imageName;
    private final @Nullable String note;
    private final int maxTextWidth, maxImageHeight;
    private final Choice[] choices;
    private List<String> lines = List.of();
    private @Nullable DynamicTexture image;
    private float aspect;
    private int top, imageHeight;

    VulkanScreen(String title, String text, int maxTextWidth, String imageName, int maxImageHeight, @Nullable String note, Choice... choices) {
        this.title = title;
        this.text = text;
        this.maxTextWidth = maxTextWidth;
        this.imageName = imageName;
        this.maxImageHeight = maxImageHeight;
        this.note = note;
        this.choices = choices;
    }

    @Override
    public void init() {
        if (this.image == null) this.loadImage();
        this.lines = this.font.split(this.text, Math.min(this.width - 50, this.maxTextWidth));
        this.imageHeight = this.image == null ? 0 : Math.min(this.maxImageHeight, this.height / 3);
        int buttonsTop = this.font.lineHeight * (this.lines.size() + 1) + SPACING * 3 + this.imageHeight
                + (this.note == null ? 0 : this.font.lineHeight + SPACING);
        this.top = Math.max(0, (this.height - buttonsTop - BUTTON_HEIGHT) / 2);
        int left = (this.width - this.choices.length * (BUTTON_WIDTH + SPACING) + SPACING) / 2;
        for (int i = 0; i < this.choices.length; i++) {
            this.buttons.add(new Button(i, left + i * (BUTTON_WIDTH + SPACING), this.top + buttonsTop, BUTTON_WIDTH, BUTTON_HEIGHT, this.choices[i].label));
        }
    }

    // The game only finds textures of its own namespace without a resource loader mod.
    private void loadImage() {
        try (InputStream in = VulkanScreen.class.getResourceAsStream("/assets/polydium/textures/gui/" + this.imageName + ".png")) {
            if (in == null) return;
            BufferedImage source = ImageIO.read(in);
            this.aspect = source.getWidth() / (float) source.getHeight();
            this.image = new DynamicTexture(source);
        } catch (IOException e) {
            LogManager.getLogger("Polydium").warn("Could not load {}", this.imageName, e);
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float tickDelta) {
        this.renderBackground();
        int center = this.width / 2, lineHeight = this.font.lineHeight, y = this.top;
        this.drawCenteredString(this.font, this.title, center, y, WHITE);
        y += lineHeight + SPACING;
        for (String line : this.lines) {
            this.drawCenteredString(this.font, line, center, y, WHITE);
            y += lineHeight;
        }
        y += SPACING;
        if (this.image != null) {
            int imageWidth = Math.round(this.imageHeight * this.aspect);
            GlStateManager.color4f(1, 1, 1, 1);
            GlStateManager.bindTexture(this.image.getGlId());
            drawTexture(center - imageWidth / 2, y, 0, 0, imageWidth, this.imageHeight, imageWidth, this.imageHeight);
            y += this.imageHeight + SPACING;
        }
        if (this.note != null) this.drawCenteredString(this.font, this.note, center, y, YELLOW);
        super.render(mouseX, mouseY, tickDelta);
    }

    @Override
    protected void buttonClicked(Button button) {
        this.choices[button.id].action.run();
        this.minecraft.setScreen(null);
    }

    @Override
    public void removed() {
        if (this.image != null) this.image.clearGlId();
        this.image = null;
    }
}
