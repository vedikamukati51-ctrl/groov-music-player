package com.cadence.player.model;

/**
 * Thrown when saving, loading, importing, or exporting playlists/library state fails.
 */
public class PlaylistStorageException extends Exception {

    public PlaylistStorageException(String message) {
        super(message);
    }

    public PlaylistStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
