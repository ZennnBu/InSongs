package com.insongs.gui;

import com.insongs.audio.MusicManager;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class LyricsOverlay {
    private LyricsOverlay() {}

    public static void register() {
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("insongs", "lyrics"),
                LyricsOverlay::render
        );
    }

    private static void render(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker tickCounter) {
        String line = MusicManager.currentLyrics();
        if (line == null || line.isBlank()) return;

        Minecraft client = Minecraft.getInstance();
        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();
        int textWidth = client.font.width(line);
        int x = (width - textWidth) / 2;
        int y = height - 54;

        graphics.fill(x - 12, y - 7, x + textWidth + 12, y + 13, 0xB8000000);
        graphics.fill(x - 12, y - 7, x + textWidth + 12, y - 6, 0xFFE8C45D);
        graphics.text(client.font, line, x, y - 2, 0xFFFFE6A0, true);
    }
}
