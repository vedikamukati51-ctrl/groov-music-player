package com.cadence.player.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a named, ordered collection of tracks.
 */
public class Playlist implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private final List<Track> tracks;
    private final long createdAtEpochMs;

    public Playlist(String name) {
        this.id = UUID.randomUUID().toString();
        this.name = Objects.requireNonNull(name, "Playlist name must not be null").trim();
        this.tracks = new ArrayList<>();
        this.createdAtEpochMs = System.currentTimeMillis();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name.trim();
        }
    }

    public long getCreatedAtEpochMs() {
        return createdAtEpochMs;
    }

    public List<Track> getTracks() {
        return Collections.unmodifiableList(tracks);
    }

    public int size() {
        return tracks.size();
    }

    public boolean isEmpty() {
        return tracks.isEmpty();
    }

    public boolean containsTrack(Track track) {
        return tracks.contains(track);
    }

    public boolean addTrack(Track track) {
        if (track == null || tracks.contains(track)) {
            return false;
        }
        return tracks.add(track);
    }

    public int addTracks(List<Track> incoming) {
        int added = 0;
        for (Track track : incoming) {
            if (addTrack(track)) {
                added++;
            }
        }
        return added;
    }

    public Track removeTrackAt(int index) {
        if (index < 0 || index >= tracks.size()) {
            return null;
        }
        return tracks.remove(index);
    }

    public boolean removeTrack(Track track) {
        return tracks.remove(track);
    }

    public void clear() {
        tracks.clear();
    }

    public boolean moveTrack(int fromIndex, int toIndex) {
        if (fromIndex < 0 || fromIndex >= tracks.size()
                || toIndex < 0 || toIndex >= tracks.size()
                || fromIndex == toIndex) {
            return false;
        }
        Track item = tracks.remove(fromIndex);
        tracks.add(toIndex, item);
        return true;
    }

    public double getTotalDurationSeconds() {
        double sum = 0.0;
        for (Track t : tracks) {
            sum += t.getDurationSeconds();
        }
        return sum;
    }

    @Override
    public String toString() {
        return name + " (" + tracks.size() + ")";
    }
}
