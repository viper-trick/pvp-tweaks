package com.pvptweaks.mixin;

import com.mojang.blaze3d.audio.SoundBuffer;
import com.pvptweaks.sound.CustomSoundManager;
import com.pvptweaks.sound.WavAudioStream;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.Util;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.FiniteAudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.LoopingAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The player's own sounds are WAV data behind an .ogg name, which the game cannot read by itself. Other sounds are left
 * to the game.
 */
@Mixin(SoundBufferLibrary.class)
public abstract class SoundLoaderMixin {

    @Shadow @Final private ResourceProvider resourceManager;
    @Shadow @Final private Map<ResourceLocation, CompletableFuture<SoundBuffer>> cache;

    @Inject(method = "getCompleteBuffer", at = @At("HEAD"), cancellable = true)
    private void pvptweaks$loadCustom(ResourceLocation id, CallbackInfoReturnable<CompletableFuture<SoundBuffer>> cir) {
        if (!pvptweaks$isCustom(id)) return;
        if (CustomSoundManager.wasReplaced(id)) this.cache.remove(id);
        cir.setReturnValue(this.cache.computeIfAbsent(id, file -> CompletableFuture.supplyAsync(() -> {
            try (InputStream in = this.resourceManager.open(file); FiniteAudioStream stream = pvptweaks$open(in)) {
                return new SoundBuffer(stream.readAll(), stream.getFormat());
            } catch (IOException e) {
                throw new CompletionException(e);
            }
        }, Util.nonCriticalIoPool())));
    }

    @Inject(method = "getStream", at = @At("HEAD"), cancellable = true)
    private void pvptweaks$streamCustom(ResourceLocation id, boolean looping,
            CallbackInfoReturnable<CompletableFuture<AudioStream>> cir) {
        if (!pvptweaks$isCustom(id)) return;
        cir.setReturnValue(CompletableFuture.supplyAsync(() -> {
            try {
                InputStream in = this.resourceManager.open(id);
                return looping ? new LoopingAudioStream(SoundLoaderMixin::pvptweaks$open, in) : pvptweaks$open(in);
            } catch (IOException e) {
                throw new CompletionException(e);
            }
        }, Util.nonCriticalIoPool()));
    }

    @Unique
    private static boolean pvptweaks$isCustom(ResourceLocation id) {
        return id.getNamespace().equals("pvptweaks") && id.getPath().startsWith("sounds/custom/");
    }

    @Unique
    private static FiniteAudioStream pvptweaks$open(InputStream in) throws IOException {
        BufferedInputStream data = new BufferedInputStream(in);
        data.mark(16);
        boolean wav = new String(data.readNBytes(4), StandardCharsets.ISO_8859_1).equals("RIFF");
        data.reset();
        return wav ? new WavAudioStream(data) : new JOrbisAudioStream(data);
    }
}
