package org.moliyy.tinkers_rainbow.vending;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.moliyy.tinkers_rainbow.TinkersRainbow;


public final class VendingRegistry {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, TinkersRainbow.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<VendingMenu>> VENDING_MENU =
            MENUS.register("snack_vending_machine",
                    () -> IMenuTypeExtension.create(VendingMenu::fromNetwork));

    private VendingRegistry() {
    }

    public static void init(IEventBus modEventBus) {
        MENUS.register(modEventBus);
        modEventBus.addListener(VendingPayloads::register);
        modEventBus.addListener(VendingCommandPayload::register);
    }
}
