package org.moliyy.tinkers_rainbow.crate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.block.SophisticatedOpenersCounter;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;

/** 蓝钢板条箱：原生接入精妙存储的 StorageBlockEntity，全部精妙存储升级由精妙存储本体处理。 */
public class SophisticatedBlueSteelCrateBlockEntity extends StorageBlockEntity implements MenuProvider {

    public static final int ROWS = 12;
    public static final int COLUMNS = 13;
    public static final int SLOT_COUNT = ROWS * COLUMNS;
    public static final int UPGRADE_SLOTS = 5;

    private final SophisticatedOpenersCounter openersCounter = new SophisticatedOpenersCounter() {
        @Override
        protected void onOpen(Level level, BlockPos pos, BlockState state) {
        }

        @Override
        protected void onClose(Level level, BlockPos pos, BlockState state) {
        }

        @Override
        protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int previous, int current) {
        }

        @Override
        protected boolean isOwnContainer(Player player) {
            return player.containerMenu instanceof BlueSteelCrateMenu menu
                    && menu.getBlockEntity() == SophisticatedBlueSteelCrateBlockEntity.this;
        }
    };

    private boolean packed;

    public SophisticatedBlueSteelCrateBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state, (net.minecraft.world.level.block.entity.BlockEntityType<? extends StorageBlockEntity>)
                (net.minecraft.world.level.block.entity.BlockEntityType<?>) CrateRegistry.SOPHISTICATED_CRATE_BLOCK_ENTITY.get());
    }

    @Override
    protected String getStorageType() {
        return "blue_steel_crate";
    }

    @Override
    public SophisticatedOpenersCounter getOpenersCounter() {
        return this.openersCounter;
    }


    public IStorageWrapper storageWrapper() {
        return this.getStorageWrapper();
    }

    public boolean hasStoredItems() {
        IStorageWrapper wrapper = this.getStorageWrapper();
        if (wrapper == null || wrapper.getInventoryHandler() == null) {
            return false;
        }
        var inventory = wrapper.getInventoryHandler();
        for (int i = 0; i < inventory.getSlots(); i++) {
            if (!inventory.getStackInSlot(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public boolean isPacked() {
        return this.packed;
    }

    public void setPacked(boolean packed) {
        this.packed = packed;
        this.setChanged();
    }

    /** 生成一个带有当前精妙存储内容 NBT 的箱子物品。 */
    public ItemStack createPackedItem(BlockState state) {
        ItemStack stack = new ItemStack(CrateRegistry.BLUE_STEEL_CRATE.get());
        CompoundTag tag = new CompoundTag();
        if (this.level != null) {
            this.saveAdditional(tag, this.level.registryAccess());
        }
        tag.putBoolean("Packed", true);
        tag.putString("id", "tinkers_rainbow:sophisticated_blue_steel_crate");
        stack.set(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA,
                net.minecraft.world.item.component.CustomData.of(tag));
        return stack;
    }

    public void clearAll() {
        this.clearContent();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.tinkers_rainbow.blue_steel_crate");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new BlueSteelCrateMenu(containerId, playerInventory, this);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.packed = tag.getBoolean("Packed");
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Packed", this.packed);
    }
}
