package org.moliyy.tinkers_rainbow.smeltery;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** 4 个升级槽的容器视图，直接读写方块实体上的 {@link SmelteryUpgradeData}。 */
public class SmelteryUpgradeContainer implements Container {
    private final BlockEntity blockEntity;
    private final SmelteryUpgradeData data;

    public SmelteryUpgradeContainer(BlockEntity blockEntity) {
        this.blockEntity = blockEntity;
        this.data = SmelteryUpgrades.get(blockEntity);
    }

    public BlockEntity blockEntity() {
        return blockEntity;
    }

    @Override
    public int getContainerSize() {
        return SmelteryUpgradeData.SLOTS;
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < getContainerSize(); i++) {
            if (!getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return data.getStack(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = data.getStack(slot);
        if (stack.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack split = stack.split(amount);
        if (stack.isEmpty()) {
            data.setStack(slot, ItemStack.EMPTY);
        }
        setChanged();
        return split;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = data.getStack(slot);
        data.setStack(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        data.setStack(slot, stack);
        setChanged();
    }

    @Override
    public void setChanged() {
        blockEntity.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return !blockEntity.isRemoved();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return SmelteryUpgradeData.isSpeedUpgrade(stack);
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < getContainerSize(); i++) {
            data.setStack(i, ItemStack.EMPTY);
        }
        setChanged();
    }
}
