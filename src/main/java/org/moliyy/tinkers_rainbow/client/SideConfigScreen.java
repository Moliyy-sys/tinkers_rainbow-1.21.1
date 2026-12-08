package org.moliyy.tinkers_rainbow.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

/**
 * "侧向配置"窗口的公共外壳：只负责画面板与标题，
 * 具体按钮由各机器子类用自己的自绘控件（ChargerFaceButton / FaceConfigButton / TexturedButton）摆进来。
 */
public abstract class SideConfigScreen extends Screen {
    public static final int WIDTH = 176;
    public static final int HEIGHT = 166;

    protected int leftPos;
    protected int topPos;

    protected SideConfigScreen(Component title) {
        super(title);
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - WIDTH) / 2;
        this.topPos = (this.height - HEIGHT) / 2;
        buildWidgets();
    }

    /** 子类在这里创建自己的按钮。 */
    protected abstract void buildWidgets();

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xC0101010);
        graphics.fill(this.leftPos, this.topPos, this.leftPos + WIDTH, this.topPos + HEIGHT, 0xE0101014);
        graphics.fill(this.leftPos + 1, this.topPos + 1, this.leftPos + WIDTH - 1,
                this.topPos + HEIGHT - 1, 0xE01C1C22);
        graphics.drawString(this.font, this.title, this.leftPos + 8, this.topPos + 6, 0xFFE6E6EC, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
