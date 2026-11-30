package org.moliyy.tinkers_rainbow.generator;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 燃液发电仓 GUI：无机器槽位，只同步流体/能量/温度/发电量供界面显示。 */
public class FuelGeneratorMenu extends AbstractContainerMenu {

    private final FuelGeneratorBlockEntity blockEntity;
    private final ContainerData data;

    public FuelGeneratorMenu(int containerId, Inventory playerInventory, FuelGeneratorBlockEntity blockEntity) {
        super(GeneratorRegistry.FUEL_GENERATOR_MENU.get(), containerId);
        this.blockEntity = blockEntity;
        this.data = blockEntity.getData();
        this.addDataSlots(this.data);

        // 4 个升级槽：左侧竖排
        for (int i = 0; i < FuelGeneratorBlockEntity.UPGRADE_SLOTS; i++) {
            this.addSlot(new Slot(blockEntity, i, 8, 94 + i * 18));
        }

        // 玩家背包保持标准布局：3 行 x 9 列 + 快捷栏 1 行 x 9 列
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(playerInventory, column + row * 9 + 9, 15 + column * 18, 176 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlot(new Slot(playerInventory, column, 15 + column * 18, 236));
        }
    }

    public FuelGeneratorMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buffer) {
        this(containerId, playerInventory, resolveBlockEntity(playerInventory, buffer));
    }

    private static FuelGeneratorBlockEntity resolveBlockEntity(Inventory playerInventory,
                                                                RegistryFriendlyByteBuf buffer) {
        var pos = buffer.readBlockPos();
        var blockEntity = playerInventory.player.level().getBlockEntity(pos);
        if (blockEntity instanceof FuelGeneratorBlockEntity generator) {
            return generator;
        }
        throw new IllegalStateException("Fuel generator missing at " + pos);
    }

    public FuelGeneratorBlockEntity getBlockEntity() {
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
        int machineSlots = FuelGeneratorBlockEntity.UPGRADE_SLOTS;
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
