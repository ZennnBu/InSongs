package com.insongs.gui;

import com.insongs.InSongsSettings;
import com.insongs.audio.MusicManager;
import com.insongs.audio.MusicTrack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public final class MusicScreen extends Screen {
    private final List<Button> songButtons = new ArrayList<>();
    private int scroll;
    private String searchText = "";
    private String playlistText = "My Playlist";
    private String selectedPlaylist = "";
    private boolean searchFocused, playlistFocused;

    public MusicScreen() { super(Component.literal("InSongs")); }

    @Override
    protected void init() {
        int center = width / 2, panel = Math.min(430, width - 24), left = center - panel / 2;
        int accent = InSongsSettings.accent();
        if (selectedPlaylist.isBlank() && !MusicManager.playlistNames().isEmpty())
            selectedPlaylist = MusicManager.playlistNames().get(0);

        addRenderableWidget(Button.builder(Component.literal("THEME"), b -> InSongsSettings.cycleTheme())
                .bounds(left + panel - 72, 12, 64, 18).build());

        addRenderableWidget(Button.builder(Component.literal("CREATE"), b -> {
            if (MusicManager.createPlaylist(playlistText)) selectedPlaylist = playlistText.trim();
        }).bounds(left + 8, 96, 70, 18).build());
        addRenderableWidget(Button.builder(Component.literal("ADD SONG"), b -> {
            if (!selectedPlaylist.isBlank()) MusicManager.addCurrentToPlaylist(selectedPlaylist);
        }).bounds(left + 82, 96, 76, 18).build());
        addRenderableWidget(Button.builder(Component.literal("PLAY LIST"), b -> {
            if (!selectedPlaylist.isBlank()) MusicManager.playPlaylist(selectedPlaylist);
        }).bounds(left + 162, 96, 76, 18).build());
        addRenderableWidget(Button.builder(Component.literal("RENAME"), b -> {
            if (!selectedPlaylist.isBlank() && MusicManager.renamePlaylist(selectedPlaylist, playlistText))
                selectedPlaylist = playlistText.trim();
        }).bounds(left + 242, 96, 72, 18).build());
        addRenderableWidget(Button.builder(Component.literal("DELETE"), b -> {
            if (!selectedPlaylist.isBlank()) MusicManager.deletePlaylist(selectedPlaylist);
            selectedPlaylist = MusicManager.playlistNames().isEmpty() ? "" : MusicManager.playlistNames().get(0);
        }).bounds(left + 318, 96, 72, 18).build());

        int bottom = height - 42;
        addRenderableWidget(Button.builder(Component.literal("PREVIOUS"), b -> MusicManager.previous())
                .bounds(center - 154, bottom, 94, 20).build());
        addRenderableWidget(Button.builder(Component.literal("PLAY / PAUSE"), b -> MusicManager.togglePause())
                .bounds(center - 52, bottom, 104, 20).build());
        addRenderableWidget(Button.builder(Component.literal("NEXT"), b -> MusicManager.next())
                .bounds(center + 60, bottom, 94, 20).build());
        addRenderableWidget(Button.builder(Component.literal("−"), b -> MusicManager.setVolume(MusicManager.volume() - .1f))
                .bounds(left + 8, bottom, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> MusicManager.setVolume(MusicManager.volume() + .1f))
                .bounds(left + panel - 32, bottom, 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal("RESCAN"), b -> {
            MusicManager.refresh(); rebuildWidgets();
        }).bounds(left + panel - 94, 12, 86, 18).build());

        songButtons.clear();
        List<MusicTrack> tracks = MusicManager.search(searchText);
        int visible = Math.max(1, Math.min(6, (height - 190) / 25));
        scroll = Math.max(0, Math.min(scroll, Math.max(0, tracks.size() - visible)));
        for (int i = scroll; i < Math.min(tracks.size(), scroll + visible); i++) {
            MusicTrack track = tracks.get(i);
            int index = MusicManager.tracks().indexOf(track);
            Button button = Button.builder(Component.literal(
                    (index == MusicManager.currentIndex() ? "♪ " : "") + track.title() + "  ·  " + track.artist()),
                    b -> MusicManager.play(index))
                    .bounds(left + 8, 124 + (i - scroll) * 25, panel - 16, 19).build();
            songButtons.add(button);
            addRenderableWidget(button);
        }
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (searchFocused && !Character.isISOControl(codePoint)) {
            searchText += codePoint; scroll = 0; rebuildWidgets(); return true;
        }
        if (playlistFocused && !Character.isISOControl(codePoint)) {
            if (playlistText.length() < 32) playlistText += codePoint;
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 259) {
            if (searchFocused && !searchText.isEmpty()) {
                searchText = searchText.substring(0, searchText.length() - 1); rebuildWidgets(); return true;
            }
            if (playlistFocused && !playlistText.isEmpty()) {
                playlistText = playlistText.substring(0, playlistText.length() - 1); return true;
            }
        }
        if (keyCode == 256 && (searchFocused || playlistFocused)) {
            searchFocused = false; playlistFocused = false; return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int center = width / 2, panel = Math.min(430, width - 24), left = center - panel / 2;
        searchFocused = mouseX >= left + 8 && mouseX <= left + panel - 8 && mouseY >= 49 && mouseY <= 68;
        playlistFocused = mouseX >= left + 8 && mouseX <= left + panel - 8 && mouseY >= 72 && mouseY <= 91;
        if (mouseY >= height - 82 && mouseY <= height - 66 && mouseX >= left + 12 && mouseX <= left + panel - 12) {
            MusicManager.seek((float) ((mouseX - (left + 12)) / (panel - 24)));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            scroll = Math.max(0, Math.min(MusicManager.search(searchText).size() - 1,
                    scroll + (scrollY < 0 ? 1 : -1)));
            rebuildWidgets(); return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int accent = InSongsSettings.accent();
        graphics.fill(0, 0, width, height, 0xE90A0A0A);
        int center = width / 2, panel = Math.min(430, width - 24), left = center - panel / 2;
        graphics.fill(left, 8, left + panel, height - 8, 0xFF171717);
        graphics.fill(left, 8, left + panel, 9, accent);
        graphics.fill(left, 8, left + 1, height - 8, 0xFFBDBDBD);
        graphics.fill(left + panel - 1, 8, left + panel, height - 8, 0xFFBDBDBD);
        graphics.fill(left, height - 9, left + panel, height - 8, 0xFFBDBDBD);
        graphics.text(font, "INSONGS", center - font.width("INSONGS") / 2, 18, accent, true);
        graphics.text(font, "PREMIUM MUSIC PLAYER", center - font.width("PREMIUM MUSIC PLAYER") / 2, 32, 0xFFBDBDBD, false);
        graphics.fill(left + 8, 49, left + panel - 8, 68, 0xFF090909);
        graphics.fill(left + 8, 49, left + panel - 8, 50, searchFocused ? accent : 0xFF777777);
        graphics.text(font, "Search: " + searchText + (searchFocused ? "|" : ""), left + 14, 55, 0xFFFFFFFF, false);
        graphics.fill(left + 8, 72, left + panel - 8, 91, 0xFF090909);
        graphics.fill(left + 8, 72, left + panel - 8, 73, playlistFocused ? accent : 0xFF777777);
        graphics.text(font, "Playlist name: " + playlistText + (playlistFocused ? "|" : ""), left + 14, 78, 0xFFFFFFFF, false);
        graphics.text(font, "Playlist: " + (selectedPlaylist.isBlank() ? "none" : selectedPlaylist),
                left + 10, 116, accent, false);
        if (MusicManager.search(searchText).isEmpty()) {
            String empty = "No matching MP3 files";
            graphics.text(font, empty, center - font.width(empty) / 2, 154, 0xFFFFFFFF, false);
        }
        graphics.text(font, "NOW PLAYING: " + MusicManager.currentTitle(), left + 12, height - 104, accent, false);
        graphics.text(font, MusicManager.currentArtist() + "  •  " + MusicManager.currentAlbum(),
                left + 12, height - 91, 0xFFCCCCCC, false);
        int barX = left + 12, barY = height - 82, barW = panel - 24;
        graphics.fill(barX, barY, barX + barW, barY + 4, 0xFF555555);
        graphics.fill(barX, barY, barX + (int)(barW * MusicManager.progress()), barY + 4, accent);
        graphics.text(font, time(MusicManager.positionMillis()) + " / " + time(MusicManager.durationMillis()),
                left + 12, height - 75, 0xFFBBBBBB, false);
        graphics.text(font, "Volume: " + Math.round(MusicManager.volume() * 100) + "%   |   O GUI  G Gaming  P Pause  B Prev  N Next  M Mini",
                left + 40, height - 34, 0xFFDDDDDD, false);
    }

    private static String time(long millis) {
        long seconds = Math.max(0, millis / 1000);
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
