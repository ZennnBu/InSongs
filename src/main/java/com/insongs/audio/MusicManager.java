package com.insongs.audio;

import com.insongs.lyrics.LrcLyrics;
import com.insongs.lyrics.OnlineLyrics;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class MusicManager {
    private static Path root;
    private static Path musicDir;
    private static Path lyricsDir;
    private static final List<MusicTrack> TRACKS = new ArrayList<>();
    private static Clip clip;
    private static int currentIndex = -1;
    private static float volume = 0.75f;
    private static LrcLyrics lyrics;
    private static String lyricLine = "";
    private static Path pendingLyricsPath;
    private static boolean onlineLookupPending;

    private MusicManager() {}

    public static synchronized void initialize(Path gameDirectory) {
        root = gameDirectory.resolve("MusicPlayer");
        musicDir = root.resolve("Music");
        lyricsDir = root.resolve("Lyrics");
        try {
            Files.createDirectories(musicDir);
            Files.createDirectories(lyricsDir);
            refresh();
        } catch (Exception e) {
            System.err.println("[InSongs] Folder setup failed: " + e.getMessage());
        }
    }

    public static synchronized void refresh() {
        TRACKS.clear();
        if (musicDir == null) return;
        try (var files = Files.list(musicDir)) {
            files.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase().endsWith(".mp3"))
                    .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase()))
                    .forEach(p -> TRACKS.add(new MusicTrack(strip(p.getFileName().toString()), p)));
        } catch (Exception e) {
            System.err.println("[InSongs] Music scan failed: " + e.getMessage());
        }
        if (currentIndex >= TRACKS.size()) currentIndex = TRACKS.isEmpty() ? -1 : 0;
    }

    public static synchronized List<MusicTrack> tracks() { return List.copyOf(TRACKS); }

    public static synchronized void play(int index) {
        if (index < 0 || index >= TRACKS.size()) return;
        stop();
        currentIndex = index;
        MusicTrack track = TRACKS.get(index);
        try (AudioInputStream source = AudioSystem.getAudioInputStream(track.file().toFile())) {
            var format = source.getFormat();
            var pcmFormat = new javax.sound.sampled.AudioFormat(
                    javax.sound.sampled.AudioFormat.Encoding.PCM_SIGNED, format.getSampleRate(), 16,
                    format.getChannels(), format.getChannels() * 2, format.getSampleRate(), false);
            try (AudioInputStream pcm = AudioSystem.getAudioInputStream(pcmFormat, source)) {
                clip = AudioSystem.getClip();
                clip.open(pcm);
            }
            applyVolume();
            clip.start();
            loadLyrics(track);
        } catch (Exception e) {
            System.err.println("[InSongs] Playback failed: " + e.getMessage());
            clip = null;
        }
    }

    private static void loadLyrics(MusicTrack track) {
        pendingLyricsPath = lyricsDir.resolve(strip(track.file().getFileName().toString()) + ".lrc");
        onlineLookupPending = false;
        try {
            if (Files.exists(pendingLyricsPath)) {
                lyrics = LrcLyrics.load(pendingLyricsPath);
                return;
            }
        } catch (Exception ignored) {}
        lyrics = null;
        onlineLookupPending = true;
        OnlineLyrics.search(track.title(), pendingLyricsPath);
    }

    public static synchronized void tick() {
        if (onlineLookupPending && pendingLyricsPath != null && Files.exists(pendingLyricsPath)) {
            try {
                LrcLyrics downloaded = LrcLyrics.load(pendingLyricsPath);
                if (downloaded != null && !downloaded.isEmpty()) {
                    lyrics = downloaded;
                    onlineLookupPending = false;
                }
            } catch (Exception ignored) {}
        }
        if (clip == null || !clip.isOpen()) return;
        if (clip.isRunning() && lyrics != null) {
            String line = lyrics.lineAt(clip.getMicrosecondPosition() / 1000);
            if (!line.isBlank()) lyricLine = line;
        }
        if (!clip.isRunning() && clip.getMicrosecondLength() > 0
                && clip.getMicrosecondPosition() >= clip.getMicrosecondLength() - 1000) next();
    }

    public static synchronized void togglePause() {
        if (clip != null) {
            if (clip.isRunning()) clip.stop();
            else clip.start();
        }
    }

    public static synchronized void stop() {
        if (clip != null) {
            clip.stop();
            clip.close();
            clip = null;
        }
        lyricLine = "";
        lyrics = null;
        pendingLyricsPath = null;
        onlineLookupPending = false;
    }

    public static synchronized void next() {
        if (!TRACKS.isEmpty()) play((currentIndex + 1 + TRACKS.size()) % TRACKS.size());
    }

    public static synchronized void previous() {
        if (!TRACKS.isEmpty()) play((currentIndex - 1 + TRACKS.size()) % TRACKS.size());
    }

    public static synchronized void setVolume(float value) {
        volume = Math.max(0, Math.min(1, value));
        applyVolume();
    }

    private static void applyVolume() {
        if (clip != null && clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl c = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float db = volume <= 0.001f ? c.getMinimum() : (float) (20 * Math.log10(volume));
            c.setValue(Math.max(c.getMinimum(), Math.min(c.getMaximum(), db)));
        }
    }

    public static synchronized boolean isPlaying() { return clip != null && clip.isRunning(); }
    public static synchronized String currentTitle() {
        return currentIndex >= 0 && currentIndex < TRACKS.size()
                ? TRACKS.get(currentIndex).title() : "No song selected";
    }
    public static synchronized String currentLyrics() { return lyricLine; }
    public static synchronized float volume() { return volume; }
    public static synchronized int currentIndex() { return currentIndex; }

    private static String strip(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }
}
