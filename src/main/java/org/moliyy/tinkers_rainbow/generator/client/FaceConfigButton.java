package org.moliyy.tinkers_rainbow.generator.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import org.moliyy.tinkers_rainbow.generator.FuelGeneratorBlockEntity;

/**
 * 六面配置按钮：按九宫格布局摆放，按钮上用箭头表示该面的工作模式。
 *
 * <ul>
 *     <li>↑ 上箭头 = 输出（能量输出）</li>
 *     <li>↓ 下箭头 = 输入（流体输入）</li>
 *     <li>↕ 上下箭头 = 输入 + 输出</li>
 *     <li>无箭头 = 关闭</li>
 * </ul>
 */
public class FaceConfigButton extends TexturedButton {

    private final int face;
    private FuelGeneratorBlockEntity.SideMode mode = FuelGeneratorBlockEntity.SideMode.BOTH;

    public FaceConfigButton(int x, int y, int width, int height, int face, OnPress onPress) {
        super(x, y, width, height, Component.empty(), onPress);
        this.face = face;
    }

    public int face() {
        return face;
    }

    public void setMode(FuelGeneratorBlockEntity.SideMode mode) {
        this.mode = mode;
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.blit(texture(), getX(), getY(), getWidth(), getHeight(), 0.0F, 0.0F, 16, 16, 16, 16);
        if (isHoveredOrFocused()) {
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x33FFFFFF);
        }
        int color = 0xFF22222A;
        int cx = getX() + getWidth() / 2;
        int cy = getY() + getHeight() / 2;
        switch (mode) {
            case ENERGY_OUT -> drawArrow(guiGraphics, cx, cy, true, color);
            case FLUID_IN -> drawArrow(guiGraphics, cx, cy, false, color);
            case BOTH -> {
                drawArrow(guiGraphics, cx - 4, cy, true, color);
                drawArrow(guiGraphics, cx + 4, cy, false, color);
            }
            case NONE -> {
                // 关闭：画一个短横线
                guiGraphics.fill(cx - 3, cy - 1, cx + 4, cy + 1, color);
            }
        }
    }

    /** 画一个 7x7 的小箭头（上/下），以 (cx, cy) 为中心。 */
    private static void drawArrow(GuiGraphics guiGraphics, int cx, int cy, boolean up, int color) {
        if (up) {
            guiGraphics.fill(cx - 3, cy - 6, cx + 4, cy - 5, color);
            guiGraphics.fill(cx - 2, cy - 5, cx + 3, cy - 4, color);
            guiGraphics.fill(cx - 1, cy - 4, cx + 2, cy - 3, color);
            guiGraphics.fill(cx, cy - 3, cx + 1, cy + 3, color);
        } else {
            guiGraphics.fill(cx - 3, cy + 5, cx + 4, cy + 6, color);
            guiGraphics.fill(cx - 2, cy + 4, cx + 3, cy + 5, color);
            guiGraphics.fill(cx - 1, cy + 3, cx + 2, cy + 4, color);
            guiGraphics.fill(cx, cy - 3, cx + 1, cy + 3, color);
        }
    }
}
