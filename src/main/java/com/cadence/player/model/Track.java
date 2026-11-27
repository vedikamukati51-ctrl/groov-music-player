package com.cadence.player.model;

import java.io.File;
import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable-identity model representing a local audio track and its metadata.
 */
public class Track implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String filePath;
    private String title;
    private String artist;
    private String album;
    private final String format;
    private double durationSeconds;
    private final long fileSizeBytes;
    private int playCount;
    private long lastPlayedEpochMs;
    private transient byte[] albumArtBytes;

    public Track(String filePath, String title, String artist, String album,
                 String format, double durationSeconds, long fileSizeBytes) {
        this.id = UUID.randomUUID().toString();
        this.filePath = Objects.requireNonNull(filePath, "filePath must not be null");
        this.title = title != null && !title.isBlank() ? title.trim() : new File(filePath).getName();
        this.artist = artist != null && !artist.isBlank() ? artist.trim() : "Unknown Artist";
        this.album = album != null && !album.isBlank() ? album.trim() : "Unknown Album";
        this.format = format != null ? format.toUpperCase() : "AUDIO";
        this.durationSeconds = Math.max(0.0, durationSeconds);
        this.fileSizeBytes = Math.max(0L, fileSizeBytes);
    }

    public String getId() {
        return id;
    }

    public String getFilePath() {
        return filePath;
    }

    public File toFile() {
        return new File(filePath);
    }

    public boolean exists() {
        File f = toFile();
        return f.exists() && f.isFile();
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        if (title != null && !title.isBlank()) {
            this.title = title.trim();
        }
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        if (artist != null && !artist.isBlank()) {
            this.artist = artist.trim();
        }
    }

    public String getAlbum() {
        return album;
    }

    public void setAlbum(String album) {
        if (album != null && !album.isBlank()) {
            this.album = album.trim();
        }
    }

    public String getFormat() {
        return format;
    }

    public double getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(double durationSeconds) {
        this.durationSeconds = Math.max(0.0, durationSeconds);
    }

    public long getFileSizeBytes() {
        return fileSizeBytes;
    }

    public int getPlayCount() {
        return playCount;
    }

    public long getLastPlayedEpochMs() {
        return lastPlayedEpochMs;
    }

    public void markPlayed(long epochMs) {
        this.playCount++;
        this.lastPlayedEpochMs = epochMs;
    }

    public byte[] getAlbumArtBytes() {
        return albumArtBytes;
    }

    public void setAlbumArtBytes(byte[] albumArtBytes) {
        this.albumArtBytes = albumArtBytes;
    }

    public boolean matchesQuery(String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String q = query.trim().toLowerCase();
        return title.toLowerCase().contains(q)
                || artist.toLowerCase().contains(q)
                || album.toLowerCase().contains(q)
                || format.toLowerCase().contains(q)
                || new File(filePath).getName().toLowerCase().contains(q);
    }

    public String getFormattedDuration() {
        return formatSeconds(durationSeconds);
    }

    public String getFormattedFileSize() {
        if (fileSizeBytes < 1024) {
            return fileSizeBytes + " B";
        }
        double kb = fileSizeBytes / 1024.0;
        if (kb < 1024.0) {
            return String.format("%.1f KB", kb);
        }
        double mb = kb / 1024.0;
        return String.format("%.2f MB", mb);
    }

    public static String formatSeconds(double totalSeconds) {
        if (totalSeconds <= 0 || Double.isNaN(totalSeconds) || Double.isInfinite(totalSeconds)) {
            return "00:00";
        }
        long rounded = Math.round(totalSeconds);
        long hours = rounded / 3600;
        long minutes = (rounded % 3600) / 60;
        long seconds = rounded % 60;
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%02d:%02d", minutes, seconds);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Track other)) return false;
        return filePath.equalsIgnoreCase(other.filePath);
    }

    @Override
    public int hashCode() {
        return filePath.toLowerCase().hashCode();
    }

    @Override
    public String toString() {
        return title + " - " + artist;
    }
}
