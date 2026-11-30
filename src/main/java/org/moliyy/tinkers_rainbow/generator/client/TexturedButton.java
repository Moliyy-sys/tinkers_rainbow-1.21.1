package org.moliyy.tinkers_rainbow.generator.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.client.GuiTextures;

/**
 * 使用自定义贴图的按钮。
 *
 * <p>贴图路径：{@code assets/tinkers_rainbow/textures/gui/widget/button.png}（模板为 16x16 白色，
 * 会被拉伸到按钮大小）。直接替换这张图即可换成自己的精细美术，无需改代码。</p>
 */
public class TexturedButton extends Button {

    /** 主题按钮贴图：textures/gui/dark/button.png 或 light/button.png（用户自定义）。 */
    public static final ResourceLocation FALLBACK_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            TinkersRainbow.MODID, "textures/gui/widget/button.png");

    /** 当前主题的按钮贴图。 */
    public static ResourceLocation texture() {
        return GuiTextures.getGuiTexture("button");
    }

    private int labelColor = 0xFF202027;
    private boolean labelColorSet = false;

    public TexturedButton(int x, int y, int width, int height, Component label,
                          OnPress onPress) {
        super(x, y, width, height, label, onPress, DEFAULT_NARRATION);
    }

    public TexturedButton labelColor(int color) {
        this.labelColor = color;
        this.labelColorSet = true;
        return this;
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // 16x16 的模板贴图缩放到整个按钮
        guiGraphics.blit(texture(), getX(), getY(), getWidth(), getHeight(), 0.0F, 0.0F, 16, 16, 16, 16);
        if (isHoveredOrFocused()) {
            guiGraphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x33FFFFFF);
        }
        int color = this.labelColorSet ? this.labelColor
                : (GuiTextures.isDarkTheme() ? 0xFFEDEDF2 : 0xFF2B2B33);
        guiGraphics.drawCenteredString(Minecraft.getInstance().font, getMessage(),
                getX() + getWidth() / 2, getY() + (getHeight() - 8) / 2, color);
    }
}
