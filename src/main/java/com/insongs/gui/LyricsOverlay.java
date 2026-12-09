package com.insongs.gui;

import com.insongs.audio.MusicManager;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class LyricsOverlay {
    private LyricsOverlay() {}
    public static void register() {
        HudRenderCallback.EVENT.register((graphics, tickCounter) -> {
            String line = MusicManager.currentLyrics();
            if (line == null || line.isBlank()) return;
            Minecraft client = Minecraft.getInstance();
            int width = graphics.guiWidth();
            int y = graphics.guiHeight() - 54;
            int textWidth = client.font.width(line);
            graphics.fill(width / 2 - textWidth / 2 - 12, y - 7,
                    width / 2 + textWidth / 2 + 12, y + 13, 0xB8000000);
            graphics.fill(width / 2 - textWidth / 2 - 12, y - 7,
                    width / 2 + textWidth / 2 + 12, y - 6, 0xFFE8C45D);
            graphics.drawCenteredString(client.font, Component.literal(line), width / 2, y - 2, 0xFFFFE6A0);
        });
    }
}
