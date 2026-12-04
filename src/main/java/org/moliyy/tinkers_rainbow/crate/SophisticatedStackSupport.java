package org.moliyy.tinkers_rainbow.crate;

import net.minecraft.world.item.ItemStack;

import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;


public final class SophisticatedStackSupport {

    private SophisticatedStackSupport() {
    }

    public static int computeMultiplier(UpgradeHandler upgrades) {
        int basic = 0;
        int advanced = 0;
        int superb = 0;
        for (var wrapper : upgrades.getSlotWrappers().values()) {
            ItemStack stack = wrapper.getUpgradeStack();
            if (stack.getItem() instanceof StackUpgradeLike item) {
                switch (item.getMultiplier()) {
                    case 2 -> basic += 2;
                    case 4 -> advanced += 4;
                    case 8 -> superb += 8;
                    default -> {
                    }
                }
            }
        }
        return normalize(basic) * normalize(advanced) * normalize(superb);
    }

    /** 各升级倍率的乘积（与精妙原生算法一致）。 */
    public static int computeNativeProduct(UpgradeHandler upgrades) {
        int product = 1;
        for (var wrapper : upgrades.getSlotWrappers().values()) {
            if (wrapper.getUpgradeStack().getItem() instanceof StackUpgradeLike item) {
                product *= item.getMultiplier();
            }
        }
        return product;
    }

    @SuppressWarnings("ConstantConditions")
    public static boolean hasModdedStackUpgrade(IStorageWrapper wrapper) {
        if (wrapper == null || wrapper.getUpgradeHandler() == null) {
            return false;
        }
        for (var upgradeWrapper : wrapper.getUpgradeHandler().getSlotWrappers().values()) {
            if (upgradeWrapper.getUpgradeStack().getItem() instanceof StackUpgradeLike) {
                return true;
            }
        }
        return false;
    }

    private static int normalize(int value) {
        return value <= 0 ? 1 : value;
    }
}
