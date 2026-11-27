package com.cadence.player.controller;

import com.cadence.player.audio.AudioEngine;
import com.cadence.player.audio.AudioMetadataReader;
import com.cadence.player.model.AudioPlaybackException;
import com.cadence.player.model.LibrarySnapshot;
import com.cadence.player.model.PlaybackState;
import com.cadence.player.model.Playlist;
import com.cadence.player.model.PlaylistStorageException;
import com.cadence.player.model.RepeatMode;
import com.cadence.player.model.Track;
import com.cadence.player.storage.LibraryPersistenceManager;
import com.cadence.player.storage.SampleAudioGenerator;

import javax.swing.SwingUtilities;
import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Central application controller coordinating the audio engine, library, playlists,
 * search filtering, shuffle/repeat queuing, recently played history, and persistence.
 */
public class MusicPlayerController {

    public enum ViewMode {
        ALL_TRACKS,
        RECENTLY_PLAYED,
        PLAYLIST
    }

    public interface ViewListener {
        void onLibraryUpdated();
        void onPlaybackStateChanged(PlaybackState state, Track currentTrack, byte[] albumArt);
        void onPlaybackProgress(double currentSeconds, double totalSeconds, float[] bands);
        void onModeChanged(boolean shuffleEnabled, RepeatMode repeatMode, int volumePercent, boolean muted);
        void onStatusMessage(String message, boolean isError);
    }

    private static final int MAX_RECENTLY_PLAYED = 30;

    private final AudioEngine audioEngine;
    private final LibraryPersistenceManager persistence;
    private final List<Track> libraryTracks = new ArrayList<>();
    private final List<Playlist> playlists = new ArrayList<>();
    private final LinkedList<Track> recentlyPlayed = new LinkedList<>();
    private final Deque<Track> playHistory = new ArrayDeque<>();
    private final List<Track> shuffleOrder = new ArrayList<>();
    private final Random random = new Random();

    private ViewMode viewMode = ViewMode.ALL_TRACKS;
    private Playlist activePlaylist;
    private String searchQuery = "";
    private boolean shuffleEnabled = false;
    private RepeatMode repeatMode = RepeatMode.OFF;
    private boolean darkTheme = true;

    private ViewListener viewListener;
    private Track activePlayingContextTrack;
    private List<Track> activePlayContextTracks = new ArrayList<>();

    public MusicPlayerController() {
        this(new AudioEngine(), new LibraryPersistenceManager());
    }

    public MusicPlayerController(AudioEngine audioEngine, LibraryPersistenceManager persistence) {
        this.audioEngine = Objects.requireNonNull(audioEngine);
        this.persistence = Objects.requireNonNull(persistence);
        wireAudioEngine();
    }

    private void wireAudioEngine() {
        audioEngine.setListener(new AudioEngine.Listener() {
            @Override
            public void onStateChanged(PlaybackState newState, Track track) {
                byte[] art = (track != null) ? AudioMetadataReader.readAlbumArt(track) : null;
                runOnEdt(() -> {
                    if (viewListener != null) {
                        viewListener.onPlaybackStateChanged(newState, track, art);
                    }
                });
            }

            @Override
            public void onProgress(double currentSeconds, double totalSeconds, float[] spectrumBands) {
                runOnEdt(() -> {
                    if (viewListener != null) {
                        viewListener.onPlaybackProgress(currentSeconds, totalSeconds, spectrumBands);
                    }
                });
            }

            @Override
            public void onTrackCompleted(Track track) {
                runOnEdt(() -> handleTrackCompleted(track));
            }

            @Override
            public void onError(String message, Throwable cause) {
                runOnEdt(() -> {
                    if (viewListener != null) {
                        viewListener.onStatusMessage(message, true);
                    }
                });
            }
        });
    }

    public void setViewListener(ViewListener viewListener) {
        this.viewListener = viewListener;
    }

    public void loadPersistedState() {
        try {
            LibrarySnapshot snapshot = persistence.loadSnapshot();
            libraryTracks.clear();
            for (Track t : snapshot.getLibraryTracks()) {
                if (t.exists() && !libraryTracks.contains(t)) {
                    libraryTracks.add(t);
                }
            }

            playlists.clear();
            for (Playlist p : snapshot.getPlaylists()) {
                Playlist cleaned = new Playlist(p.getName());
                for (Track t : p.getTracks()) {
                    if (t.exists()) {
                        cleaned.addTrack(resolveOrAddLibraryTrack(t));
                    }
                }
                playlists.add(cleaned);
            }

            recentlyPlayed.clear();
            for (Track t : snapshot.getRecentlyPlayed()) {
                if (t.exists() && !recentlyPlayed.contains(t)) {
                    recentlyPlayed.add(resolveOrAddLibraryTrack(t));
                }
            }

            audioEngine.setVolumePercent(snapshot.getVolumePercent());
            audioEngine.setMuted(snapshot.isMuted());
            this.shuffleEnabled = snapshot.isShuffleEnabled();
            this.repeatMode = snapshot.getRepeatMode();
            this.darkTheme = snapshot.isDarkTheme();
        } catch (PlaylistStorageException e) {
            emitStatus("Could not restore previous library: " + e.getMessage(), true);
        }

        if (playlists.isEmpty()) {
            playlists.add(new Playlist("Favorites"));
        }
        notifyLibraryAndMode();
    }

    public void savePersistedState() {
        LibrarySnapshot snapshot = new LibrarySnapshot();
        snapshot.setLibraryTracks(libraryTracks);
        snapshot.setPlaylists(playlists);
        snapshot.setRecentlyPlayed(recentlyPlayed);
        snapshot.setVolumePercent(audioEngine.getVolumePercent());
        snapshot.setMuted(audioEngine.isMuted());
        snapshot.setShuffleEnabled(shuffleEnabled);
        snapshot.setRepeatMode(repeatMode);
        snapshot.setDarkTheme(darkTheme);
        try {
            persistence.saveSnapshot(snapshot);
        } catch (PlaylistStorageException e) {
            emitStatus("Failed to save library: " + e.getMessage(), true);
        }
    }

    public LibraryPersistenceManager getPersistence() {
        return persistence;
    }

    public boolean isDarkTheme() {
        return darkTheme;
    }

    public void setDarkTheme(boolean darkTheme) {
        this.darkTheme = darkTheme;
        savePersistedState();
    }

    public ViewMode getViewMode() {
        return viewMode;
    }

    public Playlist getActivePlaylist() {
        return activePlaylist;
    }

    public void selectAllTracksView() {
        this.viewMode = ViewMode.ALL_TRACKS;
        this.activePlaylist = null;
        notifyLibraryUpdated();
    }

    public void selectRecentlyPlayedView() {
        this.viewMode = ViewMode.RECENTLY_PLAYED;
        this.activePlaylist = null;
        notifyLibraryUpdated();
    }

    public void selectPlaylist(Playlist playlist) {
        if (playlist == null) {
            selectAllTracksView();
            return;
        }
        this.viewMode = ViewMode.PLAYLIST;
        this.activePlaylist = playlist;
        notifyLibraryUpdated();
    }

    public List<Playlist> getPlaylists() {
        return Collections.unmodifiableList(playlists);
    }

    public List<Track> getLibraryTracks() {
        return Collections.unmodifiableList(libraryTracks);
    }

    public List<Track> getRecentlyPlayed() {
        return Collections.unmodifiableList(recentlyPlayed);
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public void setSearchQuery(String searchQuery) {
        this.searchQuery = searchQuery != null ? searchQuery : "";
        notifyLibraryUpdated();
    }

    /**
     * Returns the tracks visible in the current sidebar view, filtered by the search query.
     */
    public List<Track> getDisplayedTracks() {
        List<Track> source = switch (viewMode) {
            case ALL_TRACKS -> libraryTracks;
            case RECENTLY_PLAYED -> recentlyPlayed;
            case PLAYLIST -> activePlaylist != null ? activePlaylist.getTracks() : List.of();
        };

        if (searchQuery.isBlank()) {
            return new ArrayList<>(source);
        }
        List<Track> filtered = new ArrayList<>();
        for (Track track : source) {
            if (track.matchesQuery(searchQuery)) {
                filtered.add(track);
            }
        }
        return filtered;
    }

    public int getUnfilteredCountInCurrentView() {
        return switch (viewMode) {
            case ALL_TRACKS -> libraryTracks.size();
            case RECENTLY_PLAYED -> recentlyPlayed.size();
            case PLAYLIST -> activePlaylist != null ? activePlaylist.size() : 0;
        };
    }

    public String getCurrentViewTitle() {
        return switch (viewMode) {
            case ALL_TRACKS -> "All Music";
            case RECENTLY_PLAYED -> "Recently Played";
            case PLAYLIST -> activePlaylist != null ? activePlaylist.getName() : "Playlist";
        };
    }

    public ImportResult importFiles(List<File> files) {
        List<Track> loaded = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        for (File file : files) {
            collectAudioFiles(file, loaded, errors);
        }

        int addedToLibrary = 0;
        int addedToPlaylist = 0;
        for (Track track : loaded) {
            Track canonical = resolveOrAddLibraryTrack(track);
            if (canonical == track) {
                addedToLibrary++;
            }
            if (viewMode == ViewMode.PLAYLIST && activePlaylist != null) {
                if (activePlaylist.addTrack(canonical)) {
                    addedToPlaylist++;
                }
            }
        }

        if (!loaded.isEmpty()) {
            rebuildShuffleOrderIfNeeded();
            savePersistedState();
            notifyLibraryUpdated();
        }

        return new ImportResult(loaded.size(), addedToLibrary, addedToPlaylist, errors);
    }

    public ImportResult loadDemoTracks() throws IOException {
        List<File> demoFiles = SampleAudioGenerator.generateDemoPack(persistence.getDemoDirectory());
        return importFiles(demoFiles);
    }

    private void collectAudioFiles(File file, List<Track> out, List<String> errors) {
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    collectAudioFiles(child, out, errors);
                }
            }
            return;
        }
        if (!AudioMetadataReader.isSupportedFile(file)) {
            return;
        }
        try {
            out.add(AudioMetadataReader.readTrack(file));
        } catch (AudioPlaybackException e) {
            errors.add(file.getName() + ": " + e.getMessage());
        }
    }

    private Track resolveOrAddLibraryTrack(Track candidate) {
        int idx = libraryTracks.indexOf(candidate);
        if (idx >= 0) {
            return libraryTracks.get(idx);
        }
        libraryTracks.add(candidate);
        return candidate;
    }

    public Playlist createPlaylist(String name) throws PlaylistStorageException {
        if (name == null || name.isBlank()) {
            throw new PlaylistStorageException("Playlist name cannot be empty.");
        }
        String trimmed = name.trim();
        for (Playlist existing : playlists) {
            if (existing.getName().equalsIgnoreCase(trimmed)) {
                throw new PlaylistStorageException("A playlist named '" + trimmed + "' already exists.");
            }
        }
        Playlist playlist = new Playlist(trimmed);
        playlists.add(playlist);
        savePersistedState();
        notifyLibraryUpdated();
        return playlist;
    }

    public void renamePlaylist(Playlist playlist, String newName) throws PlaylistStorageException {
        if (playlist == null || newName == null || newName.isBlank()) {
            throw new PlaylistStorageException("Playlist name cannot be empty.");
        }
        String trimmed = newName.trim();
        for (Playlist existing : playlists) {
            if (existing != playlist && existing.getName().equalsIgnoreCase(trimmed)) {
                throw new PlaylistStorageException("Another playlist already uses the name '" + trimmed + "'.");
            }
        }
        playlist.setName(trimmed);
        savePersistedState();
        notifyLibraryUpdated();
    }

    public void deletePlaylist(Playlist playlist) {
        if (playlist == null) {
            return;
        }
        playlists.remove(playlist);
        if (activePlaylist == playlist) {
            selectAllTracksView();
        }
        savePersistedState();
        notifyLibraryUpdated();
    }

    public int addTracksToPlaylist(Playlist playlist, List<Track> tracks) {
        if (playlist == null || tracks == null || tracks.isEmpty()) {
            return 0;
        }
        int added = playlist.addTracks(tracks);
        if (added > 0) {
            savePersistedState();
            notifyLibraryUpdated();
        }
        return added;
    }

    public void removeTracksFromCurrentView(List<Track> selected) {
        if (selected == null || selected.isEmpty()) {
            return;
        }
        switch (viewMode) {
            case ALL_TRACKS -> {
                libraryTracks.removeAll(selected);
                recentlyPlayed.removeAll(selected);
                for (Playlist p : playlists) {
                    for (Track t : selected) {
                        p.removeTrack(t);
                    }
                }
            }
            case RECENTLY_PLAYED -> recentlyPlayed.removeAll(selected);
            case PLAYLIST -> {
                if (activePlaylist != null) {
                    for (Track t : selected) {
                        activePlaylist.removeTrack(t);
                    }
                }
            }
        }
        rebuildShuffleOrderIfNeeded();
        savePersistedState();
        notifyLibraryUpdated();
    }

    public void clearCurrentView() {
        switch (viewMode) {
            case ALL_TRACKS -> {
                libraryTracks.clear();
                recentlyPlayed.clear();
                for (Playlist p : playlists) {
                    p.clear();
                }
            }
            case RECENTLY_PLAYED -> recentlyPlayed.clear();
            case PLAYLIST -> {
                if (activePlaylist != null) {
                    activePlaylist.clear();
                }
            }
        }
        rebuildShuffleOrderIfNeeded();
        savePersistedState();
        notifyLibraryUpdated();
    }

    public boolean moveTrackInActivePlaylist(int fromIndex, int toIndex) {
        if (viewMode != ViewMode.PLAYLIST || activePlaylist == null || !searchQuery.isBlank()) {
            return false;
        }
        boolean moved = activePlaylist.moveTrack(fromIndex, toIndex);
        if (moved) {
            savePersistedState();
            notifyLibraryUpdated();
        }
        return moved;
    }

    public void exportActivePlaylistToM3U(File destination) throws PlaylistStorageException {
        Playlist toExport;
        if (viewMode == ViewMode.PLAYLIST && activePlaylist != null) {
            toExport = activePlaylist;
        } else {
            toExport = new Playlist(getCurrentViewTitle());
            toExport.addTracks(getDisplayedTracks());
        }
        persistence.exportM3U(toExport, destination);
    }

    public int importM3U(File source) throws PlaylistStorageException {
        List<Track> imported = persistence.importM3U(source);
        if (imported.isEmpty()) {
            return 0;
        }
        String baseName = source.getName().replaceFirst("\\.[^.]+$", "");
        Playlist target = new Playlist(uniquePlaylistName(baseName));
        for (Track t : imported) {
            Track canonical = resolveOrAddLibraryTrack(t);
            target.addTrack(canonical);
        }
        playlists.add(target);
        selectPlaylist(target);
        savePersistedState();
        notifyLibraryUpdated();
        return target.size();
    }

    private String uniquePlaylistName(String desired) {
        String candidate = desired.isBlank() ? "Imported Playlist" : desired;
        int suffix = 2;
        while (playlistExists(candidate)) {
            candidate = desired + " (" + suffix++ + ")";
        }
        return candidate;
    }

    private boolean playlistExists(String name) {
        for (Playlist p : playlists) {
            if (p.getName().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    public void playTrackFromDisplayedList(Track track) {
        if (track == null) {
            return;
        }
        List<Track> displayed = getDisplayedTracks();
        if (!displayed.isEmpty()) {
            activePlayContextTracks = new ArrayList<>(displayed);
        } else {
            activePlayContextTracks = new ArrayList<>(libraryTracks);
        }
        playTrackInternal(track, true);
    }

    private void playTrackInternal(Track track, boolean recordHistory) {
        if (track == null) {
            return;
        }
        if (!track.exists()) {
            emitStatus("File not found on disk: " + track.getFilePath(), true);
            return;
        }

        if (recordHistory && activePlayingContextTrack != null && !activePlayingContextTrack.equals(track)) {
            playHistory.push(activePlayingContextTrack);
        }

        try {
            activePlayingContextTrack = track;
            rebuildShuffleOrderIfNeeded();
            audioEngine.play(track);
            recordRecentlyPlayed(track);
            emitStatus("Playing: " + track.getTitle() + " — " + track.getArtist(), false);
        } catch (AudioPlaybackException e) {
            emitStatus(e.getMessage(), true);
        }
    }

    private void recordRecentlyPlayed(Track track) {
        track.markPlayed(System.currentTimeMillis());
        recentlyPlayed.remove(track);
        recentlyPlayed.addFirst(track);
        while (recentlyPlayed.size() > MAX_RECENTLY_PLAYED) {
            recentlyPlayed.removeLast();
        }
        savePersistedState();
        notifyLibraryUpdated();
    }

    public void togglePlayPause() {
        PlaybackState state = audioEngine.getState();
        if (state == PlaybackState.STOPPED && audioEngine.getCurrentTrack() == null) {
            List<Track> displayed = getDisplayedTracks();
            if (!displayed.isEmpty()) {
                playTrackFromDisplayedList(displayed.get(0));
            } else {
                emitStatus("Add music files or load the Demo Pack to begin listening.", false);
            }
            return;
        }
        try {
            audioEngine.togglePlayPause();
        } catch (AudioPlaybackException e) {
            emitStatus(e.getMessage(), true);
        }
    }

    public void stop() {
        audioEngine.stop();
        emitStatus("Playback stopped.", false);
    }

    public void playNext() {
        playNextInternal(true);
    }

    private void playNextInternal(boolean manualSkip) {
        List<Track> queue = getEffectiveQueue();
        if (queue.isEmpty()) {
            emitStatus("No tracks in the active queue.", false);
            return;
        }

        Track current = audioEngine.getCurrentTrack();
        if (!manualSkip && repeatMode == RepeatMode.REPEAT_ONE && current != null) {
            playTrackInternal(current, false);
            return;
        }

        if (current == null) {
            playTrackInternal(queue.get(0), false);
            return;
        }

        int idx = queue.indexOf(current);
        int nextIdx = idx + 1;
        if (nextIdx >= queue.size()) {
            if (repeatMode == RepeatMode.REPEAT_ALL || manualSkip && repeatMode != RepeatMode.OFF) {
                nextIdx = 0;
            } else if (manualSkip && !queue.isEmpty()) {
                nextIdx = 0;
            } else {
                emitStatus("Reached the end of the playlist.", false);
                return;
            }
        }
        playTrackInternal(queue.get(nextIdx), true);
    }

    public void playPrevious() {
        if (audioEngine.getCurrentTrack() != null && audioEngine.getCurrentPositionSeconds() > 3.0) {
            seekTo(0.0);
            return;
        }

        if (!playHistory.isEmpty()) {
            Track previous = playHistory.pop();
            if (previous.exists()) {
                playTrackInternal(previous, false);
                return;
            }
        }

        List<Track> queue = getEffectiveQueue();
        if (queue.isEmpty()) {
            return;
        }
        Track current = audioEngine.getCurrentTrack();
        int idx = current != null ? queue.indexOf(current) : 0;
        int prevIdx = (idx - 1 + queue.size()) % queue.size();
        playTrackInternal(queue.get(prevIdx), false);
    }

    public void seekTo(double seconds) {
        try {
            audioEngine.seekTo(seconds);
        } catch (AudioPlaybackException e) {
            emitStatus("Seek failed: " + e.getMessage(), true);
        }
    }

    public void toggleShuffle() {
        this.shuffleEnabled = !this.shuffleEnabled;
        rebuildShuffleOrderIfNeeded();
        savePersistedState();
        notifyModeChanged();
        emitStatus(shuffleEnabled ? "Shuffle enabled." : "Shuffle disabled.", false);
    }

    public void cycleRepeatMode() {
        this.repeatMode = this.repeatMode.next();
        savePersistedState();
        notifyModeChanged();
        emitStatus(repeatMode.getLabel(), false);
    }

    public void setVolumePercent(int percent) {
        audioEngine.setVolumePercent(percent);
        if (percent > 0 && audioEngine.isMuted()) {
            audioEngine.setMuted(false);
        }
        notifyModeChanged();
    }

    public void toggleMute() {
        audioEngine.setMuted(!audioEngine.isMuted());
        notifyModeChanged();
    }

    public PlaybackState getPlaybackState() {
        return audioEngine.getState();
    }

    public Track getCurrentTrack() {
        return audioEngine.getCurrentTrack();
    }

    public boolean isShuffleEnabled() {
        return shuffleEnabled;
    }

    public RepeatMode getRepeatMode() {
        return repeatMode;
    }

    public int getVolumePercent() {
        return audioEngine.getVolumePercent();
    }

    public boolean isMuted() {
        return audioEngine.isMuted();
    }

    private void handleTrackCompleted(Track completed) {
        if (repeatMode == RepeatMode.REPEAT_ONE && completed != null) {
            playTrackInternal(completed, false);
            return;
        }
        playNextInternal(false);
    }

    private List<Track> getEffectiveQueue() {
        if (activePlayContextTracks.isEmpty()) {
            activePlayContextTracks = getDisplayedTracks();
            if (activePlayContextTracks.isEmpty()) {
                activePlayContextTracks = new ArrayList<>(libraryTracks);
            }
        }
        if (!shuffleEnabled) {
            return activePlayContextTracks;
        }
        if (shuffleOrder.size() != activePlayContextTracks.size()) {
            rebuildShuffleOrderIfNeeded();
        }
        return shuffleOrder;
    }

    private void rebuildShuffleOrderIfNeeded() {
        shuffleOrder.clear();
        if (!shuffleEnabled || activePlayContextTracks.isEmpty()) {
            return;
        }
        List<Track> copy = new ArrayList<>(activePlayContextTracks);
        Track current = audioEngine.getCurrentTrack();
        if (current != null && copy.remove(current)) {
            Collections.shuffle(copy, random);
            shuffleOrder.add(current);
            shuffleOrder.addAll(copy);
        } else {
            Collections.shuffle(copy, random);
            shuffleOrder.addAll(copy);
        }
    }

    private void notifyLibraryAndMode() {
        notifyLibraryUpdated();
        notifyModeChanged();
    }

    private void notifyLibraryUpdated() {
        if (viewListener != null) {
            viewListener.onLibraryUpdated();
        }
    }

    private void notifyModeChanged() {
        if (viewListener != null) {
            viewListener.onModeChanged(shuffleEnabled, repeatMode, audioEngine.getVolumePercent(), audioEngine.isMuted());
        }
    }

    private void emitStatus(String message, boolean isError) {
        if (viewListener != null) {
            viewListener.onStatusMessage(message, isError);
        }
    }

    private static void runOnEdt(Runnable task) {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    public record ImportResult(int totalLoaded, int newInLibrary, int addedToPlaylist, List<String> errors) {
    }
}
