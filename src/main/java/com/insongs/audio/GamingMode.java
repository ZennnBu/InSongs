package com.insongs.audio;

import com.insongs.InSongsSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

public final class GamingMode {
    private static boolean enabled;
    private static double previousMasterVolume = 1.0;
    private GamingMode() {}
    public static synchronized void toggle(Minecraft client) {
        if (client == null) return;
        var master = client.options.getSoundSourceOptionInstance(SoundSource.MASTER);
        if (!enabled) {
            previousMasterVolume = master.get();
            master.set(InSongsSettings.gamingVolume());
            enabled = true;
        } else {
            master.set(previousMasterVolume);
            enabled = false;
        }
    }
    public static synchronized void adjustVolume(Minecraft client, double amount) {
        InSongsSettings.setGamingVolume(InSongsSettings.gamingVolume() + amount);
        if (enabled && client != null)
            client.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(InSongsSettings.gamingVolume());
    }
    public static synchronized boolean isEnabled() { return enabled; }
}