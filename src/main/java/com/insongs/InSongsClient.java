package com.insongs;

import com.insongs.audio.GamingMode;
import com.insongs.audio.MusicManager;
import com.insongs.gui.LyricsOverlay;
import com.insongs.gui.MusicScreen;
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
    private KeyMapping openPlayerKey, gamingModeKey, pauseKey, nextKey, previousKey, miniPlayerKey;

    @Override
    public void onInitializeClient() {
        var gameDir = FabricLoader.getInstance().getGameDir();
        MusicManager.initialize(gameDir);
        InSongsSettings.initialize(gameDir);
        LyricsOverlay.register();
        openPlayerKey = register("key.insongs.open_player", InputConstants.KEY_O);
        gamingModeKey = register("key.insongs.gaming_mode", InputConstants.KEY_G);
        pauseKey = register("key.insongs.pause", InputConstants.KEY_P);
        nextKey = register("key.insongs.next", InputConstants.KEY_N);
        previousKey = register("key.insongs.previous", InputConstants.KEY_B);
        miniPlayerKey = register("key.insongs.miniplayer", InputConstants.KEY_M);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openPlayerKey.consumeClick()) if (client.gui.screen() == null) client.gui.setScreen(new MusicScreen());
            while (gamingModeKey.consumeClick()) GamingMode.toggle(client);
            while (pauseKey.consumeClick()) MusicManager.togglePause();
            while (nextKey.consumeClick()) MusicManager.next();
            while (previousKey.consumeClick()) MusicManager.previous();
            while (miniPlayerKey.consumeClick()) InSongsSettings.toggleMiniPlayer();
            MusicManager.tick();
        });
    }
    private KeyMapping register(String translation, int key) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(translation, InputConstants.Type.KEYSYM, key, CATEGORY));
    }
}
