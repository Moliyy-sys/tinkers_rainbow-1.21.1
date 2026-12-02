package org.moliyy.tinkers_rainbow.cooler.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import org.moliyy.tinkers_rainbow.cooler.HighSpeedCoolerMenu;
import org.moliyy.tinkers_rainbow.smeltery.OutputMode;
import org.moliyy.tinkers_rainbow.smeltery.client.AbstractSearedOutputScreen;

/**
 * GUI of the high speed cooler.
 *
 * <p>A chest-like layout: 27 item output slots in a 9x3 grid, the cast slot, the shared limit / transfer /
 * output controls and the player inventory. Reuses the shared {@link AbstractSearedOutputScreen} logic,
 * including the live dark/light theme toggle.</p>
 */
public class HighSpeedCoolerScreen extends AbstractSearedOutputScreen<HighSpeedCoolerMenu> {

    public HighSpeedCoolerScreen(HighSpeedCoolerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 256;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 1000;
    }

    @Override
    protected String getGuiTextureName() {
        return "high_speed_cooler";
    }

    @Override
    protected int getThemeButtonTopOffset() {
        // keep the icon inside the title bar, above the first row of output slots
        return 1;
    }

    @Override
    protected void init() {
        super.init();
        // offsets are relative to the GUI origin; the base screen re-anchors them every frame
        addLimitBox(0, 100);
        addOutputModeCycleButton(8, 122, 76, OutputMode.BASIN, OutputMode.TABLE);
        addTransferModeCycleButton(88, 122, 80);
        addManualButton(88, 142, 80);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(guiGraphics, partialTick, mouseX, mouseY);
        // 4 个升级插槽的底框（与原版 GUI 贴图无关，随主题变色）
        for (int i = 0; i < org.moliyy.tinkers_rainbow.cooler.HighSpeedCoolerBlockEntity.UPGRADE_SLOTS; i++) {
            drawSlotFrame(guiGraphics, this.leftPos + 8 + i * 18 - 1, this.topPos + 142 - 1);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderStackLimitTooltip(guiGraphics, mouseX, mouseY);
    }

    /** 悬停输出槽时显示“数量 / 单格上限”。 */
    private void renderStackLimitTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        var slot = this.getSlotUnderMouse();
        if (slot == null || !slot.hasItem()) {
            return;
        }
        int containerSlot = slot.getContainerSlot();
        if (containerSlot < 1 || containerSlot >= org.moliyy.tinkers_rainbow.cooler.HighSpeedCoolerBlockEntity.UPGRADE_START) {
            return;
        }
        int max = this.menu.getBlockEntity().getMaxStackSize();
        var text = Component.literal(slot.getItem().getCount() + " / " + max);
        guiGraphics.renderTooltip(this.font, text, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFFFFF, false);
        drawLimitStatus(guiGraphics, 52, 78);
        guiGraphics.drawString(this.font,
                Component.translatable("gui.tinkers_rainbow.cooling_balance.upgrades"), 8, 132, 0x888888, false);
        drawCooldownBar(guiGraphics, 8, 162, 160);
        guiGraphics.drawString(this.font,
                Component.translatable("gui.tinkers_rainbow.seared_output.slot.cast"),
                30, 82, 0xAAAAAA, false);
    }
}
