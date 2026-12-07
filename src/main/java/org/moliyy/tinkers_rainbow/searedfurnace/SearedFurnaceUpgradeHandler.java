package org.moliyy.tinkers_rainbow.searedfurnace;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.moliyy.tinkers_rainbow.smeltery.SmelteryUpgradeData;
import org.moliyy.tinkers_rainbow.smeltery.SmelteryUpgrades;

/**
 * 手持速度升级（upgrade_*_speed）右键焦黑熔炉即可安装到它的 4 个扩展槽里，
 * 效果与冶炼炉扩展界面共用同一份数据（{@link SmelteryUpgradeData}）。
 */
public final class SearedFurnaceUpgradeHandler {
    private SearedFurnaceUpgradeHandler() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SearedFurnaceUpgradeHandler::onRightClick);
    }

    private static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        ItemStack held = event.getItemStack();
        if (!SmelteryUpgradeData.isSpeedUpgrade(held)) {
            return;
        }
        if (!(event.getLevel().getBlockEntity(event.getPos()) instanceof SearedFurnaceBlockEntity furnace)) {
            return;
        }
        SmelteryUpgradeData data = SmelteryUpgrades.get(furnace);
        for (int i = 0; i < SmelteryUpgradeData.SLOTS; i++) {
            if (data.getStack(i).isEmpty()) {
                data.setStack(i, held.copyWithCount(1));
                furnace.setChanged();
                if (event.getLevel().isClientSide) {
                    event.setCanceled(true);
                    return;
                }
                if (event.getEntity() == null || !event.getEntity().getAbilities().instabuild) {
                    held.shrink(1);
                }
                event.getLevel().playSound(null, event.getPos(), SoundEvents.ANVIL_USE,
                        SoundSource.BLOCKS, 0.7F, 1.2F);
                if (event.getEntity() != null) {
                    event.getEntity().displayClientMessage(Component.translatable(
                            "message.tinkers_rainbow.upgrade.installed", held.getHoverName()), true);
                }
                event.setCanceled(true);
                return;
            }
        }
    }
}
