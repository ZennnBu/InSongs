package com.insongs;

import com.insongs.audio.MusicManager;
import com.insongs.gui.LyricsOverlay;
import com.insongs.gui.MusicScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class InSongsClient implements ClientModInitializer {
    private KeyMapping openPlayerKey;

    @Override
    public void onInitializeClient() {
        MusicManager.initialize();
        LyricsOverlay.register();
        openPlayerKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.insongs.open_player", GLFW.GLFW_KEY_O, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openPlayerKey.consumeClick()) {
                if (client.screen == null) client.setScreen(new MusicScreen());
            }
            MusicManager.tick();
        });
    }
}
