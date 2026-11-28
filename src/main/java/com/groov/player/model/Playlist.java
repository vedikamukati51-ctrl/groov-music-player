package com.groov.player.model;

import java.io.Serializable;
import java.util.ArrayList;

/**
 * Represents a named playlist backed by an ArrayList of songs.
 */
public class Playlist implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    private final ArrayList<Song> songs = new ArrayList<>();

    public Playlist(String name) {
        this.name = name.trim();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name.trim();
        }
    }

    public ArrayList<Song> getSongs() {
        return songs;
    }

    public boolean addSong(Song song) {
        if (song == null || songs.contains(song)) {
            return false;
        }
        return songs.add(song);
    }

    public boolean removeSong(Song song) {
        return songs.remove(song);
    }

    public int size() {
        return songs.size();
    }

    @Override
    public String toString() {
        return name + " (" + songs.size() + ")";
    }
}
