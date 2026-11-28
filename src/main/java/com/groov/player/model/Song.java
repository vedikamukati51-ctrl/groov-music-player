package com.groov.player.model;

import java.io.File;
import java.io.Serializable;

/**
 * Represents a music track stored on disk.
 */
public class Song implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String filePath;
    private final String title;
    private final String artist;
    private final String format;
    private double durationSeconds;

    public Song(String filePath, String title, String artist, String format, double durationSeconds) {
        this.filePath = filePath;
        this.title = (title != null && !title.isBlank()) ? title.trim() : new File(filePath).getName();
        this.artist = (artist != null && !artist.isBlank()) ? artist.trim() : "Unknown Artist";
        this.format = (format != null) ? format.toUpperCase() : "AUDIO";
        this.durationSeconds = Math.max(0.0, durationSeconds);
    }

    public String getFilePath() {
        return filePath;
    }

    public File toFile() {
        return new File(filePath);
    }

    public boolean exists() {
        File file = toFile();
        return file.exists() && file.isFile();
    }

    public String getTitle() {
        return title;
    }

    public String getArtist() {
        return artist;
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

    public String getFormattedDuration() {
        return formatTime(durationSeconds);
    }

    public boolean matches(String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String q = query.trim().toLowerCase();
        return title.toLowerCase().contains(q)
                || artist.toLowerCase().contains(q)
                || format.toLowerCase().contains(q)
                || toFile().getName().toLowerCase().contains(q);
    }

    public static String formatTime(double totalSeconds) {
        if (totalSeconds <= 0 || Double.isNaN(totalSeconds)) {
            return "00:00";
        }
        long sec = Math.round(totalSeconds);
        long minutes = sec / 60;
        long seconds = sec % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Song other)) return false;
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
