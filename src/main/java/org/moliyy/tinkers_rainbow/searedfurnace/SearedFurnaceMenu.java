package org.moliyy.tinkers_rainbow.searedfurnace;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.moliyy.tinkers_rainbow.searedfurnace.SearedFurnaceBlockEntity;

/**
 * 焦黑熔炉界面：左侧 3 列滚动槽位（参考 1.12.2 的 ContainerSideInventory），
 * 玩家背包固定在 (8,84) / 快捷栏 (8,142)。
 */
public class SearedFurnaceMenu extends AbstractContainerMenu {
    /** 左侧一列 3 个槽、最多显示 6 行 = 18 个可见槽 */
    public static final int COLUMNS = 3;
    public static final int VISIBLE_ROWS = 6;
    public static final int VISIBLE_SLOTS = COLUMNS * VISIBLE_ROWS;

    private final SearedFurnaceBlockEntity furnace;
    private final ContainerData data;
    private int scroll;
    private final int machineSlots;

    public SearedFurnaceMenu(int id, Inventory playerInventory, SearedFurnaceBlockEntity furnace) {
        super(SearedFurnaceRegistry.SEARED_FURNACE_MENU.get(), id);
        this.furnace = furnace;
        this.data = furnace.data();
        this.addDataSlots(this.data);
        this.machineSlots = VISIBLE_SLOTS;

        for (int i = 0; i < VISIBLE_SLOTS; i++) {
            final int local = i;
            // 22 宽的槽位精灵里 18x18 的格子在右侧（左边 4px 是加热条），所以多 +4
            int slotX = -74 + 4 + 5 + 4 + (i % COLUMNS) * 22;
            int slotY = 40 + 5 + (i / COLUMNS) * 18;
            this.addSlot(new Slot(new net.minecraft.world.SimpleContainer(1), 0, slotX, slotY) {
                private int index() {
                    return Math.min(furnace.items().getSlots() - 1, scroll * COLUMNS + local);
                }

                @Override
                public ItemStack getItem() {
                    int index = index();
                    return index >= 0 && index < furnace.items().getSlots()
                            ? furnace.items().getStackInSlot(index) : ItemStack.EMPTY;
                }

                @Override
                public void set(ItemStack stack) {
                    int index = index();
                    if (index >= 0 && index < furnace.items().getSlots()) {
                        furnace.items().setStackInSlot(index, stack);
                    }
                }

                @Override
                public void setChanged() {
                    furnace.setChanged();
                }

                @Override
                public int getMaxStackSize() {
                    return SearedFurnaceBlockEntity.MAX_SLOT_SIZE;
                }

                @Override
                public int getMaxStackSize(ItemStack stack) {
                    return SearedFurnaceBlockEntity.MAX_SLOT_SIZE;
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    int index = index();
                    return index >= 0 && index < furnace.items().getSlots()
                            && furnace.items().isItemValid(index, stack);
                }

                @Override
                public ItemStack remove(int amount) {
                    int index = index();
                    return index >= 0 && index < furnace.items().getSlots()
                            ? furnace.items().extractItem(index, amount, false) : ItemStack.EMPTY;
                }
            });
        }

        // 燃料槽：画在主面板顶部凸起块里（火焰左侧），只接受能烧的物品
        this.addSlot(new Slot(new net.minecraft.world.SimpleContainer(1), 0, 48, 18) {
            @Override
            public ItemStack getItem() {
                return furnace.fuelSlot().getStackInSlot(0);
            }

            @Override
            public void set(ItemStack stack) {
                furnace.fuelSlot().setStackInSlot(0, stack);
            }

            @Override
            public void setChanged() {
                furnace.setChanged();
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return SearedFurnaceBlockEntity.burnTimeOf(stack) > 0;
            }
        });

        // 玩家背包：与 1.12 一致，(8,84) 三行 + 快捷栏 (8,142)
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(playerInventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlot(new Slot(playerInventory, column, 8 + column * 18, 142));
        }
    }

    public static SearedFurnaceMenu fromNetwork(int id, Inventory playerInventory, RegistryFriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        if (playerInventory.player.level().getBlockEntity(pos) instanceof SearedFurnaceBlockEntity furnace) {
            return new SearedFurnaceMenu(id, playerInventory, furnace);
        }
        throw new IllegalStateException("Seared furnace missing at " + pos);
    }

    public SearedFurnaceBlockEntity furnace() {
        return furnace;
    }

    public int machineSlots() {
        return this.machineSlots;
    }

    public int scroll() {
        return this.scroll;
    }

    public int maxScroll() {
        int totalRows = (furnace.items().getSlots() + COLUMNS - 1) / COLUMNS;
        return Math.max(0, totalRows - VISIBLE_ROWS);
    }

    public void setScroll(int scroll) {
        int max = maxScroll();
        this.scroll = Math.max(0, Math.min(max, scroll));
        this.furnace.setPage(this.scroll);
        this.broadcastChanges();
    }

    public int data(int index) {
        return this.data.get(index);
    }

    @Override
    public boolean stillValid(Player player) {
        return furnace != null && !furnace.isRemoved()
                && player.distanceToSqr(furnace.getBlockPos().getX() + 0.5D,
                furnace.getBlockPos().getY() + 0.5D,
                furnace.getBlockPos().getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack result = stack.copy();
        if (index < this.machineSlots) {
            if (!this.moveItemStackTo(stack, this.machineSlots, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, this.machineSlots, false)) {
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
}
