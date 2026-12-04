package org.moliyy.tinkers_rainbow.crate;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;


public class BlueSteelCrateMenu extends AbstractContainerMenu {

    public static final int GRID_X = 29;
    public static final int GRID_Y = 32;
    public static final int UPGRADE_X = 3;
    public static final int UPGRADE_Y = 32;

    private final net.minecraft.world.level.block.entity.BlockEntity blockEntity;
    public BlueSteelCrateMenu(int containerId, Inventory playerInventory, net.minecraft.world.level.block.entity.BlockEntity blockEntity) {
        super(CrateRegistry.BLUE_STEEL_CRATE_MENU.get(), containerId);
        this.blockEntity = blockEntity;

        if (blockEntity instanceof BlueSteelCrateBlockEntity plain) {
            for (int row = 0; row < BlueSteelCrateBlockEntity.ROWS; row++) {
                for (int column = 0; column < BlueSteelCrateBlockEntity.COLUMNS; column++) {
                    int index = column + row * BlueSteelCrateBlockEntity.COLUMNS;
                    this.addSlot(new Slot(plain, index,
                            GRID_X + column * 18, GRID_Y + row * 18) {
                        @Override
                        public int getMaxStackSize() {
                            return plain.getMaxStackSize();
                        }

                        @Override
                        public int getMaxStackSize(@NotNull ItemStack stack) {
                            return plain.getMaxStackSize();
                        }
                    });
                }
            }
            for (int i = 0; i < BlueSteelCrateBlockEntity.UPGRADE_SLOTS; i++) {
                this.addSlot(new Slot(plain, BlueSteelCrateBlockEntity.SLOT_COUNT + i,
                        UPGRADE_X, UPGRADE_Y + i * 18) {
                    @Override
                    public boolean mayPlace(@NotNull ItemStack stack) {
                        return stack.getItem() instanceof StackUpgradeLike;
                    }

                    @Override
                    public boolean mayPickup(@NotNull Player player) {
                        if (this.getItem().getItem() instanceof StackUpgradeLike item
                                && !plain.canRemoveUpgrade(item.getMultiplier())) {
                            int newLimit = 64 * CrateStackUpgrades.computeMultiplierAfterRemoval(
                                    plain.getUpgrades(), item.getMultiplier());
                            if (!player.level().isClientSide) {
                                player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                                        "gui.tinkers_rainbow.stack_upgrade.too_many_items", newLimit), true);
                            }
                            return false;
                        }
                        return true;
                    }

                    @Override
                    public int getMaxStackSize() {
                        return 1;
                    }
                });
            }
        } else if (CrateIntegration.isSophisticated(blockEntity)) {
            CrateIntegration.addMenuSlots(this, blockEntity, this::addSlot);
        }

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(playerInventory, column + row * 9 + 9, 65 + column * 18, 258 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlot(new Slot(playerInventory, column, 65 + column * 18, 316));
        }
    }

    public BlueSteelCrateMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buffer) {
        this(containerId, playerInventory, resolveBlockEntity(playerInventory, buffer));
    }

    private static net.minecraft.world.level.block.entity.BlockEntity resolveBlockEntity(
            Inventory playerInventory, RegistryFriendlyByteBuf buffer) {
        var pos = buffer.readBlockPos();
        var blockEntity = playerInventory.player.level().getBlockEntity(pos);
        if (blockEntity instanceof BlueSteelCrateBlockEntity || CrateIntegration.isSophisticated(blockEntity)) {
            return blockEntity;
        }
        throw new IllegalStateException("Blue steel crate missing at " + pos);
    }

    public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity() {
        return this.blockEntity;
    }

    @SuppressWarnings("ConstantValue")
    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack result = stack.copy();
        int machineSlots = BlueSteelCrateBlockEntity.SLOT_COUNT + BlueSteelCrateBlockEntity.UPGRADE_SLOTS;
        if (index < machineSlots) {
            if (!this.moveItemStackTo(stack, Math.min(machineSlots, this.slots.size()), this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, Math.min(BlueSteelCrateBlockEntity.SLOT_COUNT, this.slots.size()), false)) {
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
