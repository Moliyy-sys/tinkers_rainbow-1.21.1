package org.moliyy.tinkers_rainbow.charm;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;


public final class CharmTraitFilter {
    private static final Set<ResourceLocation> BLOCKED = Set.of(
            id("show_strength"),          // himari_ingot
            id("onsen"),                  // nodoka_ingot
            id("star_source"),            // starcore_ingot
            id("dash_shoot"),             // sumire_ingot
            id("crimson_burst"),          // wakamo_ingot
            id("mint_ice_cream"),         // airi_ingot
            id("honor_and_faith"),        // mine_ingot
            id("edict_of_investigation"), // kisaki_ingot
            id("support_sound_wave"),     // hiyori_ingot
            id("cheesy_burger"),          // izumi_ingot
            id("repair_cart"),            // aoba_ingot
            id("julie_cooking"),          // juri_ingot
            id("big_sister"),             // rio_ingot
            id("cross_divinity"),         // marcoot_ingot
            id("moon_veil"),              // tsukuyo_ingot
            id("tactical_shield")         // kurumi_ingot
    );

    private CharmTraitFilter() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, path);
    }

    public static boolean isBlocked(ResourceLocation id) {
        return id != null && BLOCKED.contains(id);
    }

    public static boolean isBlocked(ModifierEntry entry) {
        return entry != null && isBlocked(entry.getId());
    }

    public static int blockedCount() {
        return BLOCKED.size();
    }
}
