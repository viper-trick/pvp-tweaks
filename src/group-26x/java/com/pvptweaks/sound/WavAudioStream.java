package com.pvptweaks.sound;

import it.unimi.dsi.fastutil.floats.FloatConsumer;
import net.minecraft.client.sounds.FloatSampleSource;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.io.InputStream;

/** Lets the game play a WAV file. */
public class WavAudioStream implements FloatSampleSource {
    private final Wav wav;
    private final AudioFormat format;
    private int next = 0;

    public WavAudioStream(InputStream is) throws IOException {
        try (is) {
            Wav file = Wav.read(is);
            this.wav = file.channels() > 2 ? file.mono() : file;
        }
        this.format = new AudioFormat(wav.sampleRate(), 16, wav.channels(), true, false);
    }

    @Override
    public AudioFormat getFormat() {
        return this.format;
    }

    @Override
    public boolean readChunk(FloatConsumer consumer) {
        short[] samples = wav.samples();
        if (next >= samples.length) return false;
        for (int end = Math.min(samples.length, next + 4096); next < end; next++) consumer.accept(samples[next] / 32768.0f);
        return true;
    }

    @Override
    public void close() {}
}
