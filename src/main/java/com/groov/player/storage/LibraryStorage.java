package com.groov.player.storage;

import com.groov.player.model.LibraryData;
import com.groov.player.model.Song;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Handles file scanning, audio duration reading, demo WAV generation,
 * and saving/loading LibraryData using Java Serialization.
 */
public class LibraryStorage {

    private final File dataDir;
    private final File saveFile;

    public LibraryStorage() {
        this(resolveDefaultDir());
    }

    public LibraryStorage(Path customDir) {
        this.dataDir = customDir.toFile();
        this.saveFile = new File(this.dataDir, "library.ser");
    }

    private static Path resolveDefaultDir() {
        String appData = System.getenv("APPDATA");
        if (appData != null && !appData.isBlank()) {
            return Paths.get(appData, "GROOV");
        }
        return Paths.get(System.getProperty("user.home"), ".groov");
    }

    public File getDemoDir() {
        return new File(dataDir, "demos");
    }

    public void save(LibraryData data) throws IOException {
        if (!dataDir.exists() && !dataDir.mkdirs()) {
            throw new IOException("Could not create data folder: " + dataDir.getAbsolutePath());
        }
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(saveFile))) {
            out.writeObject(data);
        }
    }

    public LibraryData load() throws IOException, ClassNotFoundException {
        if (!saveFile.exists()) {
            return new LibraryData();
        }
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(saveFile))) {
            Object obj = in.readObject();
            if (obj instanceof LibraryData data) {
                return data;
            }
            return new LibraryData();
        }
    }

    public static boolean isSupportedAudio(File file) {
        if (file == null || !file.isFile()) {
            return false;
        }
        String ext = getExtension(file.getName());
        return ext.equals("wav") || ext.equals("mp3") || ext.equals("aiff") || ext.equals("aif") || ext.equals("au");
    }

    public static Song readSong(File file) throws IOException {
        if (file == null || !file.exists() || !file.isFile() || file.length() == 0) {
            throw new IOException("Invalid or empty audio file.");
        }
        String ext = getExtension(file.getName());
        if (!isSupportedAudio(file)) {
            throw new IOException("Unsupported audio format: " + file.getName());
        }

        double duration = readDurationSeconds(file);
        String baseName = file.getName().replaceFirst("\\.[^.]+$", "");
        String artist = "Unknown Artist";
        String title = baseName;
        int sep = baseName.indexOf(" - ");
        if (sep > 0 && sep + 3 < baseName.length()) {
            artist = baseName.substring(0, sep).trim();
            title = baseName.substring(sep + 3).trim();
        }

        return new Song(file.getAbsolutePath(), title, artist, ext.toUpperCase(Locale.ROOT), duration);
    }

    public static void collectSongs(File target, ArrayList<Song> results, List<String> errors) {
        if (target == null || !target.exists()) {
            return;
        }
        if (target.isDirectory()) {
            File[] children = target.listFiles();
            if (children != null) {
                for (File child : children) {
                    collectSongs(child, results, errors);
                }
            }
            return;
        }
        if (isSupportedAudio(target)) {
            try {
                Song song = readSong(target);
                if (!results.contains(song)) {
                    results.add(song);
                }
            } catch (IOException e) {
                errors.add(target.getName() + ": " + e.getMessage());
            }
        }
    }

    private static double readDurationSeconds(File file) {
        try {
            AudioFileFormat fileFormat = AudioSystem.getAudioFileFormat(file);
            AudioFormat format = fileFormat.getFormat();
            if (fileFormat.getFrameLength() > 0 && format.getFrameRate() > 0) {
                return fileFormat.getFrameLength() / (double) format.getFrameRate();
            }
            Object durationProp = fileFormat.properties().get("duration");
            if (durationProp instanceof Long micros && micros > 0) {
                return micros / 1_000_000.0;
            }
        } catch (Exception ignored) {
        }
        return 0.0;
    }

    private static String getExtension(String name) {
        int dot = name.lastIndexOf('.');
        return (dot > 0 && dot < name.length() - 1) ? name.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
    }

    /**
     * Generates 3 pleasant sample WAV tracks for testing and project demos.
     */
    public static ArrayList<File> generateDemoWavs(File outputDir) throws IOException {
        if (!outputDir.exists() && !outputDir.mkdirs()) {
            throw new IOException("Cannot create demo folder.");
        }
        ArrayList<File> created = new ArrayList<>();
        created.add(writeToneWav(new File(outputDir, "Aurora Drift - Midnight Arpeggio.wav"),
                new double[]{261.63, 329.63, 392.00, 493.88, 523.25, 392.00}, 12.0));
        created.add(writeToneWav(new File(outputDir, "Kairo Pulse - Velvet Horizon.wav"),
                new double[]{220.00, 261.63, 329.63, 440.00, 392.00, 293.66}, 12.0));
        created.add(writeToneWav(new File(outputDir, "Lumen Echo - Solar Groov.wav"),
                new double[]{293.66, 369.99, 440.00, 587.33, 440.00, 369.99}, 12.0));
        return created;
    }

    private static File writeToneWav(File dest, double[] notes, double seconds) throws IOException {
        float sampleRate = 44100.0f;
        int totalFrames = (int) (sampleRate * seconds);
        byte[] pcm = new byte[totalFrames * 2];
        double stepSec = 0.5;

        for (int i = 0; i < totalFrames; i++) {
            double t = i / (double) sampleRate;
            int step = (int) (t / stepSec);
            double localT = t - step * stepSec;
            double freq = notes[step % notes.length];

            double env = Math.min(1.0, localT / 0.03) * Math.min(1.0, Math.max(0.0, (stepSec - localT) / 0.08));
            double wave = (Math.sin(2.0 * Math.PI * freq * t) + 0.35 * Math.sin(2.0 * Math.PI * freq * 1.5 * t)) * 0.30 * env;
            short sample = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, wave * 32767.0));
            pcm[i * 2] = (byte) (sample & 0xFF);
            pcm[i * 2 + 1] = (byte) ((sample >> 8) & 0xFF);
        }

        AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
        try (ByteArrayInputStream bais = new ByteArrayInputStream(pcm);
             AudioInputStream ais = new AudioInputStream(bais, format, totalFrames)) {
            AudioSystem.write(ais, AudioFileFormat.Type.WAVE, dest);
        }
        return dest;
    }
}
