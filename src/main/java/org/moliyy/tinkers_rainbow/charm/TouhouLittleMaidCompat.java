package org.moliyy.tinkers_rainbow.charm;

import net.neoforged.fml.ModList;

public final class TouhouLittleMaidCompat {
    public static void register() {
        if (!ModList.get().isLoaded("touhou_little_maid")) {
            return;
        }
        try {
            Class.forName("org.moliyy.tinkers_rainbow.charm.TouhouLittleMaidEvents", true,
                            TouhouLittleMaidCompat.class.getClassLoader())
                    .getMethod("register")
                    .invoke(null);
        } catch (Throwable error) {
            org.moliyy.tinkers_rainbow.TinkersRainbow.LOGGER.warn(
                    "Touhou Little Maid API unavailable; maid charm integration disabled", error);
        }
    }
}

