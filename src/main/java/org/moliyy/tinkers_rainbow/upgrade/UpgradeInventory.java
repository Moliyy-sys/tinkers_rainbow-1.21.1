package org.moliyy.tinkers_rainbow.upgrade;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/** 4 格升级槽：只接受升级插件（以及 AE2 加速卡）。 */
public class UpgradeInventory extends ItemStackHandler {

    public UpgradeInventory(int size) {
        super(size);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return UpgradeType.fromStack(stack) != null;
    }

    /** 指定类型插了几张。 */
    public int count(UpgradeType type) {
        int count = 0;
        for (int i = 0; i < getSlots(); i++) {
            if (UpgradeType.fromStack(getStackInSlot(i)) == type) {
                count++;
            }
        }
        return count;
    }

    public boolean has(UpgradeType type) {
        return count(type) > 0;
    }
}
