package org.moliyy.tinkers_rainbow.smeltery;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.moliyy.tinkers_rainbow.TinkersRainbow;

/** 冶炼炉扩展界面的注册（菜单类型 + 升级数据 attachment）。 */
public final class SmelteryUpgradeRegistry {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, TinkersRainbow.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<SmelteryUpgradeMenu>> SMELTERY_UPGRADE_MENU =
            MENUS.register("smeltery_upgrades", () -> IMenuTypeExtension.create(SmelteryUpgradeMenu::fromNetwork));

    private SmelteryUpgradeRegistry() {
    }

    public static void init(IEventBus modEventBus) {
        MENUS.register(modEventBus);
        SmelteryUpgrades.ATTACHMENTS.register(modEventBus);
        modEventBus.addListener(SmelteryUpgradeNetwork::register);
    }
}
