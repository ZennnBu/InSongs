package com.insongs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class InSongsSettings {
    private static Path file;
    private static int theme = 0;
    private static boolean miniPlayer;
    private static double gamingVolume = 0.35;
    private InSongsSettings() {}
    public static synchronized void initialize(Path gameDirectory) {
        file = gameDirectory.resolve("MusicPlayer").resolve("settings.properties");
        try {
            Files.createDirectories(file.getParent());
            Properties p = new Properties();
            if (Files.exists(file)) try (var in = Files.newInputStream(file)) { p.load(in); }
            theme = Math.max(0, Math.min(2, Integer.parseInt(p.getProperty("theme", "0"))));
            miniPlayer = Boolean.parseBoolean(p.getProperty("miniPlayer", "false"));
            gamingVolume = Math.max(0.05, Math.min(1.0, Double.parseDouble(p.getProperty("gamingVolume", "0.35"))));
        } catch (Exception ignored) {}
    }
    public static synchronized int accent() {
        return switch (theme) { case 1 -> 0xFF65D6E8; case 2 -> 0xFFB78CFF; default -> 0xFFE8C45D; };
    }
    public static synchronized int theme() { return theme; }
    public static synchronized String themeName() { return switch (theme) { case 1 -> "CYAN"; case 2 -> "PURPLE"; default -> "GOLD"; }; }
    public static synchronized void cycleTheme() { theme = (theme + 1) % 3; save(); }
    public static synchronized boolean miniPlayer() { return miniPlayer; }
    public static synchronized void toggleMiniPlayer() { miniPlayer = !miniPlayer; save(); }
    public static synchronized double gamingVolume() { return gamingVolume; }
    public static synchronized void setGamingVolume(double value) { gamingVolume = Math.max(0.05, Math.min(1.0, value)); save(); }
    private static void save() {
        if (file == null) return;
        Properties p = new Properties();
        p.setProperty("theme", Integer.toString(theme));
        p.setProperty("miniPlayer", Boolean.toString(miniPlayer));
        p.setProperty("gamingVolume", Double.toString(gamingVolume));
        try (var out = Files.newOutputStream(file)) { p.store(out, "InSongs settings"); }
        catch (IOException ignored) {}
    }
}