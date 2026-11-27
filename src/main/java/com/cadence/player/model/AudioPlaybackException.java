package com.cadence.player.model;

/**
 * Thrown when loading, decoding, or playing an audio file fails.
 */
public class AudioPlaybackException extends Exception {

    public AudioPlaybackException(String message) {
        super(message);
    }

    public AudioPlaybackException(String message, Throwable cause) {
        super(message, cause);
    }
}
