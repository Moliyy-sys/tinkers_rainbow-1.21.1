package org.moliyy.tinkers_rainbow.charger.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import org.moliyy.tinkers_rainbow.charger.ChargerBlockEntity;
import org.moliyy.tinkers_rainbow.generator.client.TexturedButton;

/** 充能器六面配置按钮：显示该面的能量模式（输入 / 输出 / 双向 / 关闭）。 */
public class ChargerFaceButton extends TexturedButton {

    private final int face;
    private ChargerBlockEntity.SideMode mode = ChargerBlockEntity.SideMode.BOTH;

    public ChargerFaceButton(int x, int y, int width, int height, int face, OnPress onPress) {
        super(x, y, width, height, Component.empty(), onPress);
        this.face = face;
    }

    public int face() {
        return face;
    }

    public void setMode(ChargerBlockEntity.SideMode mode) {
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
            case INPUT -> drawArrow(guiGraphics, cx, cy, false, color);
            case OUTPUT -> drawArrow(guiGraphics, cx, cy, true, color);
            case BOTH -> {
                drawArrow(guiGraphics, cx - 4, cy, false, color);
                drawArrow(guiGraphics, cx + 4, cy, true, color);
            }
            case NONE -> guiGraphics.fill(cx - 3, cy - 1, cx + 4, cy + 1, color);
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
