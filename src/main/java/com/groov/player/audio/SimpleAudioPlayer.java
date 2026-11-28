package com.groov.player.audio;

import com.groov.player.model.Song;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import java.io.File;
import java.io.IOException;

/**
 * Simple multithreaded audio player built with the Java Sound API (javax.sound.sampled).
 * Supports WAV, AIFF, AU, and MP3 (via MP3SPI).
 */
public class SimpleAudioPlayer {

    public interface Listener {
        void onProgress(double currentSeconds, double totalSeconds);
        void onStateChanged(boolean playing, boolean paused, Song currentSong);
        void onTrackFinished(Song finishedSong);
        void onError(String message);
    }

    private final Object pauseLock = new Object();
    private int playbackToken = 0;

    private volatile boolean playing = false;
    private volatile boolean paused = false;
    private volatile int volumePercent = 80;
    private volatile double currentSeconds = 0.0;

    private Song currentSong;
    private SourceDataLine activeLine;
    private Thread playbackThread;
    private Listener listener;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public boolean isPlaying() {
        return playing;
    }

    public boolean isPaused() {
        return paused;
    }

    public Song getCurrentSong() {
        return currentSong;
    }

    public int getVolumePercent() {
        return volumePercent;
    }

    public void setVolumePercent(int volumePercent) {
        this.volumePercent = Math.max(0, Math.min(100, volumePercent));
    }

    public double getCurrentSeconds() {
        return currentSeconds;
    }

    public synchronized void play(Song song) {
        playFrom(song, 0.0);
    }

    public synchronized void playFrom(Song song, double startSeconds) {
        if (song == null || !song.exists()) {
            notifyError("Audio file not found.");
            return;
        }

        stopInternal(false);

        final int token = ++playbackToken;
        this.currentSong = song;
        this.playing = true;
        this.paused = false;
        this.currentSeconds = Math.max(0.0, startSeconds);
        notifyState();

        playbackThread = new Thread(() -> runPlayback(song, this.currentSeconds, token), "GROOV-Audio");
        playbackThread.setDaemon(true);
        playbackThread.start();
    }

    public synchronized void pause() {
        if (playing && !paused) {
            paused = true;
            if (activeLine != null) {
                activeLine.flush();
            }
            notifyState();
        }
    }

    public synchronized void resume() {
        if (playing && paused) {
            synchronized (pauseLock) {
                paused = false;
                pauseLock.notifyAll();
            }
            notifyState();
        }
    }

    public synchronized void seek(double targetSeconds) {
        if (currentSong == null) {
            return;
        }
        boolean wasPaused = paused;
        playFrom(currentSong, targetSeconds);
        if (wasPaused) {
            pause();
        }
    }

    public synchronized void stop() {
        stopInternal(true);
    }

    private void stopInternal(boolean resetPosition) {
        playbackToken++;
        playing = false;
        paused = false;

        synchronized (pauseLock) {
            pauseLock.notifyAll();
        }

        if (activeLine != null) {
            try {
                activeLine.stop();
                activeLine.flush();
                activeLine.close();
            } catch (Exception ignored) {
            }
            activeLine = null;
        }

        if (playbackThread != null && playbackThread != Thread.currentThread()) {
            playbackThread.interrupt();
            try {
                playbackThread.join(200);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            playbackThread = null;
        }

        if (resetPosition) {
            currentSeconds = 0.0;
            notifyProgress(0.0, currentSong != null ? currentSong.getDurationSeconds() : 0.0);
            notifyState();
        }
    }

    private void runPlayback(Song song, double startSeconds, int myToken) {
        File file = song.toFile();
        try (AudioInputStream rawStream = AudioSystem.getAudioInputStream(file)) {
            AudioFormat base = rawStream.getFormat();
            float sampleRate = base.getSampleRate() > 0 ? base.getSampleRate() : 44100.0f;
            int channels = base.getChannels() > 0 ? base.getChannels() : 2;

            AudioFormat pcmFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    sampleRate,
                    16,
                    channels,
                    channels * 2,
                    sampleRate,
                    false
            );

            try (AudioInputStream decodedStream = AudioSystem.getAudioInputStream(pcmFormat, rawStream)) {
                long bytesPerSecond = Math.max(1L, Math.round(pcmFormat.getSampleRate() * pcmFormat.getFrameSize()));
                long skipBytes = Math.round(startSeconds * bytesPerSecond);
                skipBytes -= (skipBytes % Math.max(1, pcmFormat.getFrameSize()));
                if (skipBytes > 0) {
                    skipFully(decodedStream, skipBytes, myToken);
                }

                if (!isCurrentSession(myToken)) {
                    return;
                }

                DataLine.Info info = new DataLine.Info(SourceDataLine.class, pcmFormat);
                SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info);
                line.open(pcmFormat, 16384);
                activeLine = line;
                line.start();

                byte[] buffer = new byte[4096];
                long bytesPlayed = skipBytes;
                long lastUiTime = 0L;

                while (isCurrentSession(myToken)) {
                    if (paused) {
                        synchronized (pauseLock) {
                            while (paused && isCurrentSession(myToken)) {
                                pauseLock.wait(100);
                            }
                        }
                        continue;
                    }

                    int read = decodedStream.read(buffer, 0, buffer.length);
                    if (read == -1) {
                        break;
                    }
                    if (read > 0) {
                        applyVolume(buffer, read, volumePercent);
                        line.write(buffer, 0, read);
                        bytesPlayed += read;
                        currentSeconds = bytesPlayed / (double) bytesPerSecond;

                        long now = System.currentTimeMillis();
                        if (now - lastUiTime >= 100) {
                            lastUiTime = now;
                            notifyProgress(currentSeconds, song.getDurationSeconds());
                        }
                    }
                }

                if (isCurrentSession(myToken)) {
                    line.drain();
                    line.stop();
                    line.close();
                    activeLine = null;
                    playing = false;
                    paused = false;
                    currentSeconds = song.getDurationSeconds();
                    notifyProgress(currentSeconds, song.getDurationSeconds());
                    notifyState();
                    if (listener != null) {
                        listener.onTrackFinished(song);
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            if (isCurrentSession(myToken)) {
                playing = false;
                paused = false;
                notifyState();
                notifyError("Unable to play '" + song.getTitle() + "': " + e.getMessage());
            }
        }
    }

    private synchronized boolean isCurrentSession(int token) {
        return token == playbackToken && playing;
    }

    private void skipFully(AudioInputStream stream, long bytesToSkip, int myToken) throws IOException {
        long remaining = bytesToSkip;
        byte[] discard = new byte[8192];
        while (remaining > 0 && isCurrentSession(myToken)) {
            long skipped = stream.skip(remaining);
            if (skipped > 0) {
                remaining -= skipped;
            } else {
                int read = stream.read(discard, 0, (int) Math.min(discard.length, remaining));
                if (read <= 0) break;
                remaining -= read;
            }
        }
    }

    private static void applyVolume(byte[] buffer, int length, int volumePercent) {
        if (volumePercent >= 99) {
            return;
        }
        double norm = volumePercent / 100.0;
        float gain = (float) (norm * norm);
        for (int i = 0; i + 1 < length; i += 2) {
            short sample = (short) ((buffer[i] & 0xFF) | (buffer[i + 1] << 8));
            int scaled = Math.round(sample * gain);
            buffer[i] = (byte) (scaled & 0xFF);
            buffer[i + 1] = (byte) ((scaled >> 8) & 0xFF);
        }
    }

    private void notifyState() {
        if (listener != null) {
            listener.onStateChanged(playing, paused, currentSong);
        }
    }

    private void notifyProgress(double current, double total) {
        if (listener != null) {
            listener.onProgress(current, total);
        }
    }

    private void notifyError(String message) {
        if (listener != null) {
            listener.onError(message);
        }
    }
}
