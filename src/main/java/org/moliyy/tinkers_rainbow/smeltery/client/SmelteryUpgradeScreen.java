package org.moliyy.tinkers_rainbow.smeltery.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.client.GuiTextures;
import org.moliyy.tinkers_rainbow.smeltery.SmelteryUpgradeMenu;

/** 冶炼炉扩展界面：一个小面板，2×2 四个升级槽 + 玩家背包。 */
public class SmelteryUpgradeScreen extends AbstractContainerScreen<SmelteryUpgradeMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            TinkersRainbow.MODID, "textures/gui/smeltery_upgrades.png");
    private static final int WIDTH = 176;
    private static final int HEIGHT = 166;

    public SmelteryUpgradeScreen(SmelteryUpgradeMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = WIDTH;
        this.imageHeight = HEIGHT;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 1000;
    }

    private static boolean darkTheme() {
        return GuiTextures.isDarkTheme();
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        // 2×2 槽框（贴图里没画框，这里直接画，省得依赖资源）
        for (int i = 0; i < 4; i++) {
            int x = this.leftPos + 61 + (i % 2) * 18;
            int y = this.topPos + 17 + (i / 2) * 18;
            boolean dark = darkTheme();
            graphics.fill(x, y, x + 18, y + 18, dark ? 0xFF1A1A1E : 0xFF8F91A0);
            graphics.fill(x + 1, y + 1, x + 17, y + 17, dark ? 0xFF2C2C33 : 0xFFC6C8D2);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        int color = darkTheme() ? 0xFFE6E6EC : 0xFF2B2B33;
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, color, false);
        graphics.drawString(this.font, Component.translatable("gui.tinkers_rainbow.smeltery_upgrades.hint"),
                8, 60, darkTheme() ? 0xFF9A9AA6 : 0xFF5C5C66, false);
    }
}
