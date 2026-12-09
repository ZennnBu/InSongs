package com.insongs.gui;

import com.insongs.audio.MusicManager;
import com.insongs.audio.MusicTrack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public final class MusicScreen extends Screen {
    private final List<Button> songButtons = new ArrayList<>();
    private int scroll;

    public MusicScreen() { super(Component.literal("InSongs")); }

    @Override
    protected void init() {
        int center = width / 2;
        int panel = Math.min(430, width - 24);
        int left = center - panel / 2;
        int bottom = height - 42;
        addRenderableWidget(Button.builder(Component.literal("PREVIOUS"), b -> MusicManager.previous())
                .bounds(center - 154, bottom, 94, 24).build());
        addRenderableWidget(Button.builder(Component.literal("PLAY / PAUSE"), b -> MusicManager.togglePause())
                .bounds(center - 52, bottom, 104, 24).build());
        addRenderableWidget(Button.builder(Component.literal("NEXT"), b -> MusicManager.next())
                .bounds(center + 60, bottom, 94, 24).build());
        addRenderableWidget(Button.builder(Component.literal("−"), b -> MusicManager.setVolume(MusicManager.volume() - .1f))
                .bounds(left + 8, bottom, 24, 24).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> MusicManager.setVolume(MusicManager.volume() + .1f))
                .bounds(left + panel - 32, bottom, 24, 24).build());
        addRenderableWidget(Button.builder(Component.literal("RESCAN"), b -> {
            MusicManager.refresh();
            rebuildWidgets();
        }).bounds(left + panel - 94, 12, 86, 22).build());

        songButtons.clear();
        List<MusicTrack> tracks = MusicManager.tracks();
        int visible = Math.max(1, Math.min(7, (height - 150) / 28));
        scroll = Math.max(0, Math.min(scroll, Math.max(0, tracks.size() - visible)));
        for (int i = scroll; i < Math.min(tracks.size(), scroll + visible); i++) {
            int index = i;
            Button button = Button.builder(Component.literal(
                    (i == MusicManager.currentIndex() ? "♪  " : "") + tracks.get(i).title()),
                    b -> MusicManager.play(index))
                    .bounds(left + 8, 54 + (i - scroll) * 28, panel - 16, 24).build();
            songButtons.add(button);
            addRenderableWidget(button);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0 && !MusicManager.tracks().isEmpty()) {
            scroll = Math.max(0, Math.min(MusicManager.tracks().size() - 1,
                    scroll + (scrollY < 0 ? 1 : -1)));
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0xE90A0A0A);
        int center = width / 2;
        int panel = Math.min(430, width - 24);
        int left = center - panel / 2;
        graphics.fill(left, 8, left + panel, height - 8, 0xFF171717);
        graphics.fill(left, 8, left + panel, 9, 0xFFE8C45D);
        graphics.fill(left, 8, left + 1, height - 8, 0xFFBDBDBD);
        graphics.fill(left + panel - 1, 8, left + panel, height - 8, 0xFFBDBDBD);
        graphics.fill(left, height - 9, left + panel, height - 8, 0xFFBDBDBD);
        graphics.drawCenteredString(font, Component.literal("INSONGS"), center, 20, 0xFFE8C45D);
        graphics.drawCenteredString(font, Component.literal("PREMIUM MUSIC PLAYER"), center, 35, 0xFFBDBDBD);
        graphics.drawString(font, Component.literal("YOUR MUSIC"), left + 12, 43, 0xFFE8C45D, false);
        if (MusicManager.tracks().isEmpty()) {
            graphics.drawCenteredString(font, Component.literal("No MP3 files found"), center, 105, 0xFFFFFFFF);
            graphics.drawCenteredString(font, Component.literal("Add songs to .minecraft/MusicPlayer/Music"), center, 121, 0xFFAAAAAA);
        }
        graphics.drawString(font, Component.literal("NOW PLAYING"), left + 12, height - 87, 0xFFE8C45D, false);
        graphics.drawString(font, Component.literal(MusicManager.currentTitle()), left + 12, height - 73, 0xFFFFFFFF, false);
        graphics.drawString(font, Component.literal("Volume: " + Math.round(MusicManager.volume() * 100) + "%"),
                left + 40, height - 34, 0xFFDDDDDD, false);
        super.render(graphics, mouseX, mouseY, delta);
    }
}
