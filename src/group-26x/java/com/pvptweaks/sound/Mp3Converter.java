package com.pvptweaks.sound;

import com.pvptweaks.PvpTweaksMod;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import net.minecraft.client.sounds.JOrbisAudioStream;

import javax.sound.sampled.AudioFormat;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Mp3Converter {

    public static boolean convertToOgg(Path src, Path dest) {
        try (InputStream is = Files.newInputStream(src)) {
            byte[] magic = new byte[4];
            int read = is.read(magic);
            
            boolean isOgg = read >= 4 && magic[0] == 'O' && magic[1] == 'g' && magic[2] == 'g' && magic[3] == 'S';
            boolean isWav = read >= 4 && magic[0] == 'R' && magic[1] == 'I' && magic[2] == 'F' && magic[3] == 'F';
            
            if (isOgg) {
                is.close();
                boolean success = convertOggToMonoWav(src, dest);
                if (!success) {
                    Path wavPath = dest.resolveSibling(dest.getFileName() + ".tmp");
                    if (tryFfmpegConversion(src, wavPath)) {
                        try {
                            Files.deleteIfExists(dest);
                            Files.move(wavPath, dest);
                            return true;
                        } catch (IOException e) { }
                    }
                    Files.deleteIfExists(wavPath);
                    return false;
                }
                return true;
            } else if (isWav) {
                is.close();
                try {
                    Wav wav = Wav.read(src);
                    if (!src.equals(dest) || wav.channels() > 1) wav.mono().write(dest);
                    return true;
                } catch (IOException e) {
                    PvpTweaksMod.LOGGER.warn("[PVP Tweaks] {}: {}, trying ffmpeg", src, e.getMessage());
                }
            }
        } catch (IOException e) {
            PvpTweaksMod.LOGGER.error("[PVP Tweaks] Failed to read magic bytes of {}: {}", src, e.getMessage());
            return false;
        }

        // Assume MP3 (or other unsupported that JLayer might handle) and try to convert to WAV
        Path wavPath = dest.resolveSibling(dest.getFileName() + ".tmp");
        if (convertMp3ToWav(src, wavPath) || tryFfmpegConversion(src, wavPath)) {
            try {
                // Rename wav to ogg so PvpTweaksDynamicPack still finds it
                Files.deleteIfExists(dest);
                Files.move(wavPath, dest);
                return true;
            } catch (IOException e) {
                PvpTweaksMod.LOGGER.error("[PVP Tweaks] Failed to rename WAV to OGG: {}", e.getMessage());
            }
        }
        try { Files.deleteIfExists(wavPath); } catch (IOException ignored) {}
        return false;
    }

    private static boolean convertOggToMonoWav(Path src, Path dest) {
        try (InputStream oggIs = Files.newInputStream(src)) {
            JOrbisAudioStream oggStream = new JOrbisAudioStream(oggIs);
            ByteBuffer pcmBuffer = oggStream.readAll();
            AudioFormat format = oggStream.getFormat();
            oggStream.close();
            
            short[] samples = new short[pcmBuffer.remaining() / 2];
            pcmBuffer.order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples);
            Path wavPath = dest.resolveSibling(dest.getFileName() + ".tmp");
            new Wav((int) format.getSampleRate(), format.getChannels(), samples).mono().write(wavPath);

            Files.deleteIfExists(dest);
            Files.move(wavPath, dest);
            return true;
        } catch (Exception e) {
            PvpTweaksMod.LOGGER.error("[PVP Tweaks] OGG to Mono WAV conversion failed: {}", e.getMessage());
            return false;
        }
    }

    private static boolean convertMp3ToWav(Path src, Path dest) {
        try (InputStream is = new FileInputStream(src.toFile())) {
            Bitstream bitstream = new Bitstream(is);
            Decoder decoder = new Decoder();
            
            List<Short> pcmData = new ArrayList<>();
            int sampleRate = 44100;
            
            Header frame;
            while ((frame = bitstream.readFrame()) != null) {
                SampleBuffer output = (SampleBuffer) decoder.decodeFrame(frame, bitstream);
                sampleRate = output.getSampleFrequency();
                short[] pcm = output.getBuffer();
                int channels = output.getChannelCount();
                int length = output.getBufferLength();

                if (channels == 2) {
                    for (int i = 0; i < length; i += 2) {
                        int left = pcm[i];
                        int right = pcm[i+1];
                        int mono = (left + right) / 2;
                        pcmData.add((short)mono);
                    }
                } else {
                    for (int i = 0; i < length; i++) {
                        pcmData.add(pcm[i]);
                    }
                }
                bitstream.closeFrame();
            }
            
            if (pcmData.isEmpty()) return false; // not an MP3 at all
            short[] samples = new short[pcmData.size()];
            for (int i = 0; i < samples.length; i++) samples[i] = pcmData.get(i);
            new Wav(sampleRate, 1, samples).write(dest);
            return true;
        } catch (Exception e) {
            PvpTweaksMod.LOGGER.error("[PVP Tweaks] MP3 to WAV conversion failed: {}", e.getMessage());
            return false;
        }
    }

    private static boolean tryFfmpegConversion(Path src, Path destWav) {
        try {
            Process p = new ProcessBuilder(
                "ffmpeg", "-y", "-i", src.toAbsolutePath().toString(),
                "-ac", "1", "-ar", "44100", "-f", "wav",
                destWav.toAbsolutePath().toString()
            ).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            if (!p.waitFor(60, java.util.concurrent.TimeUnit.SECONDS)) {
                p.destroyForcibly().waitFor();
                return false;
            }
            return p.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }
}
