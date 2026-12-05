package org.moliyy.tinkers_rainbow.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.energy.IEnergyStorage;
import slimeknights.tconstruct.library.tools.item.IModifiable;

/**
 * 物品上的红色 RF 条：用于蓝钢电容和通了通量注入的匠魂工具。
 * 工具同时有绿色的耐久条，RF 条画在耐久条上方一格；电容没有耐久条，画在标准位置。
 */
public final class FluxItemDecorator implements IItemDecorator {
    public static final FluxItemDecorator INSTANCE = new FluxItemDecorator();

    private static final int BAR_WIDTH = 13;
    private static final int BAR_HEIGHT = 2;
    private static final int BAR_BACKGROUND = 0xFF3A0000;
    private static final int BAR_FILL = 0xFFD42A2A;

    private FluxItemDecorator() {
    }

    @Override
    public boolean render(GuiGraphics guiGraphics, Font font, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) {
            return false;
        }
        IEnergyStorage storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (storage == null) {
            return false;
        }
        int max = storage.getMaxEnergyStored();
        if (max <= 0) {
            return false;
        }
        int stored = storage.getEnergyStored();
        // 匠魂工具有绿色耐久条，RF 条往上挪一格
        int barY = y + (stack.getItem() instanceof IModifiable ? 11 : 13);
        int filled = Math.round(BAR_WIDTH * Math.max(0.0F, Math.min(1.0F, stored / (float) max)));
        guiGraphics.fill(x + 2, barY, x + 2 + BAR_WIDTH, barY + BAR_HEIGHT, BAR_BACKGROUND);
        if (filled > 0) {
            guiGraphics.fill(x + 2, barY, x + 2 + filled, barY + BAR_HEIGHT, BAR_FILL);
        }
        return true;
    }
}
