package org.moliyy.tinkers_rainbow.crate;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;

/** 堆叠升级倍率计算：同类加算，不同类乘算。 */
public final class CrateStackUpgrades {

    private CrateStackUpgrades() {
    }

    public static int computeMultiplier(ItemStackHandler upgrades) {
        int basic = 0;
        int advanced = 0;
        int superb = 0;
        for (int i = 0; i < upgrades.getSlots(); i++) {
            ItemStack stack = upgrades.getStackInSlot(i);
            if (stack.getItem() instanceof CrateStackUpgradeItem item) {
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

    public static int computeMultiplier(UpgradeHandler upgrades) {
        int basic = 0;
        int advanced = 0;
        int superb = 0;
        for (var wrapper : upgrades.getSlotWrappers().values()) {
            ItemStack stack = wrapper.getUpgradeStack();
            if (stack.getItem() instanceof CrateStackUpgradeItem item) {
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

    public static int computeMultiplierAfterRemoval(ItemStackHandler upgrades, int removedValue) {
        int basic = 0;
        int advanced = 0;
        int superb = 0;
        for (int i = 0; i < upgrades.getSlots(); i++) {
            ItemStack stack = upgrades.getStackInSlot(i);
            if (stack.getItem() instanceof CrateStackUpgradeItem item) {
                switch (item.getMultiplier()) {
                    case 2 -> basic += 2;
                    case 4 -> advanced += 4;
                    case 8 -> superb += 8;
                    default -> {
                    }
                }
            }
        }
        switch (removedValue) {
            case 2 -> basic -= 2;
            case 4 -> advanced -= 4;
            case 8 -> superb -= 8;
            default -> {
            }
        }
        return normalize(basic) * normalize(advanced) * normalize(superb);
    }

    public static int computeMultiplierAfterRemoval(UpgradeHandler upgrades, int removedValue) {
        int basic = 0;
        int advanced = 0;
        int superb = 0;
        for (var wrapper : upgrades.getSlotWrappers().values()) {
            ItemStack stack = wrapper.getUpgradeStack();
            if (stack.getItem() instanceof CrateStackUpgradeItem item) {
                switch (item.getMultiplier()) {
                    case 2 -> basic += 2;
                    case 4 -> advanced += 4;
                    case 8 -> superb += 8;
                    default -> {
                    }
                }
            }
        }
        switch (removedValue) {
            case 2 -> basic -= 2;
            case 4 -> advanced -= 4;
            case 8 -> superb -= 8;
            default -> {
            }
        }
        return normalize(basic) * normalize(advanced) * normalize(superb);
    }

    /** 从一组物品（例如菜单槽位，客户端已同步）计算倍率。 */
    public static int computeMultiplierFromStacks(Iterable<ItemStack> stacks) {
        int basic = 0;
        int advanced = 0;
        int superb = 0;
        for (ItemStack stack : stacks) {
            if (stack.getItem() instanceof CrateStackUpgradeItem item) {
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

    /** 该精妙存储包装器里是否装有本模组的堆叠升级。 */
    public static boolean hasModdedStackUpgrade(net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper wrapper) {
        if (wrapper == null || wrapper.getUpgradeHandler() == null) {
            return false;
        }
        for (var upgradeWrapper : wrapper.getUpgradeHandler().getSlotWrappers().values()) {
            if (upgradeWrapper.getUpgradeStack().getItem() instanceof CrateStackUpgradeItem) {
                return true;
            }
        }
        return false;
    }

    private static int normalize(int value) {
        return value <= 0 ? 1 : value;
    }
}
