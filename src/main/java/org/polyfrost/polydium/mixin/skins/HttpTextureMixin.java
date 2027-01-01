package org.polyfrost.polydium.mixin.skins;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import net.minecraft.client.render.texture.HttpImageProcessor;
import net.minecraft.client.renderer.texture.HttpTexture;
import net.minecraft.client.resource.manager.ResourceManager;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.Nullable;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HttpTexture.class)
public abstract class HttpTextureMixin {
    @Shadow
    @Final
    private static Logger LOGGER;

    @Shadow
    @Final
    private File file;

    @Shadow
    @Final
    private @Nullable HttpImageProcessor processor;

    @Shadow
    private @Nullable Thread downloader;

    @Shadow
    public abstract void setImage(BufferedImage image);

    @Shadow
    protected abstract void download();

    @AllowInjector.CancellableInject(reason = "The rest of the method is the file read this moves to another thread")
    @Inject(method = "load", at = @At(value = "INVOKE", target = "Ljava/io/File;isFile()Z"), cancellable = true)
    private void polydium$readCacheOffThread(ResourceManager resourceManager, CallbackInfo ci) {
        ci.cancel();
        Thread reader = Thread.ofVirtual().name("Polydium skin cache").unstarted(this::polydium$readCache);
        // download() also writes this field, so it has to be set before the thread runs
        this.downloader = reader;
        reader.start();
    }

    @Unique
    private void polydium$readCache() {
        BufferedImage image = null;
        if (this.file.isFile()) {
            try {
                image = ImageIO.read(this.file);
            } catch (IOException e) {
                LOGGER.error("Couldn't load skin {}", this.file, e);
            }
        }
        if (image == null) {
            this.download();
            return;
        }
        this.setImage(this.processor == null ? image : this.processor.process(image));
    }
}
