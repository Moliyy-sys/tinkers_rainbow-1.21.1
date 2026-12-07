package org.moliyy.tinkers_rainbow.searedfurnace;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;

/**
 * 进料口方块实体：把外部输入（漏斗/管道）转进（距离最近的）已成型焦黑熔炉。
 */
public class SearedFurnaceInputBlockEntity extends BlockEntity {
    private static final int SEARCH_RADIUS = 16;
    private static final int CACHE_TICKS = 40;

    private BlockPos cachedController;
    private long cachedAt;

    public SearedFurnaceInputBlockEntity(BlockPos pos, BlockState state) {
        super(SearedFurnaceRegistry.SEARED_FURNACE_INPUT_BLOCK_ENTITY.get(), pos, state);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                SearedFurnaceRegistry.SEARED_FURNACE_INPUT_BLOCK_ENTITY.get(),
                (blockEntity, side) -> blockEntity.handler);
    }

    private final IItemHandler handler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public @NotNull ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            SearedFurnaceBlockEntity furnace = findFurnace(simulate);
            if (furnace == null) {
                return stack;
            }
            return insertIntoFurnace(furnace, stack, simulate);
        }

        @Override
        public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return true;
        }
    };

    /** 找到最近的已成型焦黑熔炉（带 40 tick 缓存，避免每次插入都全量扫描）。 */
    private SearedFurnaceBlockEntity findFurnace(boolean simulate) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        long now = serverLevel.getGameTime();
        if (cachedController != null && now - cachedAt < CACHE_TICKS) {
            if (serverLevel.getBlockEntity(cachedController) instanceof SearedFurnaceBlockEntity furnace
                    && furnace.isFormed()) {
                return furnace;
            }
            cachedController = null;
        }
        SearedFurnaceBlockEntity best = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos origin = worldPosition;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-SEARCH_RADIUS, -SEARCH_RADIUS, -SEARCH_RADIUS),
                origin.offset(SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS))) {
            if (serverLevel.getBlockEntity(pos) instanceof SearedFurnaceBlockEntity furnace && furnace.isFormed()) {
                double dist = pos.distSqr(origin);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = furnace;
                }
            }
        }
        if (best != null) {
            cachedController = best.getBlockPos();
            cachedAt = now;
        }
        return best;
    }

    private static ItemStack insertIntoFurnace(SearedFurnaceBlockEntity furnace, ItemStack stack, boolean simulate) {
        ItemStack remaining = stack.copy();
        var items = furnace.items();
        // 先并入同类未满的槽
        for (int i = 0; i < items.getSlots() && !remaining.isEmpty(); i++) {
            ItemStack existing = items.getStackInSlot(i);
            if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, remaining)
                    && existing.getCount() < SearedFurnaceBlockEntity.MAX_SLOT_SIZE) {
                int room = SearedFurnaceBlockEntity.MAX_SLOT_SIZE - existing.getCount();
                int moved = Math.min(room, remaining.getCount());
                if (!simulate) {
                    existing.grow(moved);
                    items.setStackInSlot(i, existing);
                }
                remaining.shrink(moved);
            }
        }
        // 再放进空槽
        for (int i = 0; i < items.getSlots() && !remaining.isEmpty(); i++) {
            if (items.getStackInSlot(i).isEmpty()) {
                int moved = Math.min(SearedFurnaceBlockEntity.MAX_SLOT_SIZE, remaining.getCount());
                if (!simulate) {
                    items.setStackInSlot(i, remaining.copyWithCount(moved));
                }
                remaining.shrink(moved);
            }
        }
        if (!simulate && remaining.getCount() != stack.getCount()) {
            furnace.setChanged();
        }
        return remaining;
    }

    public void reportStatus(ServerPlayer player) {
        SearedFurnaceBlockEntity furnace = findFurnace(true);
        if (furnace == null) {
            player.displayClientMessage(Component.translatable(
                    "message.tinkers_rainbow.input_port.no_furnace"), true);
        } else {
            player.displayClientMessage(Component.translatable(
                    "message.tinkers_rainbow.input_port.linked", furnace.getBlockPos().toShortString()), true);
        }
    }
}
