package org.moliyy.tinkers_rainbow.dimension;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.moliyy.tinkers_rainbow.TinkersRainbow;

public final class RainbowDimensions {
    public static final ResourceKey<Level> SCORCHED_DIMENSION =
            ResourceKey.create(Registries.DIMENSION,
                    ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "scorched_world"));
    public static final ResourceKey<Level> SLIME_DIMENSION = SCORCHED_DIMENSION;

    private RainbowDimensions() {
    }
}
