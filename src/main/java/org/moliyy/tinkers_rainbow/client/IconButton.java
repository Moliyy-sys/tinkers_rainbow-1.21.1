package org.moliyy.tinkers_rainbow.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** 只画贴图、不带文字的小图标按钮。 */
public class IconButton extends Button {
    private final ResourceLocation texture;

    public IconButton(int x, int y, int size, ResourceLocation texture, OnPress onPress) {
        super(x, y, size, size, Component.empty(), onPress, DEFAULT_NARRATION);
        this.texture = texture;
    }

    @Override
    protected void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.blit(this.texture, getX(), getY(), 0, 0, getWidth(), getHeight(), getWidth(), getHeight());
        if (isHoveredOrFocused()) {
            graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x33FFFFFF);
        }
    }
}
