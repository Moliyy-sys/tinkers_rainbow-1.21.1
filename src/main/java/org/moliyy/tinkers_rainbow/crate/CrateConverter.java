package org.moliyy.tinkers_rainbow.crate;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** 普通蓝钢板条箱 -> 精妙蓝钢板条箱的转换，以及两种箱子的掉落/清空工具。 */
public final class CrateConverter {

    private CrateConverter() {
    }

    /** 方块被挖掘时生成的掉落物（携带内容物 NBT）。 */
    public static ItemStack createDrop(Level level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) instanceof BlueSteelCrateBlockEntity crate) {
            ItemStack drop = crate.createPackedItem(state);
            crate.clearAll();
            return drop;
        }
        if (SophisticatedSupport.isLoaded()
                && level.getBlockEntity(pos) instanceof SophisticatedBlueSteelCrateBlockEntity crate) {
            ItemStack drop = crate.createPackedItem(state);
            crate.clearAll();
            return drop;
        }
        return null;
    }

    public static void clear(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BlueSteelCrateBlockEntity crate) {
            crate.clearAll();
        } else if (SophisticatedSupport.isLoaded()
                && level.getBlockEntity(pos) instanceof SophisticatedBlueSteelCrateBlockEntity crate) {
            crate.clearAll();
        }
    }
}
