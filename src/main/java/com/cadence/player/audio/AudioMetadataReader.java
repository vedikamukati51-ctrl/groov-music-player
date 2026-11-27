package com.cadence.player.audio;

import com.cadence.player.model.AudioPlaybackException;
import com.cadence.player.model.Track;
import com.mpatric.mp3agic.ID3v1;
import com.mpatric.mp3agic.ID3v2;
import com.mpatric.mp3agic.Mp3File;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import java.io.File;
import java.util.Locale;
import java.util.Set;

/**
 * Reads audio metadata (title, artist, album, duration, album art) from local music files.
 */
public final class AudioMetadataReader {

    public static final Set<String> SUPPORTED_EXTENSIONS = Set.of("mp3", "wav", "aiff", "aif", "au");

    private AudioMetadataReader() {
    }

    public static boolean isSupportedFile(File file) {
        if (file == null || !file.isFile()) {
            return false;
        }
        return SUPPORTED_EXTENSIONS.contains(getExtension(file.getName()));
    }

    public static String getExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /**
     * Validates and extracts metadata for the given audio file.
     */
    public static Track readTrack(File file) throws AudioPlaybackException {
        if (file == null) {
            throw new AudioPlaybackException("No audio file was specified.");
        }
        if (!file.exists() || !file.isFile()) {
            throw new AudioPlaybackException("Audio file does not exist: " + file.getName());
        }
        if (!file.canRead()) {
            throw new AudioPlaybackException("Permission denied reading file: " + file.getName());
        }
        if (file.length() == 0) {
            throw new AudioPlaybackException("Audio file is empty: " + file.getName());
        }

        String ext = getExtension(file.getName());
        if (!SUPPORTED_EXTENSIONS.contains(ext)) {
            throw new AudioPlaybackException("Unsupported audio format: ." + (ext.isEmpty() ? "unknown" : ext));
        }

        String baseName = stripExtension(file.getName());
        String[] parsed = splitArtistAndTitle(baseName);
        String artist = parsed[0];
        String title = parsed[1];
        String album = "Local Library";
        double durationSeconds = 0.0;

        if ("mp3".equals(ext)) {
            try {
                Mp3File mp3 = new Mp3File(file);
                durationSeconds = mp3.getLengthInSeconds();
                if (mp3.hasId3v2Tag()) {
                    ID3v2 tag = mp3.getId3v2Tag();
                    if (isPresent(tag.getTitle())) title = tag.getTitle().trim();
                    if (isPresent(tag.getArtist())) artist = tag.getArtist().trim();
                    if (isPresent(tag.getAlbum())) album = tag.getAlbum().trim();
                } else if (mp3.hasId3v1Tag()) {
                    ID3v1 tag = mp3.getId3v1Tag();
                    if (isPresent(tag.getTitle())) title = tag.getTitle().trim();
                    if (isPresent(tag.getArtist())) artist = tag.getArtist().trim();
                    if (isPresent(tag.getAlbum())) album = tag.getAlbum().trim();
                }
            } catch (Exception e) {
                durationSeconds = readJavaSoundDuration(file);
                if (durationSeconds <= 0) {
                    throw new AudioPlaybackException("Unable to read MP3 file '" + file.getName() + "': " + e.getMessage(), e);
                }
            }
        } else {
            durationSeconds = readJavaSoundDuration(file);
            if (durationSeconds <= 0) {
                throw new AudioPlaybackException("Invalid or corrupted audio file: " + file.getName());
            }
        }

        return new Track(
                file.getAbsolutePath(),
                title,
                artist,
                album,
                ext.toUpperCase(Locale.ROOT),
                durationSeconds,
                file.length()
        );
    }

    /**
     * Reads embedded ID3v2 album artwork on demand for the active track.
     */
    public static byte[] readAlbumArt(Track track) {
        if (track == null || !"MP3".equalsIgnoreCase(track.getFormat())) {
            return null;
        }
        try {
            Mp3File mp3 = new Mp3File(track.toFile());
            if (mp3.hasId3v2Tag()) {
                return mp3.getId3v2Tag().getAlbumImage();
            }
        } catch (Exception ignored) {
            // Artwork is optional; fallback graphic is shown in UI.
        }
        return null;
    }

    private static double readJavaSoundDuration(File file) {
        try {
            AudioFileFormat fileFormat = AudioSystem.getAudioFileFormat(file);
            AudioFormat format = fileFormat.getFormat();
            int frameLength = fileFormat.getFrameLength();
            float frameRate = format.getFrameRate();
            if (frameLength > 0 && frameRate > 0) {
                return frameLength / (double) frameRate;
            }
            Object durationProp = fileFormat.properties().get("duration");
            if (durationProp instanceof Long micros && micros > 0) {
                return micros / 1_000_000.0;
            }
        } catch (Exception ignored) {
            // Handled by caller.
        }
        return 0.0;
    }

    private static String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    private static String[] splitArtistAndTitle(String baseName) {
        int sep = baseName.indexOf(" - ");
        if (sep > 0 && sep + 3 < baseName.length()) {
            return new String[]{baseName.substring(0, sep).trim(), baseName.substring(sep + 3).trim()};
        }
        return new String[]{"Unknown Artist", baseName.trim()};
    }

    private static boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }
}
