package com.cadence.player.model;

/**
 * Represents the repeat behavior for playlist playback.
 */
public enum RepeatMode {
    OFF("Repeat: Off"),
    REPEAT_ALL("Repeat: All"),
    REPEAT_ONE("Repeat: One");

    private final String label;

    RepeatMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Cycles to the next repeat mode in order: OFF -> REPEAT_ALL -> REPEAT_ONE -> OFF.
     */
    public RepeatMode next() {
        return switch (this) {
            case OFF -> REPEAT_ALL;
            case REPEAT_ALL -> REPEAT_ONE;
            case REPEAT_ONE -> OFF;
        };
    }
}
