package com.zerox.client.audio;

import com.zerox.client.ZeroXClient;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.UnsupportedAudioFileException;

public class MusicPlayerManager {
    private static final List<String> SUPPORTED_EXTENSIONS = List.of(".wav", ".aiff", ".aif", ".au");

    private final Path musicDir;
    private final ExecutorService loaderExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ZeroX-Music-Loader");
        t.setDaemon(true);
        return t;
    });

    private List<Path> tracks = new ArrayList<>();
    private int currentTrackIndex = 0;
    private Clip activeClip;
    private float volume = 0.50f;
    private boolean loopEnabled = true;
    private boolean playing = false;
    private String lastStatus = "Music ready";

    public MusicPlayerManager(Path gameDir) {
        Path base = gameDir != null ? gameDir : Path.of(".");
        this.musicDir = base.resolve("config").resolve(ZeroXClient.MOD_ID).resolve("music");
        ensureDirectory();
        refreshTracks();
    }

    public void ensureDirectory() {
        try {
            Files.createDirectories(musicDir);
        } catch (IOException e) {
            ZeroXClient.LOGGER.error("Failed to create music directory {}", musicDir, e);
            lastStatus = "Music dir error";
        }
    }

    public Path getMusicDir() {
        return musicDir;
    }

    public synchronized List<Path> refreshTracks() {
        ensureDirectory();
        List<Path> found = new ArrayList<>();
        if (!Files.isDirectory(musicDir)) {
            this.tracks = found;
            return Collections.unmodifiableList(this.tracks);
        }
        try (var stream = Files.list(musicDir)) {
            stream.filter(Files::isRegularFile)
                    .filter(this::isSupportedAudioFile)
                    .sorted((a, b) -> a.getFileName().toString().compareToIgnoreCase(b.getFileName().toString()))
                    .forEach(found::add);
        } catch (IOException e) {
            ZeroXClient.LOGGER.error("Failed to scan music directory {}", musicDir, e);
            lastStatus = "Scan error";
        }
        this.tracks = found;
        if (this.tracks.isEmpty()) {
            this.currentTrackIndex = 0;
            lastStatus = "Drop .wav/.aiff in music/";
        } else {
            if (this.currentTrackIndex < 0 || this.currentTrackIndex >= this.tracks.size()) {
                this.currentTrackIndex = 0;
            }
            if (!playing) {
                lastStatus = "Tracks: " + this.tracks.size();
            }
        }
        return Collections.unmodifiableList(this.tracks);
    }

    private boolean isSupportedAudioFile(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        for (String ext : SUPPORTED_EXTENSIONS) {
            if (name.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }

    public synchronized boolean isPlaying() {
        return playing && activeClip != null && activeClip.isOpen();
    }

    public synchronized float getVolume() {
        return volume;
    }

    public synchronized void setVolume(float vol) {
        this.volume = Math.max(0.0f, Math.min(1.0f, vol));
        applyGainToClip(activeClip, this.volume);
    }

    public synchronized void stepVolume(float delta) {
        setVolume(this.volume + delta);
    }

    public synchronized boolean isLoopEnabled() {
        return loopEnabled;
    }

    public synchronized void toggleLoop() {
        this.loopEnabled = !this.loopEnabled;
        if (activeClip != null && activeClip.isOpen()) {
            activeClip.loop(loopEnabled ? Clip.LOOP_CONTINUOUSLY : 0);
        }
        lastStatus = "Loop: " + (loopEnabled ? "ON" : "OFF");
    }

    public synchronized String getCurrentTrackName() {
        if (tracks.isEmpty() || currentTrackIndex < 0 || currentTrackIndex >= tracks.size()) {
            return "No Track";
        }
        return tracks.get(currentTrackIndex).getFileName().toString();
    }

    public synchronized String getStatusText() {
        return lastStatus;
    }

    public synchronized void togglePlayPause() {
        if (isPlaying()) {
            pause();
        } else {
            playCurrentOrFirst();
        }
    }

    public synchronized void playCurrentOrFirst() {
        refreshTracks();
        if (tracks.isEmpty()) {
            playing = false;
            lastStatus = "No .wav/.aiff tracks";
            return;
        }
        if (activeClip != null && activeClip.isOpen() && !playing) {
            applyGainToClip(activeClip, volume);
            activeClip.loop(loopEnabled ? Clip.LOOP_CONTINUOUSLY : 0);
            activeClip.start();
            playing = true;
            lastStatus = "Playing: " + getCurrentTrackName();
            return;
        }
        startTrackAtIndex(currentTrackIndex);
    }

    public synchronized void pause() {
        if (activeClip != null && activeClip.isOpen()) {
            activeClip.stop();
        }
        playing = false;
        lastStatus = "Paused: " + getCurrentTrackName();
    }

    public synchronized void stop() {
        playing = false;
        if (activeClip != null) {
            try {
                activeClip.stop();
                activeClip.close();
            } catch (Exception ignored) {
            }
            activeClip = null;
        }
        lastStatus = "Stopped";
    }

    public synchronized void nextTrack() {
        refreshTracks();
        if (tracks.isEmpty()) {
            lastStatus = "No tracks";
            return;
        }
        currentTrackIndex = (currentTrackIndex + 1) % tracks.size();
        startTrackAtIndex(currentTrackIndex);
    }

    public synchronized void previousTrack() {
        refreshTracks();
        if (tracks.isEmpty()) {
            lastStatus = "No tracks";
            return;
        }
        currentTrackIndex = (currentTrackIndex - 1 + tracks.size()) % tracks.size();
        startTrackAtIndex(currentTrackIndex);
    }

    private synchronized void startTrackAtIndex(int index) {
        if (index < 0 || index >= tracks.size()) {
            return;
        }
        Path track = tracks.get(index);
        stop();
        playing = true;
        lastStatus = "Loading: " + track.getFileName().toString();

        loaderExecutor.submit(() -> {
            try (AudioInputStream rawStream = AudioSystem.getAudioInputStream(track.toFile())) {
                AudioFormat baseFormat = rawStream.getFormat();
                AudioFormat pcmFormat = new AudioFormat(
                        AudioFormat.Encoding.PCM_SIGNED,
                        baseFormat.getSampleRate(),
                        16,
                        baseFormat.getChannels(),
                        baseFormat.getChannels() * 2,
                        baseFormat.getSampleRate(),
                        false
                );
                AudioInputStream pcmStream = AudioSystem.isConversionSupported(pcmFormat, baseFormat)
                        ? AudioSystem.getAudioInputStream(pcmFormat, rawStream)
                        : rawStream;

                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buffer = new byte[16384];
                int read;
                while ((read = pcmStream.read(buffer)) != -1) {
                    baos.write(buffer, 0, read);
                }
                byte[] audioBytes = baos.toByteArray();

                Clip clip = AudioSystem.getClip();
                clip.open(pcmStream.getFormat(), audioBytes, 0, audioBytes.length);

                synchronized (MusicPlayerManager.this) {
                    if (!playing) {
                        clip.close();
                        return;
                    }
                    activeClip = clip;
                    applyGainToClip(clip, volume);
                    clip.addLineListener(event -> {
                        if (event.getType() == LineEvent.Type.STOP) {
                            synchronized (MusicPlayerManager.this) {
                                if (playing && !loopEnabled && activeClip == clip) {
                                    nextTrack();
                                }
                            }
                        }
                    });
                    clip.loop(loopEnabled ? Clip.LOOP_CONTINUOUSLY : 0);
                    clip.start();
                    lastStatus = "Playing: " + track.getFileName().toString();
                }
            } catch (UnsupportedAudioFileException e) {
                synchronized (MusicPlayerManager.this) {
                    playing = false;
                    lastStatus = "Unsupported format";
                }
                ZeroXClient.LOGGER.warn("Unsupported audio file {}", track, e);
            } catch (Exception e) {
                synchronized (MusicPlayerManager.this) {
                    playing = false;
                    lastStatus = "Playback error";
                }
                ZeroXClient.LOGGER.error("Failed to play audio track {}", track, e);
            }
        });
    }

    private void applyGainToClip(Clip clip, float linearVolume) {
        if (clip == null || !clip.isOpen()) {
            return;
        }
        try {
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                float clamped = Math.max(0.0001f, Math.min(1.0f, linearVolume));
                float dB = (float) (20.0 * Math.log10(clamped));
                dB = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB));
                gain.setValue(dB);
            }
        } catch (Exception ignored) {
        }
    }
}
