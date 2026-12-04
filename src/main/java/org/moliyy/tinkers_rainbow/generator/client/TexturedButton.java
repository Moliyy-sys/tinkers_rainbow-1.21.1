package org.moliyy.tinkers_rainbow.generator.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.client.GuiTextures;


public class TexturedButton extends Button {

    public static final ResourceLocation FALLBACK_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            TinkersRainbow.MODID, "textures/gui/widget/button.png");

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
