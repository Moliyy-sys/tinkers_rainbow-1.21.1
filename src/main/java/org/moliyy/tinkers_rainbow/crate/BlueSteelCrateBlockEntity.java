package org.moliyy.tinkers_rainbow.crate;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/** 未安装精妙存储时的独立版蓝钢板条箱：156 格库存 + 5 个预留槽位。 */
public class BlueSteelCrateBlockEntity extends BlockEntity implements Container, MenuProvider {

    public static final int ROWS = 12;
    public static final int COLUMNS = 13;
    public static final int SLOT_COUNT = ROWS * COLUMNS;
    public static final int UPGRADE_SLOTS = 5;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            BlueSteelCrateBlockEntity.this.setChanged();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64 * CrateStackUpgrades.computeMultiplier(BlueSteelCrateBlockEntity.this.upgrades);
        }

        @Override
        public int getStackLimit(int slot, ItemStack stack) {
            return getSlotLimit(slot);
        }
    };

    private final ItemStackHandler upgrades = new ItemStackHandler(UPGRADE_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            BlueSteelCrateBlockEntity.this.setChanged();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof CrateStackUpgradeItem;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack current = this.getStackInSlot(slot);
            if (!simulate && !current.isEmpty() && current.getItem() instanceof CrateStackUpgradeItem item) {
                int newLimit = 64 * CrateStackUpgrades.computeMultiplierAfterRemoval(
                        BlueSteelCrateBlockEntity.this.upgrades, item.getMultiplier());
                for (int i = 0; i < SLOT_COUNT; i++) {
                    if (BlueSteelCrateBlockEntity.this.inventory.getStackInSlot(i).getCount() > newLimit) {
                        return ItemStack.EMPTY;
                    }
                }
            }
            return super.extractItem(slot, amount, simulate);
        }
    };

    private boolean packed;

    public BlueSteelCrateBlockEntity(BlockPos pos, BlockState state) {
        this(CrateRegistry.BLUE_STEEL_CRATE_BLOCK_ENTITY.get(), pos, state);
    }

    public BlueSteelCrateBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
                                     BlockPos pos, BlockState state) {
        super((net.minecraft.world.level.block.entity.BlockEntityType<?>) type, pos, state);
    }

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    @Override
    public int getMaxStackSize() {
        return 64 * CrateStackUpgrades.computeMultiplier(this.upgrades);
    }

    /** 取下某个堆叠升级后是否会超出物品数量上限。 */
    public boolean canRemoveUpgrade(int removedValue) {
        int newLimit = 64 * CrateStackUpgrades.computeMultiplierAfterRemoval(this.upgrades, removedValue);
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (this.inventory.getStackInSlot(i).getCount() > newLimit) {
                return false;
            }
        }
        return true;
    }

    public ItemStackHandler getUpgrades() {
        return this.upgrades;
    }

    public boolean isPacked() {
        return this.packed;
    }

    public void setPacked(boolean packed) {
        this.packed = packed;
        this.setChanged();
    }

    public boolean hasStoredItems() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!this.inventory.getStackInSlot(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public ItemStack createPackedItem(BlockState state) {
        ItemStack stack = new ItemStack(CrateRegistry.BLUE_STEEL_CRATE.get());
        CompoundTag tag = new CompoundTag();
        if (this.level != null) {
            tag.put("Inventory", this.inventory.serializeNBT(this.level.registryAccess()));
            tag.put("Upgrades", this.upgrades.serializeNBT(this.level.registryAccess()));
        }
        tag.putBoolean("Packed", true);
        tag.putString("id", "tinkers_rainbow:blue_steel_crate");
        stack.set(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA,
                net.minecraft.world.item.component.CustomData.of(tag));
        return stack;
    }

    public void clearAll() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            this.inventory.setStackInSlot(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < UPGRADE_SLOTS; i++) {
            this.upgrades.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.tinkers_rainbow.blue_steel_crate");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new BlueSteelCrateMenu(containerId, playerInventory, this);
    }

    @Override
    public int getContainerSize() {
        return SLOT_COUNT + UPGRADE_SLOTS;
    }

    @Override
    public boolean isEmpty() {
        return !hasStoredItems();
    }

    @Override
    public ItemStack getItem(int slot) {
        if (slot >= SLOT_COUNT) {
            int upgrade = slot - SLOT_COUNT;
            return upgrade >= 0 && upgrade < UPGRADE_SLOTS ? this.upgrades.getStackInSlot(upgrade) : ItemStack.EMPTY;
        }
        return slot >= 0 ? this.inventory.getStackInSlot(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot >= SLOT_COUNT) {
            int upgrade = slot - SLOT_COUNT;
            return upgrade >= 0 && upgrade < UPGRADE_SLOTS
                    ? this.upgrades.extractItem(upgrade, amount, false) : ItemStack.EMPTY;
        }
        return slot >= 0 ? this.inventory.extractItem(slot, amount, false) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        setItem(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot >= SLOT_COUNT) {
            int upgrade = slot - SLOT_COUNT;
            if (upgrade >= 0 && upgrade < UPGRADE_SLOTS) {
                ItemStack current = this.upgrades.getStackInSlot(upgrade);
                if (stack.isEmpty() && current.getItem() instanceof CrateStackUpgradeItem item
                        && !canRemoveUpgrade(item.getMultiplier())) {
                    return;
                }
                this.upgrades.setStackInSlot(upgrade, stack);
            }
            return;
        }
        if (slot >= 0) {
            this.inventory.setStackInSlot(slot, stack);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot >= 0 && slot < SLOT_COUNT;
    }

    @Override
    public void clearContent() {
        clearAll();
    }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D,
                        worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            this.inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
        if (tag.contains("Upgrades", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            this.upgrades.deserializeNBT(registries, tag.getCompound("Upgrades"));
        }
        this.packed = tag.getBoolean("Packed");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", this.inventory.serializeNBT(registries));
        tag.put("Upgrades", this.upgrades.serializeNBT(registries));
        tag.putBoolean("Packed", this.packed);
    }
}
