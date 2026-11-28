package com.groov.player.model;

import java.io.Serializable;
import java.util.ArrayList;

/**
 * Serializable container for saving the music library, playlists, recently played list, and settings.
 */
public class LibraryData implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String REPEAT_OFF = "OFF";
    public static final String REPEAT_ALL = "ALL";
    public static final String REPEAT_ONE = "ONE";

    private ArrayList<Song> allSongs = new ArrayList<>();
    private ArrayList<Playlist> playlists = new ArrayList<>();
    private ArrayList<Song> recentlyPlayed = new ArrayList<>();
    private int volume = 80;
    private boolean shuffle = false;
    private String repeatMode = REPEAT_OFF;

    public ArrayList<Song> getAllSongs() {
        return allSongs;
    }

    public ArrayList<Playlist> getPlaylists() {
        return playlists;
    }

    public ArrayList<Song> getRecentlyPlayed() {
        return recentlyPlayed;
    }

    public int getVolume() {
        return volume;
    }

    public void setVolume(int volume) {
        this.volume = Math.max(0, Math.min(100, volume));
    }

    public boolean isShuffle() {
        return shuffle;
    }

    public void setShuffle(boolean shuffle) {
        this.shuffle = shuffle;
    }

    public String getRepeatMode() {
        return repeatMode;
    }

    public void setRepeatMode(String repeatMode) {
        this.repeatMode = repeatMode != null ? repeatMode : REPEAT_OFF;
    }
}
