package org.moliyy.tinkers_rainbow.smeltery;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.moliyy.tinkers_rainbow.smeltery.SmelteryUpgradeData;

/** 冶炼炉扩展界面：2×2 四个升级槽 + 玩家背包。 */
public class SmelteryUpgradeMenu extends AbstractContainerMenu {
    private static final int SLOT_SIZE = 18;

    private final SmelteryUpgradeContainer container;
    private final BlockEntity blockEntity;

    public SmelteryUpgradeMenu(int id, Inventory playerInventory, BlockEntity blockEntity) {
        super(SmelteryUpgradeRegistry.SMELTERY_UPGRADE_MENU.get(), id);
        this.blockEntity = blockEntity;
        this.container = new SmelteryUpgradeContainer(blockEntity);

        // 2×2 升级槽
        for (int i = 0; i < SmelteryUpgradeData.SLOTS; i++) {
            int x = 62 + (i % 2) * SLOT_SIZE;
            int y = 18 + (i / 2) * SLOT_SIZE;
            this.addSlot(new Slot(container, i, x, y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return SmelteryUpgradeData.isSpeedUpgrade(stack);
                }
            });
        }

        // 玩家背包（3 行 + 快捷栏）
        int invY = 84;
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(playerInventory, column + row * 9 + 9,
                        8 + column * SLOT_SIZE, invY + row * SLOT_SIZE));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlot(new Slot(playerInventory, column, 8 + column * SLOT_SIZE, invY + 58));
        }
    }

    public static SmelteryUpgradeMenu fromNetwork(int id, Inventory playerInventory, RegistryFriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        BlockEntity blockEntity = playerInventory.player.level().getBlockEntity(pos);
        return new SmelteryUpgradeMenu(id, playerInventory, blockEntity);
    }

    public BlockEntity blockEntity() {
        return blockEntity;
    }

    @Override
    public boolean stillValid(Player player) {
        if (blockEntity == null || blockEntity.isRemoved()) {
            return false;
        }
        return player.distanceToSqr(blockEntity.getBlockPos().getX() + 0.5D,
                blockEntity.getBlockPos().getY() + 0.5D,
                blockEntity.getBlockPos().getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack result = stack.copy();
        int machineSlots = SmelteryUpgradeData.SLOTS;
        if (index < machineSlots) {
            if (!this.moveItemStackTo(stack, machineSlots, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!SmelteryUpgradeData.isSpeedUpgrade(stack)
                || !this.moveItemStackTo(stack, 0, machineSlots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == result.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return result;
    }
}
