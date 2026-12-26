package org.moliyy.tinkers_rainbow.dimension;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;

/**
 * Vanilla's noise generator hard-codes lava below y=-54. Since this dimension
 * uses TConstruct blood in place of lava, replace it as newly generated chunks
 * enter the world.
 */
public final class RainbowDimensionEvents {
    private static final ResourceLocation EARTH_SLIME_FLUID =
            ResourceLocation.fromNamespaceAndPath("tconstruct", "earth_slime_fluid");
    private static final ResourceLocation BLOOD_FLUID =
            ResourceLocation.fromNamespaceAndPath("tconstruct", "blood_fluid");
    private static final ResourceLocation BLAZING_BLOOD_FLUID =
            ResourceLocation.fromNamespaceAndPath("tconstruct", "blazing_blood_fluid");

    private RainbowDimensionEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(RainbowDimensionEvents::onChunkLoad);
    }

    private static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !level.dimension().equals(RainbowDimensions.SCORCHED_DIMENSION)) {
            return;
        }

        BlockState earthSlime = fluidState(EARTH_SLIME_FLUID);
        BlockState blood = fluidState(BLOOD_FLUID);
        if (blood.is(Blocks.AIR)) {
            blood = fluidState(BLAZING_BLOOD_FLUID);
        }
        if (earthSlime.is(Blocks.AIR) && blood.is(Blocks.AIR)) {
            return;
        }

        ChunkAccess chunk = event.getChunk();
        for (int index = 0; index < chunk.getSectionsCount(); index++) {
            LevelChunkSection section = chunk.getSection(index);
            boolean hasWater = !earthSlime.is(Blocks.AIR)
                    && section.maybeHas(state -> state.is(Blocks.WATER));
            boolean hasLava = !blood.is(Blocks.AIR)
                    && section.maybeHas(state -> state.is(Blocks.LAVA));
            if (!hasWater && !hasLava) {
                continue;
            }
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        BlockState state = section.getBlockState(x, y, z);
                        if (hasWater && state.is(Blocks.WATER)) {
                            section.setBlockState(x, y, z, earthSlime, false);
                        } else if (hasLava && state.is(Blocks.LAVA)) {
                            section.setBlockState(x, y, z, blood, false);
                        }
                    }
                }
            }
        }
        chunk.setUnsaved(true);
    }

    private static BlockState fluidState(ResourceLocation id) {
        Block block = BuiltInRegistries.BLOCK.get(id);
        return block.defaultBlockState();
    }
}
