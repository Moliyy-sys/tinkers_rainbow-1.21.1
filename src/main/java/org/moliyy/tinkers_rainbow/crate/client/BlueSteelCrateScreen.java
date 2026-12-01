package org.moliyy.tinkers_rainbow.crate.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.moliyy.tinkers_rainbow.Config;
import org.moliyy.tinkers_rainbow.client.GuiTextures;
import org.moliyy.tinkers_rainbow.crate.BlueSteelCrateBlockEntity;
import org.moliyy.tinkers_rainbow.crate.BlueSteelCrateMenu;
import org.moliyy.tinkers_rainbow.crate.CrateTogglePayload;

/** 蓝钢板条箱 GUI：156 格，支持亮色/暗色主题切换。 */
public class BlueSteelCrateScreen extends AbstractContainerScreen<BlueSteelCrateMenu> {

    private static final int THEME_BUTTON_SIZE = 16;

    private EditBox searchBox;
    private final Map<Item, String[]> searchCache = new HashMap<>();
    private String lastQuery = "";

    public BlueSteelCrateScreen(BlueSteelCrateMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 270;
        this.imageHeight = 341;
        this.titleLabelX = 8;
        this.titleLabelY = 1000;
        this.inventoryLabelY = 1000;
    }

    private boolean darkTheme() {
        return GuiTextures.isDarkTheme();
    }

    @Override
    protected void init() {
        super.init();
        this.searchBox = new EditBox(this.font, this.leftPos + 8, this.topPos + 4, this.imageWidth - 16, 14,
                Component.translatable("gui.tinkers_rainbow.blue_steel_crate.search"));
        this.searchBox.setMaxLength(64);
        this.searchBox.setBordered(false);
        this.searchBox.setResponder(text -> this.lastQuery = text == null ? "" : text.trim().toLowerCase());
        this.searchBox.setValue("");
        this.addRenderableWidget(this.searchBox);
    }

    /** 是否匹配搜索词：物品 id / 中文名 / 英文名 / 拼音 / 首字母。 */
    private boolean matches(ItemStack stack) {
        if (this.lastQuery.isEmpty()) {
            return true;
        }
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        String[] cache = this.searchCache.get(item);
        if (cache == null) {
            String name = stack.getHoverName().getString();
            ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
            cache = new String[]{
                    name.toLowerCase(),
                    id.toString().toLowerCase(),
                    PinyinHelper.toPinyin(name),
                    PinyinHelper.toInitials(name)
            };
            this.searchCache.put(item, cache);
        }
        String query = this.lastQuery;
        if (query.startsWith("#")) {
            return cache[1].contains(query.substring(1));
        }
        for (String candidate : cache) {
            if (!candidate.isEmpty() && candidate.contains(query)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        // 贴图不是 256x256，使用带贴图尺寸的 blit 保证 1:1 显示
        guiGraphics.blit(GuiTextures.getGuiTexture("blue_steel_crate"),
                this.leftPos, this.topPos, this.imageWidth, this.imageHeight,
                0.0F, 0.0F, this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderThemeButton(guiGraphics, mouseX, mouseY);
        renderSearchDimming(guiGraphics);
        renderUpgradeToggles(guiGraphics);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    /** 升级槽右下角的开关指示：绿色=启用，红色=关闭（点击/右键可切换）。 */
    private void renderUpgradeToggles(GuiGraphics guiGraphics) {
        int mask = this.menu.getToggleMask();
        for (int i = 0; i < BlueSteelCrateBlockEntity.UPGRADE_SLOTS; i++) {
            int index = BlueSteelCrateBlockEntity.SLOT_COUNT + i;
            if (index >= this.menu.slots.size()) {
                break;
            }
            var slot = this.menu.slots.get(index);
            if (slot == null || slot.getItem().isEmpty()) {
                continue;
            }
            boolean disabled = (mask & (1 << i)) != 0;
            int x = this.leftPos + slot.x + 10;
            int y = this.topPos + slot.y + 10;
            guiGraphics.fill(x, y, x + 6, y + 6, 0xFF000000);
            guiGraphics.fill(x + 1, y + 1, x + 5, y + 5, disabled ? 0xFFD64545 : 0xFF3FBF5F);
        }
    }

    /** 搜索时把不匹配的槽位压暗，方便快速定位。 */
    private void renderSearchDimming(GuiGraphics guiGraphics) {
        if (this.lastQuery.isEmpty()) {
            return;
        }
        for (int i = 0; i < BlueSteelCrateBlockEntity.SLOT_COUNT && i < this.menu.slots.size(); i++) {
            var slot = this.menu.slots.get(i);
            if (slot == null || this.matches(slot.getItem())) {
                continue;
            }
            guiGraphics.fill(this.leftPos + slot.x, this.topPos + slot.y,
                    this.leftPos + slot.x + 16, this.topPos + slot.y + 16, 0x99000000);
        }
    }

    private int themeButtonX() {
        // 右上角被 13 列槽位占满，主题按钮放在右下角空白处
        return this.leftPos + this.imageWidth - 20;
    }

    private int themeButtonY() {
        return this.topPos + this.imageHeight - 23;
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
        if (button == 1 && this.getSlotUnderMouse() != null) {
            int index = this.menu.slots.indexOf(this.getSlotUnderMouse());
            int upgradeStart = BlueSteelCrateBlockEntity.SLOT_COUNT;
            int upgradeEnd = upgradeStart + BlueSteelCrateBlockEntity.UPGRADE_SLOTS;
            if (index >= upgradeStart && index < upgradeEnd
                    && !this.menu.slots.get(index).getItem().isEmpty()) {
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(
                        new CrateTogglePayload(index - upgradeStart));
                return true;
            }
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
