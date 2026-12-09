package com.insongs.gui;

import com.insongs.InSongsSettings;
import com.insongs.audio.GamingMode;
import com.insongs.audio.MusicManager;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class LyricsOverlay {
    private LyricsOverlay() {}
    public static void register() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("insongs", "lyrics"), LyricsOverlay::render);
    }
    private static void render(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker tickCounter) {
        Minecraft client = Minecraft.getInstance();
        int width = client.getWindow().getGuiScaledWidth(), height = client.getWindow().getGuiScaledHeight();
        int accent = InSongsSettings.accent();
        if (GamingMode.isEnabled()) {
            String label = "GAMING MODE ON";
            int x = width - client.font.width(label) - 14;
            graphics.fill(x - 6, 8, width - 6, 24, 0xB8000000);
            graphics.fill(x - 6, 8, width - 6, 9, accent);
            graphics.text(client.font, label, x, 12, accent, true);
        }
        if (InSongsSettings.miniPlayer() && MusicManager.currentTrack() != null) {
            String title = MusicManager.currentTitle();
            String label = "♪ " + title + "  " + (MusicManager.isPlaying() ? "▶" : "Ⅱ");
            int boxWidth = Math.min(width - 16, Math.max(150, client.font.width(label) + 18));
            graphics.fill(8, 8, 8 + boxWidth, 35, 0xD9000000);
            graphics.fill(8, 8, 8 + boxWidth, 9, accent);
            graphics.text(client.font, label, 15, 13, 0xFFFFFFFF, true);
            int barX = 15, barY = 27, barWidth = boxWidth - 14;
            graphics.fill(barX, barY, barX + barWidth, barY + 3, 0xFF555555);
            graphics.fill(barX, barY, barX + (int)(barWidth * MusicManager.progress()), barY + 3, accent);
            graphics.text(client.font, time(MusicManager.positionMillis()) + " / " + time(MusicManager.durationMillis())
                    + "   P Pause  B Prev  N Next", 15, 40, 0xFFE5E5E5, false);
        }
        String line = MusicManager.currentLyrics();
        if (line == null || line.isBlank()) return;
        int textWidth = client.font.width(line), x = (width - textWidth) / 2, y = height - 54;
        graphics.fill(x - 12, y - 7, x + textWidth + 12, y + 13, 0xB8000000);
        graphics.fill(x - 12, y - 7, x + textWidth + 12, y - 6, accent);
        graphics.text(client.font, line, x, y - 2, 0xFFFFE6A0, true);
    }
    private static String time(long millis) {
        long seconds = Math.max(0, millis / 1000);
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}