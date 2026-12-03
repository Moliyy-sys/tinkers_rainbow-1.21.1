package org.moliyy.tinkers_rainbow.crate;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/** 同类加算，不同类乘算。 */
public final class CrateStackUpgrades {

    private CrateStackUpgrades() {
    }

    public static int computeMultiplier(ItemStackHandler upgrades) {
        int basic = 0;
        int advanced = 0;
        int superb = 0;
        for (int i = 0; i < upgrades.getSlots(); i++) {
            ItemStack stack = upgrades.getStackInSlot(i);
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

    public static int computeMultiplierAfterRemoval(ItemStackHandler upgrades, int removedValue) {
        int basic = 0;
        int advanced = 0;
        int superb = 0;
        for (int i = 0; i < upgrades.getSlots(); i++) {
            ItemStack stack = upgrades.getStackInSlot(i);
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
        switch (removedValue) {
            case 2 -> basic -= 2;
            case 4 -> advanced -= 4;
            case 8 -> superb -= 8;
            default -> {
            }
        }
        return normalize(basic) * normalize(advanced) * normalize(superb);
    }

    private static int normalize(int value) {
        return value <= 0 ? 1 : value;
    }
}
