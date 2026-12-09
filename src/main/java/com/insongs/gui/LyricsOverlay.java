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
            String label = "♪ " + MusicManager.currentTitle() + "  " + (MusicManager.isPlaying() ? "▶" : "Ⅱ");
            graphics.fill(8, 8, Math.min(width - 8, client.font.width(label) + 24), 29, 0xC9000000);
            graphics.fill(8, 8, Math.min(width - 8, client.font.width(label) + 24), 9, accent);
            graphics.text(client.font, label, 16, 15, 0xFFFFFFFF, true);
        }
        String line = MusicManager.currentLyrics();
        if (line == null || line.isBlank()) return;
        int textWidth = client.font.width(line), x = (width - textWidth) / 2, y = height - 54;
        graphics.fill(x - 12, y - 7, x + textWidth + 12, y + 13, 0xB8000000);
        graphics.fill(x - 12, y - 7, x + textWidth + 12, y - 6, accent);
        graphics.text(client.font, line, x, y - 2, 0xFFFFE6A0, true);
    }
}
