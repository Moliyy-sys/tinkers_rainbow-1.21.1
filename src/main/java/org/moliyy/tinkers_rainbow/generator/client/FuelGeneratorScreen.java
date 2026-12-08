package org.moliyy.tinkers_rainbow.generator.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import org.jetbrains.annotations.NotNull;
import org.moliyy.tinkers_rainbow.Config;
import org.moliyy.tinkers_rainbow.client.GuiTextures;
import org.moliyy.tinkers_rainbow.client.IconButton;
import org.moliyy.tinkers_rainbow.client.SideConfigModel;
import org.moliyy.tinkers_rainbow.client.SideConfigScreen;
import org.moliyy.tinkers_rainbow.generator.FuelGeneratorBlockEntity;
import org.moliyy.tinkers_rainbow.generator.FuelGeneratorMenu;
import org.moliyy.tinkers_rainbow.generator.FuelGeneratorPayload;


public class FuelGeneratorScreen extends AbstractContainerScreen<FuelGeneratorMenu> {

    private static final int THEME_BUTTON_SIZE = 16;
    private static final int THEME_BUTTON_RIGHT_OFFSET = 20;

    private final List<FaceConfigButton> sideButtons = new ArrayList<>();
    private final List<Component> sideTooltips = new ArrayList<>();
    private TexturedButton pushButton;
    private TexturedButton pullButton;

    public FuelGeneratorScreen(FuelGeneratorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 192;
        this.imageHeight = 256;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 1000;
    }

    private boolean darkTheme() {
        return GuiTextures.isDarkTheme();
    }

    @Override
    protected void init() {
        super.init();
        this.sideButtons.clear();
        this.sideTooltips.clear();
        // 齿轮按钮：打开独立的"侧向配置"界面
        // 齿轮放在主题按钮下方，避免被遮挡
        this.addRenderableWidget(new IconButton(this.leftPos + this.imageWidth - 22, this.topPos + 26, 16,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        "tinkers_rainbow", "textures/gui/widget/settings_gear.png"),
                b -> this.openConfig()));
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(GuiTextures.getGuiTexture("fuel_generator"),
                this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        // 4 个升级槽底框
        for (int i = 0; i < FuelGeneratorBlockEntity.UPGRADE_SLOTS; i++) {
            drawSlotFrame(guiGraphics, this.leftPos + 7, this.topPos + 93 + i * 18);
        }
    }


    /** 侧向配置界面的数据模型（读当前菜单同步值；写操作发原有网络包）。 */
    private final SideConfigModel configModel = new SideConfigModel() {
        @Override
        public int packedSides() {
            return menu.getMenuData(FuelGeneratorBlockEntity.DATA_SIDE_MODES);
        }

        @Override
        public boolean autoPush() {
            return menu.getMenuData(FuelGeneratorBlockEntity.DATA_AUTO_PUSH) != 0;
        }

        @Override
        public boolean autoPull() {
            return menu.getMenuData(FuelGeneratorBlockEntity.DATA_AUTO_PULL) != 0;
        }

        @Override
        public void cycleSide(int face) {
            PacketDistributor.sendToServer(new FuelGeneratorPayload(FuelGeneratorPayload.ACTION_CYCLE_SIDE, face));
        }

        @Override
        public void togglePush() {
            PacketDistributor.sendToServer(new FuelGeneratorPayload(FuelGeneratorPayload.ACTION_PUSH_ENERGY, 0));
        }

        @Override
        public void togglePull() {
            PacketDistributor.sendToServer(new FuelGeneratorPayload(FuelGeneratorPayload.ACTION_PULL_FLUID, 0));
        }

        @Override
        public String titleKey() {
            return "gui.tinkers_rainbow.fuel_generator.config.title";
        }

        @Override
        public String sideTooltipKey() {
            return "gui.tinkers_rainbow.fuel_generator.side.tooltip";
        }

        @Override
        public String pushKey() {
            return "gui.tinkers_rainbow.fuel_generator.push.state";
        }

        @Override
        public String pullKey() {
            return "gui.tinkers_rainbow.fuel_generator.pull.state";
        }

        @Override
        public String faceKey(int face) {
            return switch (face) {
                case 0 -> "gui.tinkers_rainbow.fuel_generator.side.down";
                case 1 -> "gui.tinkers_rainbow.fuel_generator.side.up";
                case 2 -> "gui.tinkers_rainbow.fuel_generator.side.north";
                case 3 -> "gui.tinkers_rainbow.fuel_generator.side.south";
                case 4 -> "gui.tinkers_rainbow.fuel_generator.side.west";
                default -> "gui.tinkers_rainbow.fuel_generator.side.east";
            };
        }

        @Override
        public String modeKey(int mode) {
            return switch (mode) {
                case 1 -> "gui.tinkers_rainbow.fuel_generator.side.input";
                case 2 -> "gui.tinkers_rainbow.fuel_generator.side.output";
                case 3 -> "gui.tinkers_rainbow.fuel_generator.side.both";
                default -> "gui.tinkers_rainbow.fuel_generator.side.none";
            };
        }
    };

    private void openConfig() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(new FuelGeneratorConfigScreen(this.configModel));
        }
    }

    private void drawSlotFrame(GuiGraphics guiGraphics, int x, int y) {
        boolean dark = darkTheme();
        guiGraphics.fill(x, y, x + 18, y + 18, dark ? 0xFF1A1A1E : 0xFF8F91A0);
        guiGraphics.fill(x + 1, y + 1, x + 17, y + 17, dark ? 0xFF2C2C33 : 0xFFC6C8D2);
    }

    @Override
    public void render(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderThemeButton(guiGraphics, mouseX, mouseY);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    /** 九宫格中的一个面按钮：列 0..2、行 0..2，格子 20x18，间距 2px。 */
    private void addFaceButton(int face, int column, int row) {
        FaceConfigButton button = new FaceConfigButton(
                this.leftPos + 36 + column * 23, this.topPos + 86 + row * 20, 20, 18, face,
                b -> PacketDistributor.sendToServer(
                        new FuelGeneratorPayload(FuelGeneratorPayload.ACTION_CYCLE_SIDE, face)));
        this.addRenderableWidget(button);
        this.sideButtons.add(button);
        this.sideTooltips.add(Component.empty());
    }

    private void updateActionButtons() {
        boolean pushOn = menu.getMenuData(FuelGeneratorBlockEntity.DATA_AUTO_PUSH) != 0;
        boolean pullOn = menu.getMenuData(FuelGeneratorBlockEntity.DATA_AUTO_PULL) != 0;
        if (this.pushButton != null) {
            this.pushButton.setMessage(Component.translatable(
                    "gui.tinkers_rainbow.fuel_generator.push.state",
                    Component.translatable(pushOn
                            ? "gui.tinkers_rainbow.fuel_generator.on"
                            : "gui.tinkers_rainbow.fuel_generator.off")));
            this.pushButton.labelColor(pushOn ? 0xFF1F9B4A : 0xFF8C8C96);
        }
        if (this.pullButton != null) {
            this.pullButton.setMessage(Component.translatable(
                    "gui.tinkers_rainbow.fuel_generator.pull.state",
                    Component.translatable(pullOn
                            ? "gui.tinkers_rainbow.fuel_generator.on"
                            : "gui.tinkers_rainbow.fuel_generator.off")));
            this.pullButton.labelColor(pullOn ? 0xFF1F9B4A : 0xFF8C8C96);
        }
    }

    private void updateSideButtons() {
        int packed = menu.getMenuData(FuelGeneratorBlockEntity.DATA_SIDE_MODES);
        for (int i = 0; i < this.sideButtons.size(); i++) {
            FaceConfigButton button = this.sideButtons.get(i);
            int face = button.face();
            FuelGeneratorBlockEntity.SideMode mode =
                    FuelGeneratorBlockEntity.SideMode.byIndex((packed >> (face * 2)) & 0x3);
            button.setMode(mode);
            Component faceName = Component.translatable(faceKey(face));
            this.sideTooltips.set(i, Component.translatable("gui.tinkers_rainbow.fuel_generator.side.tooltip",
                    faceName, Component.translatable(modeKey(mode))));
        }
    }

    private static String faceKey(int face) {
        return switch (face) {
            case 0 -> "gui.tinkers_rainbow.fuel_generator.side.down";
            case 1 -> "gui.tinkers_rainbow.fuel_generator.side.up";
            case 2 -> "gui.tinkers_rainbow.fuel_generator.side.north";
            case 3 -> "gui.tinkers_rainbow.fuel_generator.side.south";
            case 4 -> "gui.tinkers_rainbow.fuel_generator.side.west";
            default -> "gui.tinkers_rainbow.fuel_generator.side.east";
        };
    }

    private static String modeKey(FuelGeneratorBlockEntity.SideMode mode) {
        return switch (mode) {
            case NONE -> "gui.tinkers_rainbow.fuel_generator.mode.none";
            case FLUID_IN -> "gui.tinkers_rainbow.fuel_generator.mode.fluid";
            case ENERGY_OUT -> "gui.tinkers_rainbow.fuel_generator.mode.energy";
            case BOTH -> "gui.tinkers_rainbow.fuel_generator.mode.both";
        };
    }

    private static String modeShortKey(FuelGeneratorBlockEntity.SideMode mode) {
        return switch (mode) {
            case NONE -> "gui.tinkers_rainbow.fuel_generator.mode.short.none";
            case FLUID_IN -> "gui.tinkers_rainbow.fuel_generator.mode.short.fluid";
            case ENERGY_OUT -> "gui.tinkers_rainbow.fuel_generator.mode.short.energy";
            case BOTH -> "gui.tinkers_rainbow.fuel_generator.mode.short.both";
        };
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        boolean dark = darkTheme();
        int textColor = dark ? 0xFFE6E6EC : 0xFF2B2B33;
        int mutedColor = dark ? 0xFF9A9AA6 : 0xFF5C5C66;

        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, textColor, false);

        int fluid = menu.getMenuData(FuelGeneratorBlockEntity.DATA_FLUID);
        int energy = menu.getMenuData(FuelGeneratorBlockEntity.DATA_ENERGY);
        int temperature = menu.getMenuData(FuelGeneratorBlockEntity.DATA_TEMPERATURE);
        int generated = menu.getMenuData(FuelGeneratorBlockEntity.DATA_GENERATED);
        guiGraphics.drawString(this.font, Component.translatable(
                "gui.tinkers_rainbow.fuel_generator.fluid", fluid), 8, 18, textColor, false);
        guiGraphics.drawString(this.font, Component.translatable(
                "gui.tinkers_rainbow.fuel_generator.temperature", temperature), 8, 30, textColor, false);
        guiGraphics.drawString(this.font, Component.translatable(
                "gui.tinkers_rainbow.fuel_generator.energy", energy), 8, 42, textColor, false);
        guiGraphics.drawString(this.font, Component.translatable(
                "gui.tinkers_rainbow.fuel_generator.generated", generated), 8, 54, mutedColor, false);

        // 燃料输入槽（竖直燃料罐）与电量槽（竖直能量罐）
        // 显示刻度：燃料 10 万 mB、能量 100 万 FE 视为满格（数值仍以文字为准）
        renderVerticalGauge(guiGraphics, 104, 92, 18, 72, (float) (fluid / 100000.0D),
                0xFF09B4C6, 0xFF09BFD5);
        renderVerticalGauge(guiGraphics, 126, 92, 18, 72, (float) (energy / 1000000.0D),
                0xFFC10F09, 0xFFDB110A);
        if (generated > 0) {
            guiGraphics.fill(126, 92, 144, 94, 0xFFE00B6B);
        }
    }

    /** 竖直液/能量罐：从底部向上填充。 */
    private void renderVerticalGauge(GuiGraphics guiGraphics, int x, int y, int width, int height,
                                     float ratio, int darkColor, int lightColor) {
        int innerHeight = height - 2;
        int filled = (int) (innerHeight * Math.max(0.0F, Math.min(1.0F, ratio)));
        if (filled <= 0) {
            return;
        }
        guiGraphics.fill(x + 1, y + 1 + innerHeight - filled, x + width - 1, y + 1 + innerHeight,
                darkTheme() ? darkColor : lightColor);
    }

    // ------------------------------------------------------------------
    // 主题切换按钮
    // ------------------------------------------------------------------

    private int themeButtonX() {
        return this.leftPos + this.imageWidth - THEME_BUTTON_RIGHT_OFFSET;
    }

    private int themeButtonY() {
        return this.topPos + 4;
    }

    private boolean isOverThemeButton(double mouseX, double mouseY) {
        int x = themeButtonX();
        int y = themeButtonY();
        return mouseX >= x && mouseX < x + THEME_BUTTON_SIZE
                && mouseY >= y && mouseY < y + THEME_BUTTON_SIZE;
    }

    private void renderThemeButton(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int x = themeButtonX();
        int y = themeButtonY();
        boolean dark = darkTheme();
        guiGraphics.fill(x, y, x + THEME_BUTTON_SIZE, y + THEME_BUTTON_SIZE, 0xFF000000);
        guiGraphics.fill(x + 1, y + 1, x + THEME_BUTTON_SIZE - 1, y + THEME_BUTTON_SIZE - 1,
                dark ? 0xFF23232E : 0xFFE2E2EA);
        if (dark) {
            guiGraphics.fill(x + 5, y + 3, x + 12, y + 13, 0xFFEDEDFF);
            guiGraphics.fill(x + 3, y + 5, x + 12, y + 11, 0xFFEDEDFF);
            guiGraphics.fill(x + 8, y + 2, x + 14, y + 9, 0xFF23232E);
        } else {
            guiGraphics.fill(x + 6, y + 6, x + 10, y + 10, 0xFFFFC93A);
            guiGraphics.fill(x + 7, y + 3, x + 9, y + 5, 0xFFFFC93A);
            guiGraphics.fill(x + 7, y + 11, x + 9, y + 13, 0xFFFFC93A);
            guiGraphics.fill(x + 3, y + 7, x + 5, y + 9, 0xFFFFC93A);
            guiGraphics.fill(x + 11, y + 7, x + 13, y + 9, 0xFFFFC93A);
        }
        if (isOverThemeButton(mouseX, mouseY)) {
            guiGraphics.renderTooltip(this.font,
                    Component.translatable("gui.tinkers_rainbow.theme.toggle"), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isOverThemeButton(mouseX, mouseY)) {
            toggleTheme();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void toggleTheme() {
        boolean dark = !darkTheme();
        try {
            Config.COMMON.useDarkGui.set(dark);
            Config.SPEC.save();
        } catch (Throwable ignored) {
            // 配置未加载时保持旧主题
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.translatable(
                    "gui.tinkers_rainbow.theme.changed",
                    Component.translatable(dark
                            ? "gui.tinkers_rainbow.theme.dark"
                            : "gui.tinkers_rainbow.theme.light")), true);
        }
    }
}
