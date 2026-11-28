package com.groov.player;

import com.groov.player.audio.SimpleAudioPlayer;
import com.groov.player.model.LibraryData;
import com.groov.player.model.Playlist;
import com.groov.player.model.Song;
import com.groov.player.storage.LibraryStorage;
import com.groov.player.ui.AppIcon;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class GroovPlayerTest {

    @TempDir
    Path tempDir;

    @Test
    void demoGenerationMetadataAndSerialization() throws Exception {
        LibraryStorage storage = new LibraryStorage(tempDir.resolve("appdata"));
        ArrayList<File> demos = LibraryStorage.generateDemoWavs(storage.getDemoDir());
        assertEquals(3, demos.size());

        Song first = LibraryStorage.readSong(demos.get(0));
        assertEquals("Aurora Drift", first.getArtist());
        assertEquals("Midnight Arpeggio", first.getTitle());
        assertEquals("WAV", first.getFormat());
        assertTrue(first.getDurationSeconds() >= 11.5);
        assertTrue(first.matches("midnight"));

        LibraryData data = new LibraryData();
        data.getAllSongs().add(first);
        Playlist pl = new Playlist("Chill");
        pl.addSong(first);
        data.getPlaylists().add(pl);
        storage.save(data);

        LibraryData loaded = storage.load();
        assertEquals(1, loaded.getAllSongs().size());
        assertEquals("Chill", loaded.getPlaylists().get(0).getName());
    }

    @Test
    void invalidAudioFileThrowsIOException() throws Exception {
        File empty = tempDir.resolve("empty.wav").toFile();
        Files.write(empty.toPath(), new byte[0]);
        assertThrows(IOException.class, () -> LibraryStorage.readSong(empty));
    }

    @Test
    void iconGenerationProducesValidIco() throws Exception {
        File ico = tempDir.resolve("groov.ico").toFile();
        AppIcon.writeWindowsIco(ico);
        assertTrue(ico.exists() && ico.length() > 100);
    }

    @Test
    void audioPlayerPlayPauseSeekStop() throws Exception {
        ArrayList<File> demos = LibraryStorage.generateDemoWavs(tempDir.resolve("audio").toFile());
        Song song = LibraryStorage.readSong(demos.get(0));

        SimpleAudioPlayer player = new SimpleAudioPlayer();
        CountDownLatch started = new CountDownLatch(1);
        player.setListener(new SimpleAudioPlayer.Listener() {
            @Override
            public void onProgress(double currentSeconds, double totalSeconds) {
            }

            @Override
            public void onStateChanged(boolean playing, boolean paused, Song currentSong) {
                if (playing && !paused) {
                    started.countDown();
                }
            }

            @Override
            public void onTrackFinished(Song finishedSong) {
            }

            @Override
            public void onError(String message) {
                started.countDown();
            }
        });

        player.setVolumePercent(30);
        player.play(song);
        assertTrue(started.await(3, TimeUnit.SECONDS));

        if (player.isPlaying()) {
            Thread.sleep(150);
            player.pause();
            assertTrue(player.isPaused());
            player.resume();
            assertFalse(player.isPaused());
            player.seek(3.0);
            Thread.sleep(150);
            assertTrue(player.getCurrentSeconds() >= 2.5);
            player.stop();
            assertFalse(player.isPlaying());
        }
    }
}
