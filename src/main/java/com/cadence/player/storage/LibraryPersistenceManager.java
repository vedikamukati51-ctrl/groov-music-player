package com.cadence.player.storage;

import com.cadence.player.audio.AudioMetadataReader;
import com.cadence.player.model.AudioPlaybackException;
import com.cadence.player.model.LibrarySnapshot;
import com.cadence.player.model.Playlist;
import com.cadence.player.model.PlaylistStorageException;
import com.cadence.player.model.Track;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles persistence of the user library and playlists using Java Serialization,
 * as well as standard M3U playlist import and export.
 */
public class LibraryPersistenceManager {

    private static final String APP_DIR_NAME = "GROOVPlayer";
    private static final String SNAPSHOT_FILE = "library.ser";

    private final Path dataDirectory;
    private final Path snapshotPath;

    public LibraryPersistenceManager() {
        this(resolveDefaultDataDirectory());
    }

    public LibraryPersistenceManager(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
        this.snapshotPath = dataDirectory.resolve(SNAPSHOT_FILE);
    }

    public static Path resolveDefaultDataDirectory() {
        String appData = System.getenv("APPDATA");
        if (appData != null && !appData.isBlank()) {
            return Paths.get(appData, APP_DIR_NAME);
        }
        return Paths.get(System.getProperty("user.home"), ".groov-player");
    }

    public Path getDataDirectory() {
        return dataDirectory;
    }

    public Path getDemoDirectory() {
        return dataDirectory.resolve("demos");
    }

    public void saveSnapshot(LibrarySnapshot snapshot) throws PlaylistStorageException {
        try {
            Files.createDirectories(dataDirectory);
            try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(snapshotPath.toFile()))) {
                oos.writeObject(snapshot);
            }
        } catch (IOException e) {
            throw new PlaylistStorageException("Failed to save library data: " + e.getMessage(), e);
        }
    }

    public LibrarySnapshot loadSnapshot() throws PlaylistStorageException {
        if (!Files.exists(snapshotPath)) {
            return new LibrarySnapshot();
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(snapshotPath.toFile()))) {
            Object obj = ois.readObject();
            if (obj instanceof LibrarySnapshot snapshot) {
                return snapshot;
            }
            throw new PlaylistStorageException("Saved library file has an unexpected format.");
        } catch (IOException | ClassNotFoundException e) {
            throw new PlaylistStorageException("Failed to load saved library: " + e.getMessage(), e);
        }
    }

    public void exportM3U(Playlist playlist, File destination) throws PlaylistStorageException {
        if (playlist == null || destination == null) {
            throw new PlaylistStorageException("Playlist and destination file are required.");
        }
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(destination), StandardCharsets.UTF_8))) {
            writer.write("#EXTM3U");
            writer.newLine();
            for (Track track : playlist.getTracks()) {
                long seconds = Math.round(track.getDurationSeconds());
                writer.write("#EXTINF:" + seconds + "," + track.getArtist() + " - " + track.getTitle());
                writer.newLine();
                writer.write(track.getFilePath());
                writer.newLine();
            }
        } catch (IOException e) {
            throw new PlaylistStorageException("Could not export playlist to M3U: " + e.getMessage(), e);
        }
    }

    public List<Track> importM3U(File source) throws PlaylistStorageException {
        if (source == null || !source.isFile()) {
            throw new PlaylistStorageException("M3U file does not exist.");
        }
        List<Track> imported = new ArrayList<>();
        File baseDir = source.getParentFile();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(source), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                File audioFile = new File(trimmed);
                if (!audioFile.isAbsolute() && baseDir != null) {
                    audioFile = new File(baseDir, trimmed);
                }
                if (AudioMetadataReader.isSupportedFile(audioFile)) {
                    try {
                        imported.add(AudioMetadataReader.readTrack(audioFile));
                    } catch (AudioPlaybackException ignored) {
                        // Skip unreadable/missing entries in an M3U file.
                    }
                }
            }
        } catch (IOException e) {
            throw new PlaylistStorageException("Could not read M3U playlist: " + e.getMessage(), e);
        }
        return imported;
    }
}
