package org.moliyy.tinkers_rainbow.crate.client;

import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import org.moliyy.tinkers_rainbow.crate.SophisticatedCrateIntegration;


public class SophisticatedClientScreens implements CrateClientScreens.Holder {

    @Override
    @SuppressWarnings("unchecked")
    public void register(RegisterMenuScreensEvent event) {
        event.register((MenuType) SophisticatedCrateIntegration.SOPHISTICATED_CRATE_GUI.get(),
                net.p3pp3rf1y.sophisticatedstorage.client.gui.StorageScreen::constructScreen);
    }
}
