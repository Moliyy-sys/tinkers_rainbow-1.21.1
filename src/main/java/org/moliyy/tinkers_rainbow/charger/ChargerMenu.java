package org.moliyy.tinkers_rainbow.charger;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 充能器 GUI：1 个充能槽 + 能量数据同步。
 * 布局参考燃液发电仓：上方显示数值与能量罐，下方是玩家背包。
 */
public class ChargerMenu extends AbstractContainerMenu {

    private final ChargerBlockEntity blockEntity;
    private final ContainerData data;

    public ChargerMenu(int containerId, Inventory playerInventory, ChargerBlockEntity blockEntity) {
        super(ChargerRegistry.CHARGER_MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.data = blockEntity.getData();
        this.addDataSlots(this.data);

        // 充能槽（与 GUI 贴图上的槽框对齐：贴图槽框 8,66，物品画在 9,67）
        this.addSlot(new Slot(blockEntity, ChargerBlockEntity.SLOT_ITEM, 9, 67));

        // 玩家背包：3 行 x 9 列 + 快捷栏
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(playerInventory, column + row * 9 + 9, 15 + column * 18, 176 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlot(new Slot(playerInventory, column, 15 + column * 18, 236));
        }
    }

    public ChargerMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buffer) {
        this(containerId, playerInventory, resolveBlockEntity(playerInventory, buffer));
    }

    private static ChargerBlockEntity resolveBlockEntity(Inventory playerInventory,
                                                         RegistryFriendlyByteBuf buffer) {
        var pos = buffer.readBlockPos();
        var blockEntity = playerInventory.player.level().getBlockEntity(pos);
        if (blockEntity instanceof ChargerBlockEntity charger) {
            return charger;
        }
        throw new IllegalStateException("Charger missing at " + pos);
    }

    public ChargerBlockEntity getBlockEntity() {
        return blockEntity;
    }

    public int getMenuData(int index) {
        return this.data.get(index);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack result = stack.copy();
        int machineSlots = ChargerBlockEntity.SLOT_COUNT;
        if (index < machineSlots) {
            if (!this.moveItemStackTo(stack, machineSlots, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, machineSlots, false)) {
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

    @Override
    public boolean stillValid(Player player) {
        return player.canInteractWithBlock(blockEntity.getBlockPos(), 4.0D);
    }
}
