package com.insongs;

import com.insongs.audio.MusicManager;
import com.insongs.gui.LyricsOverlay;
import com.insongs.gui.MusicScreen;
import com.insongs.audio.GamingMode;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class InSongsClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("insongs", "controls"));
    private KeyMapping openPlayerKey;
    private KeyMapping gamingModeKey;

    @Override
    public void onInitializeClient() {
        MusicManager.initialize(FabricLoader.getInstance().getGameDir());
        LyricsOverlay.register();
        openPlayerKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.insongs.open_player",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_O,
                CATEGORY
        ));
        gamingModeKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.insongs.gaming_mode",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_G,
                CATEGORY
        ));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openPlayerKey.consumeClick()) {
                if (client.gui.screen() == null) {
                    client.gui.setScreen(new MusicScreen());
                }
            }
            while (gamingModeKey.consumeClick()) {
                GamingMode.toggle(client);
            }
            MusicManager.tick();
        });
    }
}
