package org.moliyy.tinkers_rainbow.searedfurnace.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.searedfurnace.SearedFurnaceBlockEntity;
import org.moliyy.tinkers_rainbow.searedfurnace.SearedFurnaceMenu;
import org.moliyy.tinkers_rainbow.searedfurnace.SearedFurnaceScrollPayload;
import org.moliyy.tinkers_rainbow.smeltery.OpenSmelteryUpgradePayload;
import org.moliyy.tinkers_rainbow.smeltery.client.SmelteryUpgradeButtonWidget;

/**
 * 焦黑熔炉界面（按 1.12.2 布局）：
 * 主面板 176×166，左侧 3 列滚动槽位（22×18 精灵，左边 4px 画热力条），
 * 火焰 (176,76,28,28) 画在 (26,41)，燃料竖条填充 (71,16,12,52)，玩家背包 (8,84)/(8,142)。
 */
public class SearedFurnaceScreen extends AbstractContainerScreen<SearedFurnaceMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            TinkersRainbow.MODID, "textures/gui/seared_furnace.png");

    private static final int SIDE_WIDTH = SearedFurnaceMenu.COLUMNS * 22 + 8;
    private static final int SIDE_HEIGHT = SearedFurnaceMenu.VISIBLE_ROWS * 18 + 8;
    private static final int SIDE_TOP = 40;
    private static final int SIDE_X = -SIDE_WIDTH + 4;

    private int clientScroll;

    public SearedFurnaceScreen(SearedFurnaceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 1000;
    }

    @Override
    protected void init() {
        super.init();
        var furnace = this.menu.furnace();
        if (furnace == null) {
            return;
        }
        var pos = furnace.getBlockPos();
        // 主面板右上方（贴图缺口那块空位）
        this.addRenderableWidget(new SmelteryUpgradeButtonWidget(
                this.leftPos + 150, this.topPos + 10, 18,
                b -> PacketDistributor.sendToServer(new OpenSmelteryUpgradePayload(pos))));
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // 主面板：贴图 0..176 × 0..166（贴图里自带背包格子与燃料条）
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        // 左侧滚动槽位面板（贴图里没有对应精灵，全部用代码画）
        int sideX = this.leftPos + SIDE_X;
        int sideY = this.topPos + SIDE_TOP;
        graphics.fill(sideX, sideY, sideX + SIDE_WIDTH, sideY + SIDE_HEIGHT, 0xFF2B2B31);
        graphics.fill(sideX + 1, sideY + 1, sideX + SIDE_WIDTH - 1, sideY + SIDE_HEIGHT - 1, 0xFF8B8B8B);

        for (int i = 0; i < this.menu.machineSlots(); i++) {
            int col = i % SearedFurnaceMenu.COLUMNS;
            int row = i / SearedFurnaceMenu.COLUMNS;
            int x = sideX + 5 + col * 22;
            int y = sideY + 5 + row * 18;
            boolean occupied = this.menu.slots.get(i).hasItem();
            if (!occupied) {
                // 空槽：保持面板本色（原版就是这样，不放东西时没有格子）
                continue;
            }
            // 有物品才画槽位框
            graphics.fill(x + 4, y, x + 22, y + 18, 0xFF373737);
            graphics.fill(x + 5, y + 1, x + 21, y + 17, 0xFF8B8B8B);
            graphics.fill(x + 6, y + 2, x + 20, y + 16, 0xFFC6C6C6);

            // 热力进度条（槽位左侧 4px 空位）
            int permille = this.menu.data(SearedFurnaceBlockEntity.DATA_PROGRESS + i);
            int barX = x + 1;
            graphics.fill(barX, y + 1, barX + 3, y + 17, 0xFF3A3A3A);
            if (permille > 0) {
                int filled = 1 + Math.min(1000, permille) * 15 / 1000;
                graphics.fill(barX, y + 1 + 16 - filled, barX + 3, y + 17, 0xFFE0A020);
            }
        }

        // 燃料槽框
        graphics.fill(this.leftPos + 47, this.topPos + 17, this.leftPos + 67, this.topPos + 37, 0xFF373737);
        graphics.fill(this.leftPos + 48, this.topPos + 18, this.leftPos + 66, this.topPos + 36, 0xFF8B8B8B);
        graphics.fill(this.leftPos + 49, this.topPos + 19, this.leftPos + 65, this.topPos + 35, 0xFFC6C6C6);

        // 火焰：按已消耗燃料比例从下往上画
        int fuel = this.menu.data(SearedFurnaceBlockEntity.DATA_BURN);
        int fuelTotal = Math.max(1, this.menu.data(SearedFurnaceBlockEntity.DATA_BURN_TOTAL));
        int flameHeight = fuel <= 0 ? 0 : 1 + Math.round((float) Math.min(fuel, fuelTotal) / fuelTotal * 27f);
        if (flameHeight > 0) {
            graphics.blit(TEXTURE, this.leftPos + 26, this.topPos + 41 + 28 - flameHeight,
                    176, 76 + 28 - flameHeight, 28, flameHeight);
        }

        // 燃料竖条：贴图里自带空槽，按比例填充橙色
        int filled = Math.min(52, Math.round(52f * Math.min(fuel, fuelTotal) / fuelTotal));
        if (filled > 0) {
            graphics.fill(this.leftPos + 71, this.topPos + 16 + 52 - filled,
                    this.leftPos + 71 + 12, this.topPos + 16 + 52, 0xFFE07A1F);
        }

        // 滚动条
        if (this.menu.maxScroll() > 0) {
            int trackX = sideX + SIDE_WIDTH - 4;
            int trackY = sideY + 4;
            int trackH = SIDE_HEIGHT - 8;
            graphics.fill(trackX, trackY, trackX + 3, trackY + trackH, 0xFF555555);
            int thumbH = Math.max(8, trackH * SearedFurnaceMenu.VISIBLE_ROWS
                    / (SearedFurnaceMenu.VISIBLE_ROWS + this.menu.maxScroll()));
            int thumbY = trackY + (trackH - thumbH) * this.clientScroll / Math.max(1, this.menu.maxScroll());
            graphics.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, 0xFFDDDDDD);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        int color = 0xFF2B2B33;
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, color, false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = this.menu.maxScroll();
        if (max > 0 && scrollY != 0) {
            int next = Math.max(0, Math.min(max, this.clientScroll + (scrollY > 0 ? -1 : 1)));
            if (next != this.clientScroll) {
                this.clientScroll = next;
                PacketDistributor.sendToServer(new SearedFurnaceScrollPayload(next));
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
