package com.insongs.audio;

import com.insongs.lyrics.LrcLyrics;
import com.insongs.lyrics.OnlineLyrics;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class MusicManager {
    private static Path root, musicDir, lyricsDir, playlistsFile;
    private static final List<MusicTrack> TRACKS = new ArrayList<>();
    private static final Map<String, List<String>> PLAYLISTS = new LinkedHashMap<>();
    private static Clip clip;
    private static int currentIndex = -1, scanTicks;
    private static float volume = 0.75f;
    private static LrcLyrics lyrics;
    private static String lyricLine = "";
    private static Path pendingLyricsPath;
    private static boolean onlineLookupPending;
    private static String activePlaylist = "";

    private MusicManager() {}

    public static synchronized void initialize(Path gameDirectory) {
        root = gameDirectory.resolve("MusicPlayer");
        musicDir = root.resolve("Music");
        lyricsDir = root.resolve("Lyrics");
        playlistsFile = root.resolve("playlists.properties");
        try {
            Files.createDirectories(musicDir);
            Files.createDirectories(lyricsDir);
            loadPlaylists();
            refresh();
        } catch (Exception e) {
            System.err.println("[InSongs] Setup failed: " + e.getMessage());
        }
    }

    public static synchronized void refresh() {
        Path playing = currentTrack() == null ? null : currentTrack().file();
        TRACKS.clear();
        if (musicDir == null) return;
        try (var files = Files.list(musicDir)) {
            files.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp3"))
                    .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .forEach(p -> TRACKS.add(readTrack(p)));
        } catch (Exception e) {
            System.err.println("[InSongs] Scan failed: " + e.getMessage());
        }
        currentIndex = -1;
        if (playing != null) for (int i = 0; i < TRACKS.size(); i++)
            if (TRACKS.get(i).file().equals(playing)) currentIndex = i;
    }

    private static MusicTrack readTrack(Path file) {
        String title = strip(file.getFileName().toString());
        String artist = "Unknown artist", album = "Unknown album";
        try (RandomAccessFile mp3 = new RandomAccessFile(file.toFile(), "r")) {
            String[] v2 = readId3v2(mp3);
            if (!v2[0].isBlank()) title = v2[0];
            if (!v2[1].isBlank()) artist = v2[1];
            if (!v2[2].isBlank()) album = v2[2];
            if (mp3.length() >= 128) {
                mp3.seek(mp3.length() - 128);
                byte[] tag = new byte[128];
                mp3.readFully(tag);
                if (tag[0] == 'T' && tag[1] == 'A' && tag[2] == 'G') {
                    if (title.equals(strip(file.getFileName().toString()))) title = nonBlank(id3(tag, 3, 30), title);
                    if (artist.equals("Unknown artist")) artist = nonBlank(id3(tag, 33, 30), artist);
                    if (album.equals("Unknown album")) album = nonBlank(id3(tag, 63, 30), album);
                }
            }
        } catch (Exception ignored) {}
        return new MusicTrack(title, artist, album, file);
    }

    private static String[] readId3v2(RandomAccessFile file) {
        String[] result = {"", "", ""};
        try {
            file.seek(0);
            byte[] header = new byte[10];
            file.readFully(header);
            if (header[0] != 'I' || header[1] != 'D' || header[2] != '3') return result;
            int major = header[3] & 255;
            int size = syncSafe(header, 6);
            if (size <= 0 || size > 16_000_000 || size > file.length() - 10) return result;
            byte[] tag = new byte[size];
            file.readFully(tag);
            int offset = (header[5] & 0x40) != 0 ? extendedHeaderSize(tag, major) : 0;
            while (offset + 10 <= tag.length) {
                String id = new String(tag, offset, major == 2 ? 3 : 4, StandardCharsets.ISO_8859_1);
                int frameHeader = major == 2 ? 6 : 10;
                if (id.trim().isEmpty() || id.charAt(0) == 0) break;
                int frameSize = major == 2 ? ((tag[offset + 3] & 255) << 16) | ((tag[offset + 4] & 255) << 8) | (tag[offset + 5] & 255)
                        : major == 4 ? syncSafe(tag, offset + 4) : int32(tag, offset + 4);
                if (frameSize <= 0 || offset + frameHeader + frameSize > tag.length) break;
                String key = switch (id) {
                    case "TIT2", "TT2" -> "title";
                    case "TPE1", "TP1" -> "artist";
                    case "TALB", "TAL" -> "album";
                    default -> "";
                };
                if (!key.isEmpty()) {
                    String value = decodeText(tag, offset + frameHeader, frameSize);
                    int slot = key.equals("title") ? 0 : key.equals("artist") ? 1 : 2;
                    result[slot] = value;
                }
                offset += frameHeader + frameSize;
            }
        } catch (Exception ignored) {}
        return result;
    }

    private static int extendedHeaderSize(byte[] tag, int version) {
        if (tag.length < 4) return 0;
        int size = version == 4 ? syncSafe(tag, 0) : int32(tag, 0);
        return Math.max(0, Math.min(size, tag.length));
    }
    private static int syncSafe(byte[] b, int o) {
        return ((b[o] & 127) << 21) | ((b[o + 1] & 127) << 14) | ((b[o + 2] & 127) << 7) | (b[o + 3] & 127);
    }
    private static int int32(byte[] b, int o) {
        return ((b[o] & 255) << 24) | ((b[o + 1] & 255) << 16) | ((b[o + 2] & 255) << 8) | (b[o + 3] & 255);
    }
    private static String decodeText(byte[] b, int offset, int length) {
        if (length <= 1) return "";
        int encoding = b[offset] & 255;
        Charset charset = switch (encoding) {
            case 1 -> StandardCharsets.UTF_16;
            case 2 -> StandardCharsets.UTF_16BE;
            case 3 -> StandardCharsets.UTF_8;
            default -> StandardCharsets.ISO_8859_1;
        };
        return new String(b, offset + 1, length - 1, charset).replace("\u0000", "").trim();
    }
    private static String id3(byte[] bytes, int offset, int length) {
        return new String(bytes, offset, length, StandardCharsets.ISO_8859_1).replace("\0", "").trim();
    }
    private static String nonBlank(String value, String fallback) { return value == null || value.isBlank() ? fallback : value; }

    public static synchronized List<MusicTrack> tracks() { return List.copyOf(TRACKS); }
    public static synchronized List<MusicTrack> search(String query) {
        if (query == null || query.isBlank()) return tracks();
        String q = query.toLowerCase(Locale.ROOT);
        return TRACKS.stream().filter(t -> (t.title() + " " + t.artist() + " " + t.album())
                .toLowerCase(Locale.ROOT).contains(q)).toList();
    }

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
            System.err.println("[InSongs] Playback failed for " + track.file().getFileName()
                    + " (" + e.getClass().getSimpleName() + "): " + e.getMessage());
            e.printStackTrace();
            if (clip != null) {
                try { clip.close(); } catch (Exception ignored) {}
                clip = null;
            }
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
        lyricLine = "";
        onlineLookupPending = true;
        OnlineLyrics.search(track.title(), track.artist(), track.album(), pendingLyricsPath);
    }

    public static synchronized void tick() {
        if (++scanTicks >= 100) { scanTicks = 0; refresh(); }
        if (onlineLookupPending && pendingLyricsPath != null && Files.exists(pendingLyricsPath)) {
            try {
                LrcLyrics downloaded = LrcLyrics.load(pendingLyricsPath);
                if (downloaded != null && !downloaded.isEmpty()) { lyrics = downloaded; onlineLookupPending = false; }
            } catch (Exception ignored) {}
        }
        if (clip == null || !clip.isOpen()) return;
        if (clip.isRunning() && lyrics != null) { lyricLine = lyrics.lineAt(clip.getMicrosecondPosition() / 1000); }
        if (!clip.isRunning() && clip.getMicrosecondLength() > 0
                && clip.getMicrosecondPosition() >= clip.getMicrosecondLength() - 1000) next();
    }

    public static synchronized void togglePause() {
        if (clip != null) { if (clip.isRunning()) clip.stop(); else clip.start(); }
    }
    public static synchronized void stop() {
        if (clip != null) { clip.stop(); clip.close(); clip = null; }
        lyricLine = ""; lyrics = null; pendingLyricsPath = null; onlineLookupPending = false;
    }
    public static synchronized void next() {
        List<String> queue = activeQueue();
        if (!queue.isEmpty()) {
            String current = currentTrack() == null ? "" : currentTrack().file().getFileName().toString();
            int at = queue.indexOf(current);
            String target = queue.get((at + 1) % queue.size());
            int index = findTrack(target);
            if (index >= 0) { play(index); return; }
        }
        if (!TRACKS.isEmpty()) play((currentIndex + 1 + TRACKS.size()) % TRACKS.size());
    }
    public static synchronized void previous() {
        List<String> queue = activeQueue();
        if (!queue.isEmpty()) {
            String current = currentTrack() == null ? "" : currentTrack().file().getFileName().toString();
            int at = queue.indexOf(current);
            String target = queue.get((at <= 0 ? queue.size() : at) - 1);
            int index = findTrack(target);
            if (index >= 0) { play(index); return; }
        }
        if (!TRACKS.isEmpty()) play((currentIndex - 1 + TRACKS.size()) % TRACKS.size());
    }
    private static int findTrack(String file) {
        for (int i = 0; i < TRACKS.size(); i++) if (TRACKS.get(i).file().getFileName().toString().equals(file)) return i;
        return -1;
    }
    private static List<String> activeQueue() {
        List<String> queue = PLAYLISTS.get(activePlaylist);
        return queue == null ? List.of() : List.copyOf(queue);
    }
    public static synchronized float volume() { return volume; }
    public static synchronized void setVolume(float value) {
        volume = Math.max(0, Math.min(1, value)); applyVolume();
    }
    private static void applyVolume() {
        if (clip != null && clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl c = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float db = volume <= 0.001f ? c.getMinimum() : (float) (20 * Math.log10(volume));
            c.setValue(Math.max(c.getMinimum(), Math.min(c.getMaximum(), db)));
        }
    }
    public static synchronized void seek(float fraction) {
        if (clip != null && clip.isOpen()) clip.setMicrosecondPosition((long) (clip.getMicrosecondLength() * Math.max(0, Math.min(1, fraction))));
    }
    public static synchronized float progress() {
        return clip == null || clip.getMicrosecondLength() <= 0 ? 0f : (float) clip.getMicrosecondPosition() / clip.getMicrosecondLength();
    }
    public static synchronized long positionMillis() { return clip == null ? 0 : clip.getMicrosecondPosition() / 1000; }
    public static synchronized long durationMillis() { return clip == null ? 0 : clip.getMicrosecondLength() / 1000; }
    public static synchronized boolean isPlaying() { return clip != null && clip.isRunning(); }
    public static synchronized String currentTitle() { return currentTrack() == null ? "No song selected" : currentTrack().title(); }
    public static synchronized String currentArtist() { return currentTrack() == null ? "" : currentTrack().artist(); }
    public static synchronized String currentAlbum() { return currentTrack() == null ? "" : currentTrack().album(); }
    public static synchronized MusicTrack currentTrack() { return currentIndex >= 0 && currentIndex < TRACKS.size() ? TRACKS.get(currentIndex) : null; }
    public static synchronized String currentLyrics() { return lyricLine; }
    public static synchronized int currentIndex() { return currentIndex; }

    private static void loadPlaylists() {
        PLAYLISTS.clear();
        if (playlistsFile == null || !Files.exists(playlistsFile)) return;
        Properties p = new Properties();
        try (var in = Files.newInputStream(playlistsFile)) {
            p.load(in);
            for (String name : p.stringPropertyNames()) {
                String raw = p.getProperty(name, "");
                PLAYLISTS.put(name, raw.isBlank() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(raw.split("\\|"))));
            }
        } catch (Exception e) { System.err.println("[InSongs] Playlist load failed: " + e.getMessage()); }
    }
    private static void savePlaylists() {
        Properties p = new Properties();
        PLAYLISTS.forEach((name, files) -> p.setProperty(name, String.join("|", files)));
        try (var out = Files.newOutputStream(playlistsFile)) { p.store(out, "InSongs playlists"); }
        catch (Exception e) { System.err.println("[InSongs] Playlist save failed: " + e.getMessage()); }
    }
    public static synchronized List<String> playlistNames() { return List.copyOf(PLAYLISTS.keySet()); }
    public static synchronized List<String> playlistSongs(String name) { return PLAYLISTS.containsKey(name) ? List.copyOf(PLAYLISTS.get(name)) : List.of(); }
    public static synchronized String activePlaylist() { return activePlaylist; }
    public static synchronized void selectPlaylist(String name) { if (PLAYLISTS.containsKey(name)) activePlaylist = name; }
    public static synchronized boolean createPlaylist(String name) {
        String n = cleanName(name);
        if (n.isBlank() || PLAYLISTS.containsKey(n)) return false;
        PLAYLISTS.put(n, new ArrayList<>()); activePlaylist = n; savePlaylists(); return true;
    }
    public static synchronized boolean renamePlaylist(String oldName, String newName) {
        String n = cleanName(newName);
        if (!PLAYLISTS.containsKey(oldName) || n.isBlank() || PLAYLISTS.containsKey(n)) return false;
        Map<String,List<String>> copy = new LinkedHashMap<>();
        PLAYLISTS.forEach((k,v) -> copy.put(k.equals(oldName) ? n : k, v));
        PLAYLISTS.clear(); PLAYLISTS.putAll(copy);
        if (activePlaylist.equals(oldName)) activePlaylist = n;
        savePlaylists(); return true;
    }
    public static synchronized void deletePlaylist(String name) {
        PLAYLISTS.remove(name); if (activePlaylist.equals(name)) activePlaylist = "";
        savePlaylists();
    }
    public static synchronized boolean addCurrentToPlaylist(String name) {
        MusicTrack t = currentTrack();
        if (t == null || !PLAYLISTS.containsKey(name)) return false;
        String file = t.file().getFileName().toString();
        List<String> entries = PLAYLISTS.get(name);
        if (!entries.contains(file)) entries.add(file);
        activePlaylist = name; savePlaylists(); return true;
    }
    public static synchronized boolean removeCurrentFromPlaylist(String name) {
        MusicTrack t = currentTrack();
        if (t == null || !PLAYLISTS.containsKey(name)) return false;
        boolean removed = PLAYLISTS.get(name).remove(t.file().getFileName().toString());
        if (removed) savePlaylists();
        return removed;
    }
    public static synchronized void playPlaylist(String name) {
        List<String> files = PLAYLISTS.get(name);
        if (files == null || files.isEmpty()) return;
        activePlaylist = name;
        for (String file : files) {
            int index = findTrack(file);
            if (index >= 0) { play(index); return; }
        }
    }
    private static String cleanName(String name) {
        if (name == null) return "";
        String clean = name.trim().replace("|", "").replace("=", "");
        return clean.substring(0, Math.min(clean.length(), 32));
    }
    private static String strip(String name) { int dot = name.lastIndexOf('.'); return dot > 0 ? name.substring(0, dot) : name; }
}