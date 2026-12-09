package com.insongs.audio;

import java.nio.file.Path;

public record MusicTrack(String title, String artist, String album, Path file) {
    public MusicTrack(String title, Path file) {
        this(title, "Unknown artist", "Unknown album", file);
    }
}
