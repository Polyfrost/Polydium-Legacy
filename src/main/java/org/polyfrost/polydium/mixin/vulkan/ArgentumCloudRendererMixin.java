package org.polyfrost.polydium.mixin.vulkan;

import dev.rdh.argentum.impl.render.ArgentumGlStateService;
import dev.rdh.argentum.impl.render.environment.ArgentumCloudRenderer;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import org.embeddedt.embeddium.impl.gl.device.CommandList;
import org.embeddedt.embeddium.impl.gl.device.RenderDevice;
import org.embeddedt.embeddium.impl.render.clouds.CloudRenderer;
import org.embeddedt.embeddium.impl.render.clouds.CloudTexture;
import org.polyfrost.polydium.client.Preloaded;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = ArgentumCloudRenderer.class, remap = false)
public abstract class ArgentumCloudRendererMixin implements Preloaded {
    @Shadow
    private CloudRenderer renderer;

    @Shadow
    private static CloudTexture loadTexture() throws IOException {
        throw new AssertionError();
    }

    @Override
    public void polydium$preload() throws IOException {
        if (this.renderer != null || !ArgentumCloudRenderer.isEnabled() || Minecraft.getInstance().options.getCloudRenderMode() == 0) return;
        try (CommandList commands = RenderDevice.INSTANCE.createCommandList()) {
            this.renderer = new CloudRenderer(commands, ArgentumGlStateService.INSTANCE, loadTexture());
        }
    }
}
