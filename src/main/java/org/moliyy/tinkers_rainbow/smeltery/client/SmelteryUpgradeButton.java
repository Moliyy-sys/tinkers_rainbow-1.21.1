package org.moliyy.tinkers_rainbow.smeltery.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.moliyy.tinkers_rainbow.smeltery.OpenSmelteryUpgradePayload;
import slimeknights.tconstruct.smeltery.client.screen.HeatingStructureScreen;
import slimeknights.tconstruct.smeltery.menu.HeatingStructureContainerMenu;

/**
 * 在冶炼炉 / 熔铸炉 / 熔化炉的界面右上角加一个自定义图标按钮（无文字），
 * 点开本模组的扩展升级界面。
 */
public final class SmelteryUpgradeButton {
    private static final int SIZE = 20;

    private SmelteryUpgradeButton() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SmelteryUpgradeButton::onScreenInit);
    }

    private static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof HeatingStructureScreen screen)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !(minecraft.player.containerMenu instanceof HeatingStructureContainerMenu menu)) {
            return;
        }
        var tile = menu.getTile();
        if (tile == null) {
            return;
        }
        var pos = tile.getBlockPos();
        event.addListener(new SmelteryUpgradeButtonWidget(
                screen.width / 2 + 92, screen.height / 2 - 84, SIZE,
                b -> PacketDistributor.sendToServer(new OpenSmelteryUpgradePayload(pos))));
    }
}
