package com.cadence.player.storage;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates clean polyphonic WAV demo tracks for offline testing and project demonstrations.
 */
public final class SampleAudioGenerator {

    private static final float SAMPLE_RATE = 44100.0f;

    private SampleAudioGenerator() {
    }

    public static List<File> generateDemoPack(Path outputDir) throws IOException {
        Files.createDirectories(outputDir);
        List<File> files = new ArrayList<>();

        files.add(writeTrack(
                outputDir.resolve("Aurora Drift - Midnight Arpeggio.wav").toFile(),
                new double[]{261.63, 329.63, 392.00, 493.88, 523.25, 392.00, 329.63, 293.66},
                14.0,
                0.45
        ));

        files.add(writeTrack(
                outputDir.resolve("Kairo Pulse - Velvet Horizon.wav").toFile(),
                new double[]{220.00, 261.63, 329.63, 440.00, 392.00, 329.63, 293.66, 261.63},
                14.0,
                0.55
        ));

        files.add(writeTrack(
                outputDir.resolve("Lumen Echo - Solar Cadence.wav").toFile(),
                new double[]{293.66, 369.99, 440.00, 587.33, 554.37, 440.00, 369.99, 329.63},
                14.0,
                0.40
        ));

        return files;
    }

    private static File writeTrack(File destination, double[] notes, double durationSeconds, double noteLengthSec)
            throws IOException {
        int totalFrames = (int) (SAMPLE_RATE * durationSeconds);
        byte[] pcm = new byte[totalFrames * 2];

        for (int frame = 0; frame < totalFrames; frame++) {
            double t = frame / (double) SAMPLE_RATE;
            int step = (int) (t / noteLengthSec);
            double localT = t - (step * noteLengthSec);
            double freq = notes[step % notes.length];

            // Warm ADSR-like envelope per note
            double attack = Math.min(1.0, localT / 0.03);
            double release = Math.min(1.0, Math.max(0.0, (noteLengthSec - localT) / 0.08));
            double env = attack * release;

            // Global fade in/out for seamless track edges
            double fadeIn = Math.min(1.0, t / 0.4);
            double fadeOut = Math.min(1.0, Math.max(0.0, (durationSeconds - t) / 0.6));
            double masterEnv = env * fadeIn * fadeOut;

            double fundamental = Math.sin(2.0 * Math.PI * freq * t);
            double fifth = 0.35 * Math.sin(2.0 * Math.PI * (freq * 1.5) * t);
            double subBass = 0.40 * Math.sin(2.0 * Math.PI * (freq * 0.5) * t);
            double shimmer = 0.15 * Math.sin(2.0 * Math.PI * (freq * 2.0) * t);

            double mixed = (fundamental + fifth + subBass + shimmer) * 0.28 * masterEnv;
            short sample = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, mixed * 32767.0));
            pcm[frame * 2] = (byte) (sample & 0xFF);
            pcm[frame * 2 + 1] = (byte) ((sample >> 8) & 0xFF);
        }

        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        try (ByteArrayInputStream bais = new ByteArrayInputStream(pcm);
             AudioInputStream ais = new AudioInputStream(bais, format, totalFrames)) {
            AudioSystem.write(ais, AudioFileFormat.Type.WAVE, destination);
        }
        return destination;
    }
}
