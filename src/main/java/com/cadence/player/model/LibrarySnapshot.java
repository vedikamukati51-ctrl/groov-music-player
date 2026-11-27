package com.cadence.player.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Serializable snapshot of user library, playlists, playback history, and preferences.
 */
public class LibrarySnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private List<Track> libraryTracks = new ArrayList<>();
    private List<Playlist> playlists = new ArrayList<>();
    private List<Track> recentlyPlayed = new ArrayList<>();
    private int volumePercent = 80;
    private boolean muted = false;
    private boolean shuffleEnabled = false;
    private RepeatMode repeatMode = RepeatMode.OFF;
    private boolean darkTheme = false;

    public List<Track> getLibraryTracks() {
        return libraryTracks;
    }

    public void setLibraryTracks(List<Track> libraryTracks) {
        this.libraryTracks = libraryTracks != null ? new ArrayList<>(libraryTracks) : new ArrayList<>();
    }

    public List<Playlist> getPlaylists() {
        return playlists;
    }

    public void setPlaylists(List<Playlist> playlists) {
        this.playlists = playlists != null ? new ArrayList<>(playlists) : new ArrayList<>();
    }

    public List<Track> getRecentlyPlayed() {
        return recentlyPlayed;
    }

    public void setRecentlyPlayed(List<Track> recentlyPlayed) {
        this.recentlyPlayed = recentlyPlayed != null ? new ArrayList<>(recentlyPlayed) : new ArrayList<>();
    }

    public int getVolumePercent() {
        return volumePercent;
    }

    public void setVolumePercent(int volumePercent) {
        this.volumePercent = Math.max(0, Math.min(100, volumePercent));
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public boolean isShuffleEnabled() {
        return shuffleEnabled;
    }

    public void setShuffleEnabled(boolean shuffleEnabled) {
        this.shuffleEnabled = shuffleEnabled;
    }

    public RepeatMode getRepeatMode() {
        return repeatMode;
    }

    public void setRepeatMode(RepeatMode repeatMode) {
        this.repeatMode = repeatMode != null ? repeatMode : RepeatMode.OFF;
    }

    public boolean isDarkTheme() {
        return darkTheme;
    }

    public void setDarkTheme(boolean darkTheme) {
        this.darkTheme = darkTheme;
    }
}
