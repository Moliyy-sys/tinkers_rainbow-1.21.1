package org.moliyy.tinkers_rainbow.vending.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.client.GuiTextures;
import org.moliyy.tinkers_rainbow.generator.client.TexturedButton;
import org.moliyy.tinkers_rainbow.vending.VendingCommandPayload;

/**
 * 售卖机交易表编辑界面（只给 OP 用，服务端命令会再做权限校验）。
 * 目前是占位布局：两个输入框 + 几个自绘按钮，方便你把美术资源按位置替换。
 */
public class VendingEditScreen extends Screen {
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(
            TinkersRainbow.MODID, "textures/gui/vending_edit.png");
    private static final int WIDTH = 176;
    private static final int HEIGHT = 152;

    private int leftPos;
    private int topPos;
    private EditBox entryBox;
    private EditBox priceBox;

    public VendingEditScreen() {
        super(Component.translatable("gui.tinkers_rainbow.vending.edit.title"));
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - WIDTH) / 2;
        this.topPos = (this.height - HEIGHT) / 2;

        this.entryBox = new EditBox(this.font, this.leftPos + 8, this.topPos + 22, 160, 18,
                Component.translatable("gui.tinkers_rainbow.vending.edit.entry"));
        this.entryBox.setMaxLength(128);
        this.entryBox.setValue("tconstruct:manyullyn_ingot");
        this.addRenderableWidget(this.entryBox);

        this.priceBox = new EditBox(this.font, this.leftPos + 8, this.topPos + 48, 60, 18,
                Component.translatable("gui.tinkers_rainbow.vending.edit.price"));
        this.priceBox.setMaxLength(6);
        this.priceBox.setValue("50");
        this.addRenderableWidget(this.priceBox);

        addButton("add_buy", 8, 86, () -> send("tinkers_rainbow vending add-buy " + id() + " " + price()));
        addButton("add_sell", 92, 86, () -> send("tinkers_rainbow vending add-sell " + id() + " " + price()));
        addButton("remove_buy", 8, 106, () -> send("tinkers_rainbow vending remove-buy " + id()));
        addButton("remove_sell", 92, 106, () -> send("tinkers_rainbow vending remove-sell " + id()));
        addButton("reset", 8, 126, () -> send("tinkers_rainbow vending reset"));
        addButton("done", 92, 126, this::onClose);
    }

    private String id() {
        String value = this.entryBox.getValue().trim();
        return value.isEmpty() ? "minecraft:stone" : value;
    }

    private String price() {
        String value = this.priceBox.getValue().trim();
        return value.matches("\\d+") ? value : "1";
    }

    private void send(String command) {
        PacketDistributor.sendToServer(new VendingCommandPayload(command));
    }

    private void addButton(String key, int x, int y, Runnable action) {
        this.addRenderableWidget(new TexturedButton(this.leftPos + x, this.topPos + y, 76, 16,
                Component.translatable("gui.tinkers_rainbow.vending.edit." + key), b -> action.run()));
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xC0101010);
        boolean dark = GuiTextures.isDarkTheme();
        graphics.fill(this.leftPos, this.topPos, this.leftPos + WIDTH, this.topPos + HEIGHT,
                dark ? 0xFF0E0E12 : 0xFF5A5A5A);
        graphics.fill(this.leftPos + 1, this.topPos + 1, this.leftPos + WIDTH - 1, this.topPos + HEIGHT - 1,
                dark ? 0xFF1C1C22 : 0xFFC6C6C6);
        graphics.drawString(this.font, this.title, this.leftPos + 8, this.topPos + 6,
                dark ? 0xFFE6E6EC : 0xFF2B2B33, false);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(this.font, Component.translatable("gui.tinkers_rainbow.vending.edit.hint"),
                this.leftPos + 8, this.topPos + 70, dark ? 0xFF9A9AA6 : 0xFF5C5C66, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
