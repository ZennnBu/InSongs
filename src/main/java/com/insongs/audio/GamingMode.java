package com.insongs.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

/**
 * Gaming Mode keeps Minecraft's game audio on its own level.
 * InSongs MP3 playback uses its own player volume and is not changed here.
 */
public final class GamingMode {
    private static boolean enabled;
    private static double previousMasterVolume = 1.0;
    private static final double GAMING_MASTER_VOLUME = 0.35;

    private GamingMode() {}

    public static synchronized void toggle(Minecraft client) {
        if (client == null) return;
        var master = client.options.getSoundSourceOptionInstance(SoundSource.MASTER);
        if (!enabled) {
            previousMasterVolume = master.get();
            master.set(GAMING_MASTER_VOLUME);
            enabled = true;
        } else {
            master.set(previousMasterVolume);
            enabled = false;
        }
    }

    public static synchronized boolean isEnabled() {
        return enabled;
    }
}
