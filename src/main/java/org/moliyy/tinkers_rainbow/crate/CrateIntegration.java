package org.moliyy.tinkers_rainbow.crate;

import java.util.List;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.items.IItemHandler;

public final class CrateIntegration {

    private static final String IMPLEMENTATION =
            "org.moliyy.tinkers_rainbow.crate.SophisticatedCrateIntegration";

    public interface Holder {

        Item createStackUpgrade(int multiplier);

        boolean isSophisticated(BlockEntity blockEntity);

        List<Slot> createMenuSlots(BlockEntity blockEntity);

        ItemStack createDrop(BlockEntity blockEntity, BlockState state);

        void clearAll(BlockEntity blockEntity);

        IItemHandler getItemHandler(BlockEntity blockEntity);
    }

    private static Holder holder;
    private static boolean resolved;

    private CrateIntegration() {
    }

    private static Holder holder() {
        if (!resolved) {
            resolved = true;
            if (SophisticatedSupport.isLoaded()) {
                try {
                    Class<?> type = Class.forName(IMPLEMENTATION);
                    holder = (Holder) type.getDeclaredConstructor().newInstance();
                } catch (Throwable throwable) {
                    holder = null;
                    org.moliyy.tinkers_rainbow.TinkersRainbow.LOGGER.warn(
                            "Sophisticated Storage found but its integration failed to load; "
                                    + "the sophisticated crate will be unavailable", throwable);
                }
            }
        }
        return holder;
    }

    public static boolean isAvailable() {
        return holder() != null;
    }

    public static void init(IEventBus modEventBus) {
        if (!isAvailable()) {
            return;
        }
        try {
            Class.forName(IMPLEMENTATION)
                    .getMethod("register", IEventBus.class)
                    .invoke(null, modEventBus);
        } catch (Throwable throwable) {
            org.moliyy.tinkers_rainbow.TinkersRainbow.LOGGER.error(
                    "Failed to register the sophisticated blue steel crate", throwable);
        }
    }

    /** 堆叠升级物品：装了精妙存储时使用精妙自己的升级物品基类，否则用独立版。 */
    public static Item createStackUpgrade(int multiplier) {
        Holder current = holder();
        if (current != null) {
            try {
                Item item = current.createStackUpgrade(multiplier);
                if (item != null) {
                    return item;
                }
            } catch (Throwable ignored) {
                // 退回独立版
            }
        }
        return new CrateStackUpgradeItem(multiplier, new Item.Properties());
    }

    public static boolean isSophisticated(BlockEntity blockEntity) {
        Holder current = holder();
        return current != null && current.isSophisticated(blockEntity);
    }

    public static List<Slot> createMenuSlots(BlockEntity blockEntity) {
        Holder current = holder();
        return current == null ? List.of() : current.createMenuSlots(blockEntity);
    }

    public static void addMenuSlots(AbstractContainerMenu menu, BlockEntity blockEntity,
                                    java.util.function.Consumer<Slot> sink) {
        for (Slot slot : createMenuSlots(blockEntity)) {
            sink.accept(slot);
        }
    }

    public static ItemStack createDrop(BlockEntity blockEntity, BlockState state) {
        Holder current = holder();
        return current == null ? null : current.createDrop(blockEntity, state);
    }

    public static void clearAll(BlockEntity blockEntity) {
        Holder current = holder();
        if (current != null) {
            current.clearAll(blockEntity);
        }
    }

    public static IItemHandler getItemHandler(BlockEntity blockEntity) {
        Holder current = holder();
        return current == null ? null : current.getItemHandler(blockEntity);
    }
}
