package com.insongs.lyrics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LrcLyrics {
    private static final Pattern TIMESTAMP = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:[.,](\\d{1,3}))?\\]");
    private static final Pattern OFFSET = Pattern.compile("\\[offset:([+-]?\\d+)\\]", Pattern.CASE_INSENSITIVE);
    private final List<Entry> entries;

    private LrcLyrics(List<Entry> entries) {
        this.entries = entries.stream().sorted(Comparator.comparingLong(Entry::millis)).toList();
    }

    public static LrcLyrics load(Path path) throws IOException {
        List<Entry> result = new ArrayList<>();
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        long offset = 0;
        for (String line : lines) {
            Matcher offsetMatcher = OFFSET.matcher(line);
            if (offsetMatcher.find()) {
                try { offset = Long.parseLong(offsetMatcher.group(1)); } catch (NumberFormatException ignored) {}
            }
        }
        for (String line : lines) {
            Matcher matcher = TIMESTAMP.matcher(line);
            List<Long> stamps = new ArrayList<>();
            int end = 0;
            while (matcher.find()) {
                long minutes = Long.parseLong(matcher.group(1));
                long seconds = Long.parseLong(matcher.group(2));
                String fraction = matcher.group(3) == null ? "0" : matcher.group(3);
                long millis = fraction.length() == 1 ? Long.parseLong(fraction) * 100
                        : fraction.length() == 2 ? Long.parseLong(fraction) * 10 : Long.parseLong(fraction);
                stamps.add((minutes * 60 + seconds) * 1000 + millis + offset);
                end = matcher.end();
            }
            if (stamps.isEmpty()) continue;
            String text = line.substring(end).trim();
            for (long stamp : stamps) result.add(new Entry(Math.max(0, stamp), text));
        }
        return new LrcLyrics(result);
    }

    public boolean isEmpty() { return entries.isEmpty(); }

    public String lineAt(long millis) {
        String current = "";
        for (Entry entry : entries) {
            if (entry.millis() > millis) break;
            current = entry.text();
        }
        return current;
    }

    public record Entry(long millis, String text) {}
}