package org.moliyy.tinkers_rainbow.charger.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import org.jetbrains.annotations.NotNull;
import org.moliyy.tinkers_rainbow.Config;
import org.moliyy.tinkers_rainbow.charger.ChargerBlockEntity;
import org.moliyy.tinkers_rainbow.charger.ChargerMenu;
import org.moliyy.tinkers_rainbow.charger.ChargerPayload;
import org.moliyy.tinkers_rainbow.client.GuiTextures;
import org.moliyy.tinkers_rainbow.client.IconButton;
import org.moliyy.tinkers_rainbow.client.SideConfigModel;
import org.moliyy.tinkers_rainbow.client.SideConfigScreen;
import org.moliyy.tinkers_rainbow.generator.client.TexturedButton;

/**
 * 充能器界面：数值、充能槽、能量罐，右侧是六面配置九宫格和主动输出/主动输入开关
 * （布局与燃液发电仓一致）。
 */
public class ChargerScreen extends AbstractContainerScreen<ChargerMenu> {

    // 与 GUI 贴图上的能量罐内框对齐（贴图外框 32,66 18x72，内框 33,67 16x70）
    private static final int GAUGE_X = 33;
    private static final int GAUGE_Y = 67;
    private static final int GAUGE_WIDTH = 16;
    private static final int GAUGE_HEIGHT = 70;

    private static final int THEME_BUTTON_SIZE = 16;
    private static final int THEME_BUTTON_RIGHT_OFFSET = 20;

    private final List<ChargerFaceButton> sideButtons = new ArrayList<>();
    private final List<Component> sideTooltips = new ArrayList<>();
    private TexturedButton pushButton;
    private TexturedButton pullButton;

    public ChargerScreen(ChargerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 192;
        this.imageHeight = 256;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 1000;
    }


    /** 侧向配置界面的数据模型（读当前菜单同步值；写操作发原有网络包）。 */
    private final SideConfigModel configModel = new SideConfigModel() {
        @Override
        public int packedSides() {
            return menu.getMenuData(ChargerBlockEntity.DATA_SIDE_MODES);
        }

        @Override
        public boolean autoPush() {
            return menu.getMenuData(ChargerBlockEntity.DATA_AUTO_PUSH) != 0;
        }

        @Override
        public boolean autoPull() {
            return menu.getMenuData(ChargerBlockEntity.DATA_AUTO_PULL) != 0;
        }

        @Override
        public void cycleSide(int face) {
            PacketDistributor.sendToServer(new ChargerPayload(ChargerPayload.ACTION_CYCLE_SIDE, face));
        }

        @Override
        public void togglePush() {
            PacketDistributor.sendToServer(new ChargerPayload(ChargerPayload.ACTION_TOGGLE_PUSH, 0));
        }

        @Override
        public void togglePull() {
            PacketDistributor.sendToServer(new ChargerPayload(ChargerPayload.ACTION_TOGGLE_PULL, 0));
        }

        @Override
        public String titleKey() {
            return "gui.tinkers_rainbow.charger.config.title";
        }

        @Override
        public String sideTooltipKey() {
            return "gui.tinkers_rainbow.charger.side.tooltip";
        }

        @Override
        public String pushKey() {
            return "gui.tinkers_rainbow.charger.push.state";
        }

        @Override
        public String pullKey() {
            return "gui.tinkers_rainbow.charger.pull.state";
        }

        @Override
        public String faceKey(int face) {
            return switch (face) {
                case 0 -> "gui.tinkers_rainbow.charger.side.down";
                case 1 -> "gui.tinkers_rainbow.charger.side.up";
                case 2 -> "gui.tinkers_rainbow.charger.side.north";
                case 3 -> "gui.tinkers_rainbow.charger.side.south";
                case 4 -> "gui.tinkers_rainbow.charger.side.west";
                default -> "gui.tinkers_rainbow.charger.side.east";
            };
        }

        @Override
        public String modeKey(int mode) {
            return switch (mode) {
                case 1 -> "gui.tinkers_rainbow.charger.side.input";
                case 2 -> "gui.tinkers_rainbow.charger.side.output";
                case 3 -> "gui.tinkers_rainbow.charger.side.both";
                default -> "gui.tinkers_rainbow.charger.side.none";
            };
        }
    };

    private void openConfig() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(new ChargerConfigScreen(this.configModel));
        }
    }

    private boolean darkTheme() {
        return GuiTextures.isDarkTheme();
    }

    @Override
    protected void init() {
        super.init();
        this.sideButtons.clear();
        this.sideTooltips.clear();
        // 齿轮按钮：打开独立的"侧向配置"界面（六面配置 + 主动输入/输出）
        // 齿轮放在主题按钮下方，避免被遮挡
        this.addRenderableWidget(new IconButton(this.leftPos + this.imageWidth - 22, this.topPos + 26, 16,
                ResourceLocation.fromNamespaceAndPath("tinkers_rainbow", "textures/gui/widget/settings_gear.png"),
                b -> this.openConfig()));
    }

    /** 九宫格中的一个面按钮：列 0..2、行 0..2，格子 20x18，间距 3/2px。 */
    private void addFaceButton(int face, int column, int row) {
        ChargerFaceButton button = new ChargerFaceButton(
                this.leftPos + 60 + column * 23, this.topPos + 66 + row * 20, 20, 18, face,
                b -> PacketDistributor.sendToServer(new ChargerPayload(ChargerPayload.ACTION_CYCLE_SIDE, face)));
        this.addRenderableWidget(button);
        this.sideButtons.add(button);
        this.sideTooltips.add(Component.empty());
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(GuiTextures.getGuiTexture("charger"),
                this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        int capacity = Math.max(1, Config.COMMON.chargerCapacity.get());
        int energy = menu.getMenuData(ChargerBlockEntity.DATA_ENERGY);
        renderVerticalGauge(guiGraphics, this.leftPos + GAUGE_X, this.topPos + GAUGE_Y,
                GAUGE_WIDTH, GAUGE_HEIGHT, energy / (float) capacity);
    }

    /** 竖直能量罐：从底部向上填充，红色系（和工具的 FE 条同色）。 */
    private void renderVerticalGauge(GuiGraphics guiGraphics, int x, int y, int width, int height, float ratio) {
        int innerHeight = height - 2;
        int filled = (int) (innerHeight * Math.max(0.0F, Math.min(1.0F, ratio)));
        if (filled <= 0) {
            return;
        }
        int color = darkTheme() ? 0xFFC10F09 : 0xFFDB110A;
        guiGraphics.fill(x + 1, y + 1 + innerHeight - filled, x + width - 1, y + 1 + innerHeight, color);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        boolean dark = darkTheme();
        int textColor = dark ? 0xFFE6E6EC : 0xFF2B2B33;
        int mutedColor = dark ? 0xFF9A9AA6 : 0xFF5C5C66;

        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, textColor, false);

        int capacity = Math.max(1, Config.COMMON.chargerCapacity.get());
        int energy = menu.getMenuData(ChargerBlockEntity.DATA_ENERGY);
        int itemEnergy = menu.getMenuData(ChargerBlockEntity.DATA_ITEM_ENERGY);
        int itemMax = menu.getMenuData(ChargerBlockEntity.DATA_ITEM_MAX);
        int rate = menu.getMenuData(ChargerBlockEntity.DATA_RATE);

        guiGraphics.drawString(this.font, Component.translatable(
                "gui.tinkers_rainbow.charger.energy", energy, capacity), 8, 18, textColor, false);
        guiGraphics.drawString(this.font, itemMax > 0
                ? Component.translatable("gui.tinkers_rainbow.charger.item", itemEnergy, itemMax)
                : Component.translatable("gui.tinkers_rainbow.charger.item.empty"), 8, 30, textColor, false);
        guiGraphics.drawString(this.font, Component.translatable(
                "gui.tinkers_rainbow.charger.rate", rate), 8, 42, mutedColor, false);
        guiGraphics.drawString(this.font, Component.translatable(
                "gui.tinkers_rainbow.charger.hint"), 8, 54, mutedColor, false);
    }

    @Override
    public void render(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderThemeButton(guiGraphics, mouseX, mouseY);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    private void updateSideButtons() {
        int packed = menu.getMenuData(ChargerBlockEntity.DATA_SIDE_MODES);
        for (int i = 0; i < this.sideButtons.size(); i++) {
            ChargerFaceButton button = this.sideButtons.get(i);
            int face = button.face();
            ChargerBlockEntity.SideMode mode =
                    ChargerBlockEntity.SideMode.byIndex((packed >> (face * 2)) & 0x3);
            button.setMode(mode);
            this.sideTooltips.set(i, Component.translatable("gui.tinkers_rainbow.charger.side.tooltip",
                    Component.translatable(faceKey(face)), Component.translatable(modeKey(mode))));
        }
    }

    private void updateActionButtons() {
        boolean pushOn = menu.getMenuData(ChargerBlockEntity.DATA_AUTO_PUSH) != 0;
        boolean pullOn = menu.getMenuData(ChargerBlockEntity.DATA_AUTO_PULL) != 0;
        if (this.pushButton != null) {
            this.pushButton.setMessage(Component.translatable("gui.tinkers_rainbow.charger.push.state",
                    Component.translatable(pushOn ? "gui.tinkers_rainbow.on" : "gui.tinkers_rainbow.off")));
            this.pushButton.labelColor(pushOn ? 0xFF1F9B4A : 0xFF8C8C96);
        }
        if (this.pullButton != null) {
            this.pullButton.setMessage(Component.translatable("gui.tinkers_rainbow.charger.pull.state",
                    Component.translatable(pullOn ? "gui.tinkers_rainbow.on" : "gui.tinkers_rainbow.off")));
            this.pullButton.labelColor(pullOn ? 0xFF1F9B4A : 0xFF8C8C96);
        }
    }

    private static String faceKey(int face) {
        return switch (face) {
            case 0 -> "gui.tinkers_rainbow.charger.side.down";
            case 1 -> "gui.tinkers_rainbow.charger.side.up";
            case 2 -> "gui.tinkers_rainbow.charger.side.north";
            case 3 -> "gui.tinkers_rainbow.charger.side.south";
            case 4 -> "gui.tinkers_rainbow.charger.side.west";
            default -> "gui.tinkers_rainbow.charger.side.east";
        };
    }

    private static String modeKey(ChargerBlockEntity.SideMode mode) {
        return switch (mode) {
            case NONE -> "gui.tinkers_rainbow.charger.side.none";
            case INPUT -> "gui.tinkers_rainbow.charger.side.input";
            case OUTPUT -> "gui.tinkers_rainbow.charger.side.output";
            case BOTH -> "gui.tinkers_rainbow.charger.side.both";
        };
    }

    // ------------------------------------------------------------------
    // 主题切换按钮（与燃液发电仓一致）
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
