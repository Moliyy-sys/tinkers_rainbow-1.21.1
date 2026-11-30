package org.moliyy.tinkers_rainbow.upgrade;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import org.moliyy.tinkers_rainbow.TinkersRainbow;

/** 6 种升级插件的物品注册。 */
public final class UpgradeItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TinkersRainbow.MODID);

    public static final DeferredItem<Item> BASIC_SPEED = register(UpgradeType.BASIC_SPEED);
    public static final DeferredItem<Item> ADVANCED_SPEED = register(UpgradeType.ADVANCED_SPEED);
    public static final DeferredItem<Item> ULTIMATE_SPEED = register(UpgradeType.ULTIMATE_SPEED);
    public static final DeferredItem<Item> BASIC_PARALLEL = register(UpgradeType.BASIC_PARALLEL);
    public static final DeferredItem<Item> ADVANCED_PARALLEL = register(UpgradeType.ADVANCED_PARALLEL);
    public static final DeferredItem<Item> ULTIMATE_PARALLEL = register(UpgradeType.ULTIMATE_PARALLEL);

    private UpgradeItems() {
    }

    private static DeferredItem<Item> register(UpgradeType type) {
        return ITEMS.register("upgrade_" + type.id(),
                () -> new Item(new Item.Properties().stacksTo(1)));
    }

    public static void init(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
