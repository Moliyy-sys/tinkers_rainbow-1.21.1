package org.moliyy.tinkers_rainbow.searedfurnace;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.NotNull;

/** 焦黑燃料罐方块实体：单流体储罐，作为焦黑熔炉的燃料来源。 */
public class SearedFuelTankBlockEntity extends BlockEntity {
    public static final int CAPACITY = 8000;

    private final FluidTank tank = new FluidTank(CAPACITY) {
        @Override
        protected void onContentsChanged() {
            SearedFuelTankBlockEntity.this.setChanged();
            SearedFuelTankBlockEntity.this.updateLevel();
        }
    };

    public SearedFuelTankBlockEntity(BlockPos pos, BlockState state) {
        super(SearedFurnaceRegistry.SEARED_FUEL_TANK_BLOCK_ENTITY.get(), pos, state);
    }

    /** 液位 0..4，驱动方块模型显示液面高度。 */
    public void updateLevel() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        int level = SearedFuelTankBlock.levelFor(tank.getFluidAmount(), tank.getCapacity());
        int fill = SearedFuelTankBlock.fillFor(tank.getFluidAmount(), tank.getCapacity());
        BlockState state = getBlockState();
        if (state.hasProperty(SearedFuelTankBlock.LEVEL) && state.hasProperty(SearedFuelTankBlock.FILL)
                && (state.getValue(SearedFuelTankBlock.LEVEL) != level
                || state.getValue(SearedFuelTankBlock.FILL) != fill)) {
            BlockState newState = state
                    .setValue(SearedFuelTankBlock.LEVEL, level)
                    .setValue(SearedFuelTankBlock.FILL, fill);
            this.level.setBlock(worldPosition, newState, 3);
            this.level.sendBlockUpdated(worldPosition, state, newState, 3);
        }
    }

    public FluidTank tank() {
        return tank;
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, SearedFurnaceRegistry.SEARED_FUEL_TANK_BLOCK_ENTITY.get(),
                (blockEntity, side) -> blockEntity.tank);
    }

    public void reportStatus(ServerPlayer player) {
        FluidStack fluid = tank.getFluid();
        if (fluid.isEmpty()) {
            player.displayClientMessage(Component.translatable(
                    "message.tinkers_rainbow.fuel_tank.empty", tank.getCapacity()), true);
        } else {
            player.displayClientMessage(Component.translatable(
                    "message.tinkers_rainbow.fuel_tank.status",
                    fluid.getHoverName(), fluid.getAmount(), tank.getCapacity()), true);
        }
    }

    public void dropContents(Level level, BlockPos pos) {
        tank.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag fluidTag = new CompoundTag();
        if (!tank.isEmpty()) {
            tank.writeToNBT(registries, fluidTag);
        }
        tag.put("Tank", fluidTag);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Tank")) {
            tank.readFromNBT(registries, tag.getCompound("Tank"));
        }
        updateLevel();
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }
}
