package org.moliyy.tinkers_rainbow.crate;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;


public final class CrateConverter {

    private CrateConverter() {
    }


    public static ItemStack createDrop(Level level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) instanceof BlueSteelCrateBlockEntity crate) {
            ItemStack drop = crate.createPackedItem(state);
            crate.clearAll();
            return drop;
        }
        ItemStack sophisticated = CrateIntegration.createDrop(level.getBlockEntity(pos), state);
        if (sophisticated != null) {
            CrateIntegration.clearAll(level.getBlockEntity(pos));
            return sophisticated;
        }
        return null;
    }

    public static void clear(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BlueSteelCrateBlockEntity crate) {
            crate.clearAll();
        } else {
            CrateIntegration.clearAll(level.getBlockEntity(pos));
        }
    }
}
