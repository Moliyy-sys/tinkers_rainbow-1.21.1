package org.moliyy.tinkers_rainbow.generator;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import slimeknights.tconstruct.library.recipe.fuel.MeltingFuel;
import slimeknights.tconstruct.library.recipe.fuel.MeltingFuelLookup;

import org.moliyy.tinkers_rainbow.Config;
import org.moliyy.tinkers_rainbow.upgrade.UpgradeInventory;
import org.moliyy.tinkers_rainbow.upgrade.UpgradeType;

/**
 * 燃液发电仓：输入匠魂燃料（{@code tconstruct:melting_fuel} 注册的流体），按配置公式把燃料转换成能量。
 *
 * <p>容量：流体 2,147,483,647 mB（int 上限），能量 2,147,483,647 RF。</p>
 */
public class FuelGeneratorBlockEntity extends BlockEntity implements MenuProvider, Container {

    public static final int FLUID_CAPACITY = Integer.MAX_VALUE;
    public static final int ENERGY_CAPACITY = Integer.MAX_VALUE;

    public static final int DATA_FLUID = 0;
    public static final int DATA_ENERGY = 1;
    public static final int DATA_TEMPERATURE = 2;
    public static final int DATA_GENERATED = 3;
    /** 6 个面的配置（每个面 2 bit，打包在一个 int 里）。 */
    public static final int DATA_SIDE_MODES = 4;
    public static final int DATA_AUTO_PUSH = 5;
    public static final int DATA_AUTO_PULL = 6;
    public static final int DATA_COUNT = 7;

    /** 单个面的工作模式。 */
    public enum SideMode {
        NONE, FLUID_IN, ENERGY_OUT, BOTH;

        public boolean allowsFluid() {
            return this == FLUID_IN || this == BOTH;
        }

        public boolean allowsEnergy() {
            return this == ENERGY_OUT || this == BOTH;
        }

        public SideMode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public static SideMode byIndex(int index) {
            SideMode[] values = values();
            return index >= 0 && index < values.length ? values[index] : BOTH;
        }
    }

    private FluidStack fluid = FluidStack.EMPTY;
    private int energy;
    private int temperature;
    private int lastGenerated;
    /** 小数燃料累积：速度升级会让每 tick 消耗出现小数（如 1.2 mB/tick）。 */
    private double fuelFraction;
    /** 主动输出（持续把能量推给相邻方块）。 */
    private boolean autoPush;
    /** 主动抽入（持续从相邻方块抽取燃料）。 */
    private boolean autoPull;
    /** 4 个升级插槽：只接受升级插件（终极插件对发电机不生效）。 */
    public static final int UPGRADE_SLOTS = 4;
    private final UpgradeInventory upgrades = new UpgradeInventory(UPGRADE_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            FuelGeneratorBlockEntity.this.setChanged();
        }
    };
    /** 6 个面（Direction.ordinal()）的工作模式，默认全部允许输入+输出。 */
    private final SideMode[] sideModes = {SideMode.BOTH, SideMode.BOTH, SideMode.BOTH,
            SideMode.BOTH, SideMode.BOTH, SideMode.BOTH};

    /** 客户端收到的同步值（ContainerData.set 写入，get 读取）。 */
    private final int[] syncedData = new int[DATA_COUNT];

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (level != null && level.isClientSide) {
                return index >= 0 && index < DATA_COUNT ? syncedData[index] : 0;
            }
            return switch (index) {
                case DATA_FLUID -> fluid.getAmount();
                case DATA_ENERGY -> energy;
                case DATA_TEMPERATURE -> temperature;
                case DATA_GENERATED -> lastGenerated;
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

    public FuelGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(GeneratorRegistry.FUEL_GENERATOR_BLOCK_ENTITY.get(), pos, state);
    }

    // ------------------------------------------------------------------
    // tick
    // ------------------------------------------------------------------

    public static void serverTick(Level level, BlockPos pos, BlockState state, FuelGeneratorBlockEntity generator) {
        generator.tick();
    }

    private void tick() {
        if (level == null || level.isClientSide) {
            return;
        }
        if (fluid.isEmpty()) {
            temperature = 0;
            lastGenerated = 0;
            return;
        }
        MeltingFuel fuel = MeltingFuelLookup.findFuel(fluid.getFluid());
        temperature = fuel == null ? 0 : fuel.getTemperature();
        if (temperature <= 0) {
            // 不是匠魂燃料：不发电（但保留流体，玩家可抽走）
            lastGenerated = 0;
            return;
        }
        int base = Math.max(1, Config.COMMON.fuelGeneratorMbPerTick.get());
        // 速度升级：同时提高燃料消耗与发电量；并行升级：只提高发电量（燃料效率）
        double effectiveFuel = base * (double) speedMultiplier();
        double generated = GenerationFormula.evaluate(Config.COMMON.fuelGeneratorFormula.get(),
                effectiveFuel, temperature) * (double) efficiencyMultiplier();
        if (generated <= 0.0D) {
            lastGenerated = 0;
            return;
        }
        long amount = Math.round(generated);
        if (amount <= 0L) {
            return;
        }
        if (this.autoPush) {
            pushEnergy();
        }
        if (this.autoPull) {
            pullFluid();
        }
        // 能量仓放不下就暂停消耗，避免浪费燃料
        if ((long) energy + amount > ENERGY_CAPACITY) {
            lastGenerated = 0;
            return;
        }
        // 燃料按小数累积，攒够 1 mB 再扣，保证 20%/40% 这类小数加成真实生效
        this.fuelFraction += effectiveFuel;
        int drain = (int) Math.floor(this.fuelFraction);
        if (drain > 0) {
            int actual = Math.min(drain, fluid.getAmount());
            if (actual <= 0) {
                // 燃料耗尽：本 tick 不发电（累积保留）
                this.fuelFraction = Math.min(this.fuelFraction, 1.0D);
                lastGenerated = 0;
                return;
            }
            fluid = fluid.copyWithAmount(fluid.getAmount() - actual);
            this.fuelFraction -= drain;
            if (this.fuelFraction < 0.0D) {
                this.fuelFraction = 0.0D;
            }
        }
        energy = (int) ((long) energy + amount);
        lastGenerated = (int) Math.min(Integer.MAX_VALUE, amount);
        setChanged();
    }

    // ------------------------------------------------------------------
    // state accessors
    // ------------------------------------------------------------------

    public FluidStack getFluid() {
        return fluid;
    }

    public int getEnergy() {
        return energy;
    }

    public int getTemperature() {
        return temperature;
    }

    public ContainerData getData() {
        return data;
    }

    public IFluidHandler getFluidHandler() {
        return new IFluidHandler() {
            @Override
            public int getTanks() {
                return 1;
            }

            @Override
            public FluidStack getFluidInTank(int tank) {
                return tank == 0 ? fluid : FluidStack.EMPTY;
            }

            @Override
            public int getTankCapacity(int tank) {
                return FLUID_CAPACITY;
            }

            @Override
            public boolean isFluidValid(int tank, FluidStack stack) {
                return isFuel(stack);
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                if (resource.isEmpty() || !isFuel(resource)) {
                    return 0;
                }
                if (!fluid.isEmpty() && !FluidStack.isSameFluidSameComponents(fluid, resource)) {
                    return 0;
                }
                long room = (long) FLUID_CAPACITY - fluid.getAmount();
                int filled = (int) Math.min(room, resource.getAmount());
                if (filled <= 0) {
                    return 0;
                }
                if (action.execute()) {
                    if (fluid.isEmpty()) {
                        fluid = new FluidStack(resource.getFluid(), filled);
                    } else {
                        fluid = fluid.copyWithAmount(fluid.getAmount() + filled);
                    }
                    setChanged();
                    if (level != null) {
                        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    }
                }
                return filled;
            }

            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                return FluidStack.EMPTY;
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                return FluidStack.EMPTY;
            }
        };
    }

    public IEnergyStorage getEnergyStorage() {
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int toReceive, boolean simulate) {
                return 0;
            }

            @Override
            public int extractEnergy(int toExtract, boolean simulate) {
                int extracted = Math.min(toExtract, energy);
                if (!simulate) {
                    energy -= extracted;
                    setChanged();
                }
                return extracted;
            }

            @Override
            public int getEnergyStored() {
                return energy;
            }

            @Override
            public int getMaxEnergyStored() {
                return ENERGY_CAPACITY;
            }

            @Override
            public boolean canExtract() {
                return true;
            }

            @Override
            public boolean canReceive() {
                return false;
            }
        };
    }

    // ------------------------------------------------------------------
    // per side configuration
    // ------------------------------------------------------------------

    public SideMode getSideMode(net.minecraft.core.Direction direction) {
        if (direction == null) {
            return SideMode.BOTH;
        }
        return sideModes[direction.ordinal()];
    }

    public void cycleSideMode(net.minecraft.core.Direction direction) {
        if (direction == null) {
            return;
        }
        sideModes[direction.ordinal()] = sideModes[direction.ordinal()].next();
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public boolean allowsFluid(net.minecraft.core.Direction direction) {
        return getSideMode(direction).allowsFluid();
    }

    public boolean allowsEnergy(net.minecraft.core.Direction direction) {
        return getSideMode(direction).allowsEnergy();
    }

    private int packedSideModes() {
        int packed = 0;
        for (int i = 0; i < 6; i++) {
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
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void toggleAutoPull() {
        autoPull = !autoPull;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** 主动输出：把内部能量推给相邻的能量方块（只推配置为输出的面）。 */
    public void pushEnergy() {
        if (level == null || level.isClientSide || energy <= 0) {
            return;
        }
        for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
            if (!allowsEnergy(direction)) {
                continue;
            }
            var target = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                    worldPosition.relative(direction), direction.getOpposite());
            if (target == null) {
                continue;
            }
            int offered = Math.min(energy, 1000);
            int accepted = target.receiveEnergy(offered, true);
            if (accepted <= 0) {
                continue;
            }
            accepted = target.receiveEnergy(accepted, false);
            energy -= accepted;
            if (energy <= 0) {
                break;
            }
        }
        setChanged();
    }

    /** 主动抽入：从相邻方块抽取匠魂燃料（只抽配置为输入的面）。 */
    public void pullFluid() {
        if (level == null || level.isClientSide) {
            return;
        }
        int room = FLUID_CAPACITY - fluid.getAmount();
        if (room <= 0) {
            return;
        }
        for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
            if (!allowsFluid(direction)) {
                continue;
            }
            IFluidHandler handler = level.getCapability(
                    net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                    worldPosition.relative(direction), direction.getOpposite());
            if (handler == null) {
                continue;
            }
            for (int tank = 0; tank < handler.getTanks() && room > 0; tank++) {
                FluidStack stack = handler.getFluidInTank(tank);
                if (stack.isEmpty() || !isFuel(stack)) {
                    continue;
                }
                FluidStack drained = handler.drain(
                        stack.copyWithAmount(Math.min(room, stack.getAmount())), IFluidHandler.FluidAction.EXECUTE);
                if (drained.isEmpty()) {
                    continue;
                }
                int filled = getFluidHandler().fill(drained, IFluidHandler.FluidAction.EXECUTE);
                room -= filled;
            }
        }
        setChanged();
    }

    private static boolean isFuel(FluidStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        MeltingFuel fuel = MeltingFuelLookup.findFuel(stack.getFluid());
        return fuel != null && fuel.getTemperature() > 0;
    }

    private byte[] sideModeBytes() {
        byte[] bytes = new byte[6];
        for (int i = 0; i < 6; i++) {
            bytes[i] = (byte) sideModes[i].ordinal();
        }
        return bytes;
    }

    /** 方块被破坏时清空内部燃料（流体无法作为物品掉落）。 */
    public void dropContents() {
        if (level != null && !level.isClientSide) {
            for (int i = 0; i < UPGRADE_SLOTS; i++) {
                net.minecraft.world.item.ItemStack stack = upgrades.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    net.minecraft.world.level.block.Block.popResource(level, worldPosition, stack);
                }
                upgrades.setStackInSlot(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
        }
        fluid = FluidStack.EMPTY;
        temperature = 0;
        lastGenerated = 0;
        setChanged();
    }

    // ------------------------------------------------------------------
    // menu / sync / nbt
    // ------------------------------------------------------------------

    public UpgradeInventory getUpgrades() {
        return upgrades;
    }

    /** 速度倍率：提高每 tick 燃料消耗与发电量（效率不变）。 */
    public float speedMultiplier() {
        float bonus = (upgrades.count(UpgradeType.BASIC_SPEED) * Config.COMMON.fuelGeneratorBasicSpeedPercent.get()
                + upgrades.count(UpgradeType.ADVANCED_SPEED) * Config.COMMON.fuelGeneratorAdvancedSpeedPercent.get())
                / 100.0F;
        return 1.0F + bonus;
    }

    /** 并行倍率：只提高发电量（燃料效率），不影响消耗。 */
    public float efficiencyMultiplier() {
        float bonus = (upgrades.count(UpgradeType.BASIC_PARALLEL) * Config.COMMON.fuelGeneratorBasicParallelPercent.get()
                + upgrades.count(UpgradeType.ADVANCED_PARALLEL) * Config.COMMON.fuelGeneratorAdvancedParallelPercent.get())
                / 100.0F;
        return 1.0F + bonus;
    }

    // ------------------------------------------------------------------
    // Container（4 个升级槽，供菜单使用）
    // ------------------------------------------------------------------

    @Override
    public int getContainerSize() {
        return UPGRADE_SLOTS;
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < UPGRADE_SLOTS; i++) {
            if (!upgrades.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public net.minecraft.world.item.ItemStack getItem(int slot) {
        return slot >= 0 && slot < UPGRADE_SLOTS ? upgrades.getStackInSlot(slot) : net.minecraft.world.item.ItemStack.EMPTY;
    }

    @Override
    public net.minecraft.world.item.ItemStack removeItem(int slot, int amount) {
        return slot >= 0 && slot < UPGRADE_SLOTS
                ? upgrades.extractItem(slot, amount, false) : net.minecraft.world.item.ItemStack.EMPTY;
    }

    @Override
    public net.minecraft.world.item.ItemStack removeItemNoUpdate(int slot) {
        net.minecraft.world.item.ItemStack stack = getItem(slot);
        setItem(slot, net.minecraft.world.item.ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, net.minecraft.world.item.ItemStack stack) {
        if (slot >= 0 && slot < UPGRADE_SLOTS) {
            upgrades.setStackInSlot(slot, stack);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, net.minecraft.world.item.ItemStack stack) {
        return upgrades.isItemValid(slot, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D,
                        worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < UPGRADE_SLOTS; i++) {
            upgrades.setStackInSlot(i, net.minecraft.world.item.ItemStack.EMPTY);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.tinkers_rainbow.fuel_generator");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new FuelGeneratorMenu(containerId, playerInventory, this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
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
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy);
        tag.putInt("Temperature", temperature);
        tag.putByteArray("SideModes", sideModeBytes());
        tag.put("Upgrades", upgrades.serializeNBT(registries));
        tag.putDouble("FuelFraction", fuelFraction);
        tag.putBoolean("AutoPush", autoPush);
        tag.putBoolean("AutoPull", autoPull);
        if (!fluid.isEmpty()) {
            tag.put("Fluid", fluid.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy = Math.max(0, tag.getInt("Energy"));
        temperature = tag.getInt("Temperature");
        fuelFraction = tag.getDouble("FuelFraction");
        autoPush = tag.getBoolean("AutoPush");
        autoPull = tag.getBoolean("AutoPull");
        if (tag.contains("Upgrades", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            upgrades.deserializeNBT(registries, tag.getCompound("Upgrades"));
        }
        if (tag.contains("SideModes")) {
            byte[] bytes = tag.getByteArray("SideModes");
            for (int i = 0; i < Math.min(6, bytes.length); i++) {
                sideModes[i] = SideMode.byIndex(bytes[i]);
            }
        }
        fluid = tag.contains("Fluid") ? FluidStack.parse(registries, tag.getCompound("Fluid")).orElse(FluidStack.EMPTY) : FluidStack.EMPTY;
    }
}
