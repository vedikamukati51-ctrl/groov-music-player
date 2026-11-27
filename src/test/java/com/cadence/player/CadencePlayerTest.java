package com.cadence.player;

import com.cadence.player.audio.AudioEngine;
import com.cadence.player.audio.AudioMetadataReader;
import com.cadence.player.controller.MusicPlayerController;
import com.cadence.player.controller.MusicPlayerController.ImportResult;
import com.cadence.player.model.AudioPlaybackException;
import com.cadence.player.model.PlaybackState;
import com.cadence.player.model.Playlist;
import com.cadence.player.model.PlaylistStorageException;
import com.cadence.player.model.RepeatMode;
import com.cadence.player.model.Track;
import com.cadence.player.storage.LibraryPersistenceManager;
import com.cadence.player.storage.SampleAudioGenerator;
import com.cadence.player.ui.BrandAssets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class CadencePlayerTest {

    @TempDir
    Path tempDir;

    @Test
    void demoGenerationAndMetadataParsing() throws Exception {
        List<File> demos = SampleAudioGenerator.generateDemoPack(tempDir.resolve("demos"));
        assertEquals(3, demos.size());

        Track first = AudioMetadataReader.readTrack(demos.get(0));
        assertEquals("Aurora Drift", first.getArtist());
        assertEquals("Midnight Arpeggio", first.getTitle());
        assertEquals("WAV", first.getFormat());
        assertTrue(first.getDurationSeconds() >= 13.5 && first.getDurationSeconds() <= 14.5);
    }

    @Test
    void invalidAudioFilesThrowDescriptiveErrors() throws Exception {
        File missing = tempDir.resolve("missing.mp3").toFile();
        assertThrows(AudioPlaybackException.class, () -> AudioMetadataReader.readTrack(missing));

        File empty = tempDir.resolve("empty.wav").toFile();
        Files.write(empty.toPath(), new byte[0]);
        assertThrows(AudioPlaybackException.class, () -> AudioMetadataReader.readTrack(empty));

        File unsupported = tempDir.resolve("notes.txt").toFile();
        Files.writeString(unsupported.toPath(), "hello");
        assertThrows(AudioPlaybackException.class, () -> AudioMetadataReader.readTrack(unsupported));
    }

    @Test
    void playlistSearchPersistenceAndM3URoundTrip() throws Exception {
        Path appData = tempDir.resolve("appdata");
        LibraryPersistenceManager persistence = new LibraryPersistenceManager(appData);
        MusicPlayerController controller = new MusicPlayerController(new AudioEngine(), persistence);

        ImportResult imported = controller.loadDemoTracks();
        assertEquals(3, imported.totalLoaded());
        assertEquals(3, controller.getLibraryTracks().size());

        // Search filtering
        controller.setSearchQuery("velvet");
        List<Track> searchMatches = controller.getDisplayedTracks();
        assertEquals(1, searchMatches.size());
        assertEquals("Velvet Horizon", searchMatches.get(0).getTitle());
        controller.setSearchQuery("");

        // Playlist CRUD
        Playlist chill = controller.createPlaylist("Chill Vibes");
        assertThrows(PlaylistStorageException.class, () -> controller.createPlaylist("chill vibes"));
        int added = controller.addTracksToPlaylist(chill, controller.getLibraryTracks());
        assertEquals(3, added);

        controller.selectPlaylist(chill);
        assertTrue(controller.moveTrackInActivePlaylist(0, 2));
        assertEquals("Midnight Arpeggio", chill.getTracks().get(2).getTitle());

        // Export & re-import M3U
        File m3u = tempDir.resolve("chill.m3u").toFile();
        controller.exportActivePlaylistToM3U(m3u);
        assertTrue(m3u.exists() && m3u.length() > 0);

        int reimportedCount = controller.importM3U(m3u);
        assertEquals(3, reimportedCount);

        // Serialization reload
        controller.savePersistedState();
        MusicPlayerController reloaded = new MusicPlayerController(new AudioEngine(), persistence);
        reloaded.loadPersistedState();
        assertEquals(3, reloaded.getLibraryTracks().size());
        assertTrue(reloaded.getPlaylists().stream().anyMatch(p -> p.getName().equals("Chill Vibes")));
    }

    @Test
    void repeatAndShuffleToggleState() {
        LibraryPersistenceManager persistence = new LibraryPersistenceManager(tempDir.resolve("state"));
        MusicPlayerController controller = new MusicPlayerController(new AudioEngine(), persistence);

        assertFalse(controller.isShuffleEnabled());
        controller.toggleShuffle();
        assertTrue(controller.isShuffleEnabled());

        assertEquals(RepeatMode.OFF, controller.getRepeatMode());
        controller.cycleRepeatMode();
        assertEquals(RepeatMode.REPEAT_ALL, controller.getRepeatMode());
        controller.cycleRepeatMode();
        assertEquals(RepeatMode.REPEAT_ONE, controller.getRepeatMode());
        controller.cycleRepeatMode();
        assertEquals(RepeatMode.OFF, controller.getRepeatMode());
    }

    @Test
    void brandAssetsGenerateValidIcoFile() throws Exception {
        File ico = tempDir.resolve("cadence.ico").toFile();
        BrandAssets.writeWindowsIco(ico);
        assertTrue(ico.exists());
        byte[] bytes = Files.readAllBytes(ico.toPath());
        assertTrue(bytes.length > 100);
        // ICO header: 00 00 01 00 04 00 (4 images)
        assertEquals(0, bytes[0]);
        assertEquals(0, bytes[1]);
        assertEquals(1, bytes[2]);
        assertEquals(0, bytes[3]);
        assertEquals(4, bytes[4]);
    }

    @Test
    void audioEnginePlayPauseSeekVolumeAndStop() throws Exception {
        List<File> demos = SampleAudioGenerator.generateDemoPack(tempDir.resolve("audio"));
        Track track = AudioMetadataReader.readTrack(demos.get(0));

        AudioEngine engine = new AudioEngine();
        AtomicReference<Throwable> audioError = new AtomicReference<>();
        CountDownLatch startedPlaying = new CountDownLatch(1);
        engine.setListener(new AudioEngine.Listener() {
            @Override
            public void onStateChanged(PlaybackState newState, Track t) {
                if (newState == PlaybackState.PLAYING) {
                    startedPlaying.countDown();
                }
            }

            @Override
            public void onProgress(double currentSeconds, double totalSeconds, float[] spectrumBands) {
            }

            @Override
            public void onTrackCompleted(Track t) {
            }

            @Override
            public void onError(String message, Throwable cause) {
                audioError.set(cause);
                startedPlaying.countDown();
            }
        });

        engine.setVolumePercent(25);
        engine.setMuted(true);
        engine.play(track);
        assertTrue(startedPlaying.await(3, TimeUnit.SECONDS));

        // Skip hardware-line assertion only if machine has no audio mixer at all
        if (audioError.get() instanceof LineUnavailableException) {
            engine.stop();
            return;
        }
        assertNull(audioError.get(), "Unexpected audio playback error");

        Thread.sleep(150);
        engine.pause();
        assertEquals(PlaybackState.PAUSED, engine.getState());

        engine.setMuted(false);
        engine.resume();
        assertEquals(PlaybackState.PLAYING, engine.getState());

        engine.seekTo(4.0);
        Thread.sleep(150);
        assertTrue(engine.getCurrentPositionSeconds() >= 3.5);

        engine.stop();
        assertEquals(PlaybackState.STOPPED, engine.getState());
    }
}
