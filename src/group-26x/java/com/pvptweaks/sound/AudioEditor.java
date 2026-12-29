package com.pvptweaks.sound;

import com.pvptweaks.PvpTweaksMod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public class AudioEditor {

    /** Any sound file the mod can import, not only WAV. */
    private static Wav load(Path file) throws IOException {
        try {
            return Wav.read(file);
        } catch (IOException notWav) {
            Path temp = Files.createTempFile("pvptweaks-edit", ".ogg");
            try {
                if (!Mp3Converter.convertToOgg(file, temp)) throw notWav;
                return Wav.read(temp);
            } finally {
                Files.deleteIfExists(temp);
            }
        }
    }

    public static double getDuration(Path input) {
        try {
            return load(input).seconds();
        } catch (IOException e) {
            return 0.0;
        }
    }

    public static boolean processAudio(Path input, Path output, double startSec, double endSec, double speedMult) {
        try {
            Wav in = load(input);
            int channels = in.channels();
            int start = Math.max(0, (int) (startSec * in.sampleRate()));
            int end = in.frames();
            if (endSec > 0 && endSec > startSec) end = Math.min(end, (int) (endSec * in.sampleRate()));
            if (start >= end) return false;

            short[] cut = Arrays.copyOfRange(in.samples(), start * channels, end * channels);
            if (speedMult != 1.0 && speedMult >= 0.1 && speedMult <= 10.0) {
                int frames = end - start;
                short[] stretched = new short[(int) (frames / speedMult) * channels];
                for (int i = 0; i < stretched.length / channels; i++) {
                    int from = Math.min(frames - 1, (int) (i * speedMult));
                    System.arraycopy(cut, from * channels, stretched, i * channels, channels);
                }
                cut = stretched;
            }
            new Wav(in.sampleRate(), channels, cut).write(output);
            return true;
        } catch (IOException e) {
            PvpTweaksMod.LOGGER.error("[PVP Tweaks] Could not edit {}: {}", input, e.getMessage());
            return false;
        }
    }
}
