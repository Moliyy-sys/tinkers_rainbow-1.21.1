package org.moliyy.tinkers_rainbow.crate;

import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 反射隔离层：未安装精妙存储时不会加载 SophisticatedBlueSteelCrateBlockEntity 类，
 * 所有对精妙存储版方块实体的访问都经过这里。
 */
public final class SophisticatedSupportedAccess {

    private SophisticatedSupportedAccess() {
    }

    public static boolean isSophisticated(BlockEntity blockEntity) {
        if (!SophisticatedSupport.isLoaded()) {
            return false;
        }
        return blockEntity instanceof SophisticatedBlueSteelCrateBlockEntity;
    }

}
