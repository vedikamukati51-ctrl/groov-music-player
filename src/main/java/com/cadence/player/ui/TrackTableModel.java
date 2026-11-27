package com.cadence.player.ui;

import com.cadence.player.model.Track;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * Table model backing the main track listing.
 */
public class TrackTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"#", "Title", "Artist", "Album", "Format", "Duration"};
    private List<Track> tracks = new ArrayList<>();
    private Track activeTrack;

    public void setTracks(List<Track> tracks, Track activeTrack) {
        this.tracks = tracks != null ? new ArrayList<>(tracks) : new ArrayList<>();
        this.activeTrack = activeTrack;
        fireTableDataChanged();
    }

    public void setActiveTrack(Track activeTrack) {
        this.activeTrack = activeTrack;
        fireTableDataChanged();
    }

    public Track getTrackAt(int row) {
        if (row < 0 || row >= tracks.size()) {
            return null;
        }
        return tracks.get(row);
    }

    public int indexOf(Track track) {
        return track != null ? tracks.indexOf(track) : -1;
    }

    @Override
    public int getRowCount() {
        return tracks.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Track track = tracks.get(rowIndex);
        boolean isCurrent = track.equals(activeTrack);
        return switch (columnIndex) {
            case 0 -> isCurrent ? "▶" : String.valueOf(rowIndex + 1);
            case 1 -> track.getTitle();
            case 2 -> track.getArtist();
            case 3 -> track.getAlbum();
            case 4 -> track.getFormat();
            case 5 -> track.getFormattedDuration();
            default -> "";
        };
    }
}
