package org.moliyy.tinkers_rainbow.crate;

import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import net.p3pp3rf1y.sophisticatedcore.common.gui.SlotSuppliedHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeItem;
import org.jetbrains.annotations.NotNull;

public final class SophisticatedMenuSlots {

    private SophisticatedMenuSlots() {
    }

    public static java.util.List<Slot> createSlots(BlockEntity blockEntity) {
        java.util.List<Slot> slotsList = new java.util.ArrayList<>();
        if (!(blockEntity instanceof SophisticatedBlueSteelCrateBlockEntity crate)) {
            return slotsList;
        }
        var wrapper = crate.storageWrapper();
        if (wrapper == null) {
            return slotsList;
        }
        var inventory = wrapper.getInventoryHandler();
        int slots = Math.min(BlueSteelCrateBlockEntity.SLOT_COUNT, inventory.getSlots());
        for (int row = 0; row < BlueSteelCrateBlockEntity.ROWS; row++) {
            for (int column = 0; column < BlueSteelCrateBlockEntity.COLUMNS; column++) {
                int index = column + row * BlueSteelCrateBlockEntity.COLUMNS;
                if (index >= slots) {
                    break;
                }
                slotsList.add(new SlotSuppliedHandler(() -> crate.storageWrapper().getInventoryHandler(),
                        index, BlueSteelCrateMenu.GRID_X + column * 18,
                        BlueSteelCrateMenu.GRID_Y + row * 18) {
                    @Override
                    public int getMaxStackSize() {
                        return this.getItemHandler().getSlotLimit(this.getSlotIndex());
                    }
                });
            }
        }

        for (int i = 0; i < BlueSteelCrateBlockEntity.UPGRADE_SLOTS; i++) {
            slotsList.add(new SlotSuppliedHandler(() -> crate.storageWrapper().getUpgradeHandler(),
                    i, BlueSteelCrateMenu.UPGRADE_X, BlueSteelCrateMenu.UPGRADE_Y + i * 18) {
                @Override
                public boolean mayPlace(@NotNull ItemStack stack) {
                    return stack.getItem() instanceof IUpgradeItem<?>
                            && this.getItemHandler().isItemValid(this.getSlotIndex(), stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        return slotsList;
    }
}
