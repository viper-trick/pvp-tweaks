package com.pvptweaks.sound;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * One sound in memory, and reading and writing it as a WAV file.
 * Java's own AudioSystem is not used on purpose: it asks the computer's sound card first,
 * and when that gets stuck the whole game freezes with it.
 */
public record Wav(int sampleRate, int channels, short[] samples) {

    public static Wav read(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            return read(in);
        }
    }

    public static Wav read(InputStream in) throws IOException {
        ByteBuffer file = ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
        if (file.remaining() < 12 || file.getInt() != 0x46464952) throw new IOException("Not a WAV file");
        file.position(12);

        int encoding = 0, channels = 0, rate = 0, bits = 0;
        while (file.remaining() >= 8) {
            int name = file.getInt();
            long size = file.getInt() & 0xFFFFFFFFL;
            int start = file.position();
            int length = (int) Math.min(size, file.remaining());
            if (name == 0x20746D66 && length >= 16) { // "fmt "
                encoding = file.getShort() & 0xFFFF;
                channels = file.getShort() & 0xFFFF;
                rate = file.getInt();
                bits = file.getShort(start + 14) & 0xFFFF;
                if (encoding == 0xFFFE && length >= 26) encoding = file.getShort(start + 24) & 0xFFFF;
            } else if (name == 0x61746164) { // "data"
                if (channels < 1 || rate < 1) throw new IOException("WAV file without a format");
                return new Wav(rate, channels,
                        samples(file.slice(start, length).order(ByteOrder.LITTLE_ENDIAN), encoding, bits));
            }
            file.position((int) Math.min(file.limit(), start + length + (size & 1)));
        }
        throw new EOFException("WAV file without sound data");
    }

    private static short[] samples(ByteBuffer data, int encoding, int bits) throws IOException {
        boolean decimal = encoding == 3 && (bits == 32 || bits == 64);
        if (!decimal && (encoding != 1 || bits != 8 && bits != 16 && bits != 24 && bits != 32)) {
            throw new IOException("Unsupported WAV type " + encoding + " with " + bits + " bits");
        }
        int bytes = bits / 8;
        short[] out = new short[data.remaining() / bytes];
        for (int i = 0, at = 0; i < out.length; i++, at += bytes) {
            if (decimal) {
                double v = bits == 32 ? data.getFloat(at) : data.getDouble(at);
                out[i] = (short) (Math.max(-1.0, Math.min(1.0, v)) * Short.MAX_VALUE);
            } else if (bits == 8) {
                out[i] = (short) (((data.get(at) & 0xFF) - 128) << 8);
            } else {
                out[i] = data.getShort(at + bytes - 2); // the two loudest bytes
            }
        }
        return out;
    }

    public int frames() { return samples.length / channels; }

    public double seconds() { return (double) frames() / sampleRate; }

    /** One channel. The game only makes one-channel sounds quieter with distance. */
    public Wav mono() {
        if (channels == 1) return this;
        short[] out = new short[frames()];
        for (int i = 0; i < out.length; i++) {
            int sum = 0;
            for (int c = 0; c < channels; c++) sum += samples[i * channels + c];
            out[i] = (short) (sum / channels);
        }
        return new Wav(sampleRate, 1, out);
    }

    public void write(Path file) throws IOException {
        int size = samples.length * 2;
        ByteBuffer out = ByteBuffer.allocate(44 + size).order(ByteOrder.LITTLE_ENDIAN);
        out.putInt(0x46464952).putInt(36 + size).putInt(0x45564157); // "RIFF", "WAVE"
        out.putInt(0x20746D66).putInt(16).putShort((short) 1).putShort((short) channels);
        out.putInt(sampleRate).putInt(sampleRate * channels * 2).putShort((short) (channels * 2)).putShort((short) 16);
        out.putInt(0x61746164).putInt(size);
        for (short s : samples) out.putShort(s);
        Files.write(file, out.array());
    }
}
