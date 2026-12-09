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
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NORMAL).build();
    private static final Pattern SYNCED = Pattern.compile("\\\"syncedLyrics\\\"\\s*:\\s*\\\"((?:\\\\\\\\.|[^\\\"])*)\\\"");
    private OnlineLyrics() {}

    public static void search(String title, Path destination) { search(title, "", "", destination); }

    public static void search(String title, String artist, String album, Path destination) {
        Thread thread = new Thread(() -> {
            try {
                StringBuilder url = new StringBuilder("https://lrclib.net/api/get?track_name=").append(encode(title));
                if (artist != null && !artist.isBlank()) url.append("&artist_name=").append(encode(artist));
                if (album != null && !album.isBlank() && !album.equalsIgnoreCase("Unknown album"))
                    url.append("&album_name=").append(encode(album));
                HttpRequest request = HttpRequest.newBuilder(URI.create(url.toString()))
                        .timeout(Duration.ofSeconds(10)).header("User-Agent", "InSongs/1.0").GET().build();
                HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) return;
                Matcher matcher = SYNCED.matcher(response.body());
                if (!matcher.find()) return;
                String lrc = unescapeJson(matcher.group(1));
                if (lrc.isBlank()) return;
                Files.createDirectories(destination.getParent());
                Files.writeString(destination, lrc, StandardCharsets.UTF_8);
            } catch (Exception ignored) {
                // Online lyrics are optional; local playback continues if lookup fails.
            }
        }, "InSongs-Lyrics-Lookup");
        thread.setDaemon(true);
        thread.start();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private static String unescapeJson(String value) {
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c != '\\' || i + 1 >= value.length()) { out.append(c); continue; }
            char escaped = value.charAt(++i);
            switch (escaped) {
                case 'n' -> out.append('\n');
                case 'r' -> out.append('\r');
                case 't' -> out.append('\t');
                case 'b' -> out.append('\b');
                case 'f' -> out.append('\f');
                case '"' -> out.append('"');
                case '\\' -> out.append('\\');
                case '/' -> out.append('/');
                case 'u' -> {
                    if (i + 4 < value.length()) {
                        try { out.append((char) Integer.parseInt(value.substring(i + 1, i + 5), 16)); i += 4; }
                        catch (NumberFormatException ex) { out.append('u'); }
                    } else out.append('u');
                }
                default -> out.append(escaped);
            }
        }
        return out.toString();
    }
}