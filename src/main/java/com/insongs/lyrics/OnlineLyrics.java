package com.insongs.lyrics;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class OnlineLyrics {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private static final Pattern SYNCED = Pattern.compile("\\\"syncedLyrics\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"])*)\\\"");
    private OnlineLyrics() {}
    public static void search(String title, Path destination) {
        Thread thread = new Thread(() -> {
            try {
                String q = URLEncoder.encode(title, StandardCharsets.UTF_8);
                HttpRequest request = HttpRequest.newBuilder(URI.create("https://lrclib.net/api/get?track_name=" + q))
                        .timeout(Duration.ofSeconds(8)).header("User-Agent", "InSongs/1.0").GET().build();
                HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) return;
                Matcher m = SYNCED.matcher(response.body());
                if (!m.find()) return;
                String lrc = m.group(1).replace("\\n", "\n").replace("\\r", "\r")
                        .replace("\\t", "\t").replace("\\\"", "\"").replace("\\\\", "\\");
                Files.createDirectories(destination.getParent());
                Files.writeString(destination, lrc, StandardCharsets.UTF_8);
            } catch (Exception ignored) {
                // Online lyrics are optional; local playback continues if lookup fails.
            }
        }, "InSongs-Lyrics-Lookup");
        thread.setDaemon(true);
        thread.start();
    }
}
