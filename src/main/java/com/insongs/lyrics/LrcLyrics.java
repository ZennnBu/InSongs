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
    private static final Pattern LINE = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?\\](.*)");
    private final List<Entry> entries;

    private LrcLyrics(List<Entry> entries) {
        this.entries = entries.stream().sorted(Comparator.comparingLong(Entry::millis)).toList();
    }

    public static LrcLyrics load(Path path) throws IOException {
        List<Entry> result = new ArrayList<>();
        for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            Matcher m = LINE.matcher(line);
            if (!m.matches()) continue;
            long min = Long.parseLong(m.group(1));
            long sec = Long.parseLong(m.group(2));
            String f = m.group(3) == null ? "0" : m.group(3);
            long ms = f.length() == 1 ? Long.parseLong(f) * 100
                    : f.length() == 2 ? Long.parseLong(f) * 10 : Long.parseLong(f);
            result.add(new Entry((min * 60 + sec) * 1000 + ms, m.group(4).trim()));
        }
        return new LrcLyrics(result);
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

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
