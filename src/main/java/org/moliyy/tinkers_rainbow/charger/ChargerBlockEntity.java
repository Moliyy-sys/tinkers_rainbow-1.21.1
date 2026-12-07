package org.moliyy.tinkers_rainbow.charger;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.ItemStackHandler;

import org.jetbrains.annotations.NotNull;
import org.moliyy.tinkers_rainbow.Config;
import org.moliyy.tinkers_rainbow.flux.FluxEnergy;

/**
 * 充能器：内部缓存 FE，每 tick 把电量充进槽位里带 FE 存储的物品
 * （蓝钢电容、通了通量注入的匠魂工具等）。
 * <p>
 * 与燃液发电仓一样支持六面独立配置（输入 / 输出 / 双向 / 关闭）以及
 * 「主动输出」「主动输入」两个开关：主动输出会把缓存推向相邻机器，
 * 主动输入会从相邻机器抽电。
 */
public class ChargerBlockEntity extends BlockEntity implements MenuProvider, Container {
    public static final int SLOT_ITEM = 0;
    public static final int SLOT_COUNT = 1;

    public static final int DATA_ENERGY = 0;
    public static final int DATA_ITEM_ENERGY = 1;
    public static final int DATA_ITEM_MAX = 2;
    public static final int DATA_RATE = 3;
    public static final int DATA_SIDE_MODES = 4;
    public static final int DATA_AUTO_PUSH = 5;
    public static final int DATA_AUTO_PULL = 6;
    public static final int DATA_COUNT = 7;

    /** 单个面的能量模式 */
    public enum SideMode {
        NONE, INPUT, OUTPUT, BOTH;

        public boolean allowsInput() {
            return this == INPUT || this == BOTH;
        }

        public boolean allowsOutput() {
            return this == OUTPUT || this == BOTH;
        }

        public SideMode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public static SideMode byIndex(int index) {
            SideMode[] values = values();
            return index >= 0 && index < values.length ? values[index] : BOTH;
        }
    }

    private int energy;
    private boolean autoPush;
    private boolean autoPull;
    private final SideMode[] sideModes = {SideMode.BOTH, SideMode.BOTH, SideMode.BOTH,
            SideMode.BOTH, SideMode.BOTH, SideMode.BOTH};

    /** 充能槽：只接受带 FE 存储的物品 */
    private final ItemStackHandler item = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            ChargerBlockEntity.this.setChanged();
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return FluxEnergy.hasEnergyStorage(stack);
        }
    };

    /** 客户端收到的同步值（ContainerData.set 写入，get 读取）。 */
    private final int[] syncedData = new int[DATA_COUNT];

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (level != null && level.isClientSide) {
                return index >= 0 && index < DATA_COUNT ? syncedData[index] : 0;
            }
            return switch (index) {
                case DATA_ENERGY -> energy;
                case DATA_ITEM_ENERGY -> getItemEnergy();
                case DATA_ITEM_MAX -> getItemMaxEnergy();
                case DATA_RATE -> getChargeRate();
                case DATA_SIDE_MODES -> packedSideModes();
                case DATA_AUTO_PUSH -> autoPush ? 1 : 0;
                case DATA_AUTO_PULL -> autoPull ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index >= 0 && index < DATA_COUNT) {
                syncedData[index] = value;
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public ChargerBlockEntity(BlockPos pos, BlockState state) {
        super(ChargerRegistry.CHARGER_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChargerBlockEntity charger) {
        charger.tick();
    }

    private void tick() {
        if (level == null || level.isClientSide) {
            return;
        }
        if (autoPull) {
            pullEnergy();
        }
        chargeItem();
        if (autoPush) {
            pushEnergy();
        }
    }

    /** 把缓存充进槽位物品。 */
    private void chargeItem() {
        if (energy <= 0) {
            return;
        }
        ItemStack stack = item.getStackInSlot(SLOT_ITEM);
        if (stack.isEmpty()) {
            return;
        }
        IEnergyStorage storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (storage == null) {
            return;
        }
        int offered = Math.min(energy, getChargeRate());
        int accepted = storage.receiveEnergy(offered, true);
        if (accepted <= 0) {
            return;
        }
        int transferred = storage.receiveEnergy(accepted, false);
        if (transferred <= 0) {
            return;
        }
        energy -= transferred;
        setChanged();
        sendBlockUpdate();
    }

    private void sendBlockUpdate() {
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // ------------------------------------------------------------------
    // 六面配置 / 主动输出 / 主动输入
    // ------------------------------------------------------------------

    public SideMode getSideMode(@Nullable Direction direction) {
        return direction == null ? SideMode.BOTH : sideModes[direction.ordinal()];
    }

    public void cycleSideMode(@Nullable Direction direction) {
        if (direction == null) {
            return;
        }
        sideModes[direction.ordinal()] = sideModes[direction.ordinal()].next();
        setChanged();
        sendBlockUpdate();
    }

    public boolean allowsInput(@Nullable Direction direction) {
        return getSideMode(direction).allowsInput();
    }

    public boolean allowsOutput(@Nullable Direction direction) {
        return getSideMode(direction).allowsOutput();
    }

    private int packedSideModes() {
        int packed = 0;
        for (int i = 0; i < sideModes.length; i++) {
            packed |= (sideModes[i].ordinal() & 0x3) << (i * 2);
        }
        return packed;
    }

    public boolean isAutoPush() {
        return autoPush;
    }

    public boolean isAutoPull() {
        return autoPull;
    }

    public void toggleAutoPush() {
        autoPush = !autoPush;
        setChanged();
        sendBlockUpdate();
    }

    public void toggleAutoPull() {
        autoPull = !autoPull;
        setChanged();
        sendBlockUpdate();
    }

    /** 把缓存里的 FE 推向允许输出的面。 */
    public void pushEnergy() {
        if (level == null || level.isClientSide || energy <= 0) {
            return;
        }
        boolean changed = false;
        for (Direction direction : Direction.values()) {
            if (energy <= 0) {
                break;
            }
            if (!allowsOutput(direction)) {
                continue;
            }
            IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK,
                    worldPosition.relative(direction), direction.getOpposite());
            if (target == null) {
                continue;
            }
            int offered = Math.min(energy, getChargeRate());
            int accepted = target.receiveEnergy(offered, true);
            if (accepted <= 0) {
                continue;
            }
            accepted = target.receiveEnergy(accepted, false);
            if (accepted > 0) {
                energy -= accepted;
                changed = true;
            }
        }
        if (changed) {
            setChanged();
            sendBlockUpdate();
        }
    }

    /** 从允许输入的面抽电进缓存。 */
    public void pullEnergy() {
        if (level == null || level.isClientSide) {
            return;
        }
        int capacity = getCapacity();
        boolean changed = false;
        for (Direction direction : Direction.values()) {
            int room = capacity - energy;
            if (room <= 0) {
                break;
            }
            if (!allowsInput(direction)) {
                continue;
            }
            IEnergyStorage source = level.getCapability(Capabilities.EnergyStorage.BLOCK,
                    worldPosition.relative(direction), direction.getOpposite());
            if (source == null || !source.canExtract()) {
                continue;
            }
            int want = Math.min(room, getChargeRate());
            int drained = source.extractEnergy(want, true);
            if (drained <= 0) {
                continue;
            }
            drained = source.extractEnergy(drained, false);
            if (drained > 0) {
                energy = (int) Math.min((long) energy + drained, capacity);
                changed = true;
            }
        }
        if (changed) {
            setChanged();
            sendBlockUpdate();
        }
    }

    public int getCapacity() {
        return Math.max(1, Config.COMMON.chargerCapacity.get());
    }

    public int getChargeRate() {
        return Math.max(1, Config.COMMON.chargerFePerTick.get());
    }

    public int getEnergy() {
        return energy;
    }

    public int getItemEnergy() {
        ItemStack stack = item.getStackInSlot(SLOT_ITEM);
        IEnergyStorage storage = stack.isEmpty() ? null : stack.getCapability(Capabilities.EnergyStorage.ITEM);
        return storage == null ? 0 : storage.getEnergyStored();
    }

    public int getItemMaxEnergy() {
        ItemStack stack = item.getStackInSlot(SLOT_ITEM);
        IEnergyStorage storage = stack.isEmpty() ? null : stack.getCapability(Capabilities.EnergyStorage.ITEM);
        return storage == null ? 0 : storage.getMaxEnergyStored();
    }

    public ContainerData getData() {
        return data;
    }

    public ItemStackHandler getItems() {
        return item;
    }

    /**
     * 按面提供的能量能力：输入面才允许收到能量，输出面才允许抽出能量。
     * {@code side == null} 表示不限面（内部/管道查询）。
     */
    public IEnergyStorage getEnergyStorage(@Nullable Direction side) {
        final boolean allowReceive = allowsInput(side);
        final boolean allowExtract = allowsOutput(side);
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int toReceive, boolean simulate) {
                if (!allowReceive) {
                    return 0;
                }
                int accepted = Math.min(toReceive, getCapacity() - energy);
                if (accepted <= 0) {
                    return 0;
                }
                if (!simulate) {
                    energy += accepted;
                    setChanged();
                    sendBlockUpdate();
                }
                return accepted;
            }

            @Override
            public int extractEnergy(int toExtract, boolean simulate) {
                if (!allowExtract) {
                    return 0;
                }
                int extracted = Math.min(toExtract, energy);
                if (extracted <= 0) {
                    return 0;
                }
                if (!simulate) {
                    energy -= extracted;
                    setChanged();
                    sendBlockUpdate();
                }
                return extracted;
            }

            @Override
            public int getEnergyStored() {
                return energy;
            }

            @Override
            public int getMaxEnergyStored() {
                return getCapacity();
            }

            @Override
            public boolean canExtract() {
                return allowExtract;
            }

            @Override
            public boolean canReceive() {
                return allowReceive;
            }
        };
    }

    public void dropContents() {
        if (level != null && !level.isClientSide) {
            ItemStack stack = item.getStackInSlot(SLOT_ITEM);
            if (!stack.isEmpty()) {
                net.minecraft.world.level.block.Block.popResource(level, worldPosition, stack);
            }
            item.setStackInSlot(SLOT_ITEM, ItemStack.EMPTY);
        }
        setChanged();
    }

    // ------------------------------------------------------------------
    // Container（给 GUI 槽位用）
    // ------------------------------------------------------------------

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        return item.getStackInSlot(SLOT_ITEM).isEmpty();
    }

    @Override
    public @NotNull ItemStack getItem(int slot) {
        return slot == SLOT_ITEM ? item.getStackInSlot(SLOT_ITEM) : ItemStack.EMPTY;
    }

    @Override
    public @NotNull ItemStack removeItem(int slot, int amount) {
        return slot == SLOT_ITEM ? item.extractItem(SLOT_ITEM, amount, false) : ItemStack.EMPTY;
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        setItem(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        if (slot == SLOT_ITEM) {
            item.setStackInSlot(SLOT_ITEM, stack);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        return item.isItemValid(slot, stack);
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D,
                        worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {
        item.setStackInSlot(SLOT_ITEM, ItemStack.EMPTY);
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.tinkers_rainbow.charger");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, @NotNull Inventory playerInventory, @NotNull Player player) {
        return new ChargerMenu(containerId, playerInventory, this);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy);
        tag.put("Item", item.serializeNBT(registries));
        tag.putBoolean("AutoPush", autoPush);
        tag.putBoolean("AutoPull", autoPull);
        byte[] modes = new byte[sideModes.length];
        for (int i = 0; i < sideModes.length; i++) {
            modes[i] = (byte) sideModes[i].ordinal();
        }
        tag.putByteArray("SideModes", modes);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        energy = Math.max(0, tag.getInt("Energy"));
        if (tag.contains("Item", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            item.deserializeNBT(registries, tag.getCompound("Item"));
        }
        autoPush = tag.getBoolean("AutoPush");
        autoPull = tag.getBoolean("AutoPull");
        if (tag.contains("SideModes")) {
            byte[] modes = tag.getByteArray("SideModes");
            for (int i = 0; i < sideModes.length && i < modes.length; i++) {
                sideModes[i] = SideMode.byIndex(modes[i]);
            }
        }
    }
}
