package org.moliyy.tinkers_rainbow.charger.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.moliyy.tinkers_rainbow.client.SideConfigModel;
import org.moliyy.tinkers_rainbow.client.SideConfigScreen;
import org.moliyy.tinkers_rainbow.charger.ChargerBlockEntity;
import org.moliyy.tinkers_rainbow.generator.client.TexturedButton;


public class ChargerConfigScreen extends SideConfigScreen {
    private final SideConfigModel model;
    private final List<ChargerFaceButton> sideButtons = new ArrayList<>();
    private final List<Component> sideTooltips = new ArrayList<>();
    private TexturedButton pushButton;
    private TexturedButton pullButton;

    public ChargerConfigScreen(SideConfigModel model) {
        super(Component.translatable(model.titleKey()));
        this.model = model;
    }

    @Override
    protected void buildWidgets() {
        this.sideButtons.clear();
        this.sideTooltips.clear();

        addFaceButton(1, 1, 0);
        addFaceButton(4, 0, 1);
        addFaceButton(2, 1, 1);
        addFaceButton(5, 2, 1);
        addFaceButton(0, 1, 2);
        addFaceButton(3, 2, 2);

        this.pushButton = new TexturedButton(this.leftPos + 30, this.topPos + 36, 46, 14,
                Component.empty(), b -> {
                    this.model.togglePush();
                });
        this.pullButton = new TexturedButton(this.leftPos + 90, this.topPos + 36, 46, 14,
                Component.empty(), b -> {
                    this.model.togglePull();
                });
        this.addRenderableWidget(this.pushButton);
        this.addRenderableWidget(this.pullButton);
    }

    private void addFaceButton(int face, int column, int row) {
        ChargerFaceButton button = new ChargerFaceButton(
                this.leftPos + 60 + column * 23, this.topPos + 66 + row * 20, 20, 18, face,
                b -> this.model.cycleSide(face));
        this.addRenderableWidget(button);
        this.sideButtons.add(button);
        this.sideTooltips.add(Component.empty());
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        refresh();
        super.render(graphics, mouseX, mouseY, partialTick);
        for (int i = 0; i < this.sideButtons.size(); i++) {
            if (this.sideButtons.get(i).isMouseOver(mouseX, mouseY)) {
                graphics.renderTooltip(this.font, this.sideTooltips.get(i), mouseX, mouseY);
                break;
            }
        }
    }

    private void refresh() {
        int packed = this.model.packedSides();
        for (int i = 0; i < this.sideButtons.size(); i++) {
            ChargerFaceButton button = this.sideButtons.get(i);
            int face = button.face();
            ChargerBlockEntity.SideMode mode =
                    ChargerBlockEntity.SideMode.byIndex((packed >> (face * 2)) & 0x3);
            button.setMode(mode);
            this.sideTooltips.set(i, Component.translatable(this.model.sideTooltipKey(),
                    Component.translatable(this.model.faceKey(face)),
                    Component.translatable(this.model.modeKey(mode.ordinal()))));
        }
        boolean pushOn = this.model.autoPush();
        boolean pullOn = this.model.autoPull();
        if (this.pushButton != null) {
            this.pushButton.setMessage(Component.translatable(this.model.pushKey(), onOff(pushOn)));
            this.pushButton.labelColor(pushOn ? 0xFF1F9B4A : 0xFF8C8C96);
        }
        if (this.pullButton != null) {
            this.pullButton.setMessage(Component.translatable(this.model.pullKey(), onOff(pullOn)));
            this.pullButton.labelColor(pullOn ? 0xFF1F9B4A : 0xFF8C8C96);
        }
    }

    private static Component onOff(boolean on) {
        return Component.translatable(on ? "gui.tinkers_rainbow.on" : "gui.tinkers_rainbow.off");
    }
}
