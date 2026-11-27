package com.cadence.player.audio;

import com.cadence.player.model.AudioPlaybackException;
import com.cadence.player.model.PlaybackState;
import com.cadence.player.model.Track;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Multithreaded audio playback engine built on {@code javax.sound.sampled} with MP3 SPI support.
 * Handles play, pause/resume, stop, seeking, real-time PCM volume scaling, and visualizer level metering.
 */
public class AudioEngine {

    public interface Listener {
        void onStateChanged(PlaybackState newState, Track track);
        void onProgress(double currentSeconds, double totalSeconds, float[] spectrumBands);
        void onTrackCompleted(Track track);
        void onError(String message, Throwable cause);
    }

    private static final int BUFFER_SIZE = 4096;
    private static final int BAND_COUNT = 16;

    private final Object pauseLock = new Object();
    private final AtomicLong sessionCounter = new AtomicLong(0);

    private volatile PlaybackState state = PlaybackState.STOPPED;
    private volatile Track currentTrack;
    private volatile int volumePercent = 80;
    private volatile boolean muted = false;
    private volatile double currentPositionSeconds = 0.0;
    private volatile double totalDurationSeconds = 0.0;

    private volatile SourceDataLine activeLine;
    private Thread playbackThread;
    private Listener listener;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public PlaybackState getState() {
        return state;
    }

    public Track getCurrentTrack() {
        return currentTrack;
    }

    public double getCurrentPositionSeconds() {
        return currentPositionSeconds;
    }

    public double getTotalDurationSeconds() {
        return totalDurationSeconds;
    }

    public int getVolumePercent() {
        return volumePercent;
    }

    public boolean isMuted() {
        return muted;
    }

    public void setVolumePercent(int volumePercent) {
        this.volumePercent = Math.max(0, Math.min(100, volumePercent));
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    /**
     * Starts playing the specified track from the beginning.
     */
    public synchronized void play(Track track) throws AudioPlaybackException {
        playFrom(track, 0.0);
    }

    /**
     * Starts playing the specified track from the given offset in seconds.
     */
    public synchronized void playFrom(Track track, double startSeconds) throws AudioPlaybackException {
        if (track == null) {
            throw new AudioPlaybackException("No track selected to play.");
        }
        File file = track.toFile();
        if (!file.exists() || !file.isFile()) {
            throw new AudioPlaybackException("Track file is missing: " + file.getAbsolutePath());
        }

        stopInternal(false);

        long sessionId = sessionCounter.incrementAndGet();
        this.currentTrack = track;
        this.totalDurationSeconds = track.getDurationSeconds();
        double clampedStart = Math.max(0.0, Math.min(startSeconds, Math.max(0.0, totalDurationSeconds)));
        this.currentPositionSeconds = clampedStart;
        this.state = PlaybackState.PLAYING;

        notifyStateChanged();

        playbackThread = new Thread(
                () -> streamAudio(track, clampedStart, sessionId),
                "GROOV-Audio-" + sessionId
        );
        playbackThread.setDaemon(true);
        playbackThread.start();
    }

    public synchronized void pause() {
        if (state == PlaybackState.PLAYING) {
            state = PlaybackState.PAUSED;
            if (activeLine != null) {
                activeLine.flush();
            }
            notifyStateChanged();
        }
    }

    public synchronized void resume() {
        if (state == PlaybackState.PAUSED) {
            synchronized (pauseLock) {
                state = PlaybackState.PLAYING;
                pauseLock.notifyAll();
            }
            notifyStateChanged();
        }
    }

    public synchronized void togglePlayPause() throws AudioPlaybackException {
        if (state == PlaybackState.PLAYING) {
            pause();
        } else if (state == PlaybackState.PAUSED) {
            resume();
        } else if (currentTrack != null) {
            play(currentTrack);
        }
    }

    public synchronized void seekTo(double targetSeconds) throws AudioPlaybackException {
        if (currentTrack == null) {
            return;
        }
        boolean wasPaused = (state == PlaybackState.PAUSED);
        playFrom(currentTrack, targetSeconds);
        if (wasPaused) {
            pause();
        }
    }

    public synchronized void stop() {
        stopInternal(true);
    }

    private void stopInternal(boolean resetTrackPosition) {
        sessionCounter.incrementAndGet();
        state = PlaybackState.STOPPED;

        synchronized (pauseLock) {
            pauseLock.notifyAll();
        }

        SourceDataLine line = activeLine;
        activeLine = null;
        if (line != null) {
            try {
                line.stop();
                line.flush();
                line.close();
            } catch (Exception ignored) {
            }
        }

        if (playbackThread != null && playbackThread != Thread.currentThread()) {
            playbackThread.interrupt();
            try {
                playbackThread.join(250);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            playbackThread = null;
        }

        if (resetTrackPosition) {
            currentPositionSeconds = 0.0;
            notifyProgress(0.0, totalDurationSeconds, new float[BAND_COUNT]);
            notifyStateChanged();
        }
    }

    private void streamAudio(Track track, double startSeconds, long sessionId) {
        try (AudioInputStream rawStream = AudioSystem.getAudioInputStream(track.toFile())) {
            AudioFormat baseFormat = rawStream.getFormat();
            float sampleRate = baseFormat.getSampleRate() > 0 ? baseFormat.getSampleRate() : 44100.0f;
            int channels = baseFormat.getChannels() > 0 ? baseFormat.getChannels() : 2;

            AudioFormat decodedFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    sampleRate,
                    16,
                    channels,
                    channels * 2,
                    sampleRate,
                    false
            );

            try (AudioInputStream decodedStream = isAlreadyTargetPcm(baseFormat, decodedFormat)
                    ? rawStream
                    : AudioSystem.getAudioInputStream(decodedFormat, rawStream)) {

                long bytesPerSecond = Math.max(1L, Math.round(decodedFormat.getSampleRate() * decodedFormat.getFrameSize()));
                long targetSkipBytes = Math.round(startSeconds * bytesPerSecond);
                int frameSize = Math.max(1, decodedFormat.getFrameSize());
                targetSkipBytes -= (targetSkipBytes % frameSize);

                if (targetSkipBytes > 0) {
                    skipFully(decodedStream, targetSkipBytes, sessionId);
                }

                if (sessionCounter.get() != sessionId) {
                    return;
                }

                DataLine.Info info = new DataLine.Info(SourceDataLine.class, decodedFormat);
                SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info);
                line.open(decodedFormat, BUFFER_SIZE * 4);
                activeLine = line;
                line.start();

                if (totalDurationSeconds <= 0 && rawStream.getFrameLength() > 0 && baseFormat.getFrameRate() > 0) {
                    totalDurationSeconds = rawStream.getFrameLength() / (double) baseFormat.getFrameRate();
                    track.setDurationSeconds(totalDurationSeconds);
                }

                byte[] buffer = new byte[BUFFER_SIZE];
                long bytesPlayed = targetSkipBytes;
                long lastUiUpdateNs = 0L;
                float[] smoothedBands = new float[BAND_COUNT];

                while (sessionCounter.get() == sessionId) {
                    if (state == PlaybackState.PAUSED) {
                        synchronized (pauseLock) {
                            while (state == PlaybackState.PAUSED && sessionCounter.get() == sessionId) {
                                pauseLock.wait(100);
                            }
                        }
                        continue;
                    }

                    int read = decodedStream.read(buffer, 0, buffer.length);
                    if (read == -1) {
                        break;
                    }
                    if (read == 0) {
                        continue;
                    }

                    float gain = computeLinearGain();
                    computeSpectrumBands(buffer, read, smoothedBands, gain);
                    applyPcmVolume(buffer, read, gain);

                    line.write(buffer, 0, read);
                    bytesPlayed += read;
                    currentPositionSeconds = bytesPlayed / (double) bytesPerSecond;

                    long nowNs = System.nanoTime();
                    if (nowNs - lastUiUpdateNs >= 50_000_000L) {
                        lastUiUpdateNs = nowNs;
                        notifyProgress(currentPositionSeconds, totalDurationSeconds, smoothedBands.clone());
                    }
                }

                if (sessionCounter.get() == sessionId) {
                    line.drain();
                    line.stop();
                    line.close();
                    activeLine = null;
                    state = PlaybackState.STOPPED;
                    currentPositionSeconds = totalDurationSeconds;
                    notifyProgress(totalDurationSeconds, totalDurationSeconds, new float[BAND_COUNT]);
                    notifyStateChanged();
                    notifyCompleted(track);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (LineUnavailableException e) {
            handleStreamFailure(sessionId, "Audio output device is unavailable: " + e.getMessage(), e);
        } catch (Exception e) {
            handleStreamFailure(sessionId, "Could not play '" + track.getTitle() + "': " + e.getMessage(), e);
        } finally {
            if (sessionCounter.get() == sessionId && activeLine != null) {
                try {
                    activeLine.close();
                } catch (Exception ignored) {
                }
                activeLine = null;
            }
        }
    }

    private void handleStreamFailure(long sessionId, String message, Throwable cause) {
        if (sessionCounter.get() == sessionId) {
            state = PlaybackState.STOPPED;
            notifyStateChanged();
            if (listener != null) {
                listener.onError(message, cause);
            }
        }
    }

    private static boolean isAlreadyTargetPcm(AudioFormat source, AudioFormat target) {
        return source.getEncoding().equals(target.getEncoding())
                && source.getSampleSizeInBits() == target.getSampleSizeInBits()
                && source.getChannels() == target.getChannels()
                && !source.isBigEndian()
                && Math.abs(source.getSampleRate() - target.getSampleRate()) < 1.0f;
    }

    private void skipFully(AudioInputStream stream, long bytesToSkip, long sessionId) throws IOException {
        long remaining = bytesToSkip;
        byte[] discard = new byte[16384];
        while (remaining > 0 && sessionCounter.get() == sessionId) {
            long skipped = stream.skip(remaining);
            if (skipped > 0) {
                remaining -= skipped;
            } else {
                int toRead = (int) Math.min(discard.length, remaining);
                int read = stream.read(discard, 0, toRead);
                if (read <= 0) {
                    break;
                }
                remaining -= read;
            }
        }
    }

    private float computeLinearGain() {
        if (muted || volumePercent <= 0) {
            return 0.0f;
        }
        double norm = volumePercent / 100.0;
        return (float) (norm * norm);
    }

    /**
     * Scales 16-bit signed little-endian PCM samples in-place for instantaneous cross-driver volume control.
     */
    private static void applyPcmVolume(byte[] buffer, int length, float gain) {
        if (Math.abs(gain - 1.0f) < 0.001f) {
            return;
        }
        for (int i = 0; i + 1 < length; i += 2) {
            short sample = (short) ((buffer[i] & 0xFF) | (buffer[i + 1] << 8));
            int scaled = Math.round(sample * gain);
            if (scaled > Short.MAX_VALUE) scaled = Short.MAX_VALUE;
            else if (scaled < Short.MIN_VALUE) scaled = Short.MIN_VALUE;
            buffer[i] = (byte) (scaled & 0xFF);
            buffer[i + 1] = (byte) ((scaled >> 8) & 0xFF);
        }
    }

    /**
     * Computes 16 smoothed energy bands from the PCM chunk for the live equalizer visualizer.
     */
    private static void computeSpectrumBands(byte[] buffer, int length, float[] bands, float gain) {
        int totalSamples = length / 2;
        if (totalSamples < BAND_COUNT) {
            return;
        }
        int samplesPerBand = totalSamples / BAND_COUNT;
        float visualScale = gain <= 0.001f ? 0.08f : Math.max(0.35f, Math.min(1.0f, (float) Math.sqrt(gain)));

        for (int b = 0; b < BAND_COUNT; b++) {
            double sumSq = 0.0;
            int startSample = b * samplesPerBand;
            for (int s = 0; s < samplesPerBand; s++) {
                int byteIdx = (startSample + s) * 2;
                if (byteIdx + 1 >= length) break;
                short sample = (short) ((buffer[byteIdx] & 0xFF) | (buffer[byteIdx + 1] << 8));
                double norm = sample / 32768.0;
                sumSq += norm * norm;
            }
            double rms = Math.sqrt(sumSq / Math.max(1, samplesPerBand));
            float target = (float) Math.min(1.0, rms * 3.1 * visualScale);
            bands[b] = bands[b] * 0.55f + target * 0.45f;
        }
    }

    private void notifyStateChanged() {
        if (listener != null) {
            listener.onStateChanged(state, currentTrack);
        }
    }

    private void notifyProgress(double currentSec, double totalSec, float[] bands) {
        if (listener != null) {
            listener.onProgress(currentSec, totalSec, bands);
        }
    }

    private void notifyCompleted(Track track) {
        if (listener != null) {
            listener.onTrackCompleted(track);
        }
    }
}
