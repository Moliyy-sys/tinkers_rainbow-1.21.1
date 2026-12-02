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
        renderSortButtons(guiGraphics, mouseX, mouseY);
        renderStackLimitTooltip(guiGraphics, mouseX, mouseY);
        renderSearchDimming(guiGraphics);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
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

    /** 悬停物品槽时显示“数量 / 单格上限”。 */
    private void renderStackLimitTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        var slot = this.getSlotUnderMouse();
        if (slot == null || !slot.hasItem() || slot.index >= BlueSteelCrateBlockEntity.SLOT_COUNT) {
            return;
        }
        if (!(this.menu.getBlockEntity() instanceof BlueSteelCrateBlockEntity crate)) {
            return;
        }
        int max = crate.getMaxStackSize();
        var text = net.minecraft.network.chat.Component.literal(slot.getItem().getCount() + " / " + max);
        guiGraphics.renderTooltip(this.font, text, mouseX, mouseY);
    }

    private static final int SORT_BUTTON_X = 2;
    private static final int SORT_BUTTON_Y = 150;
    private static final int SORT_BUTTON_STEP = 22;

    private static final String[] SORT_LABEL_KEYS = {
            "gui.tinkers_rainbow.crate.sort_by_name",
            "gui.tinkers_rainbow.crate.sort_by_quantity",
            "gui.tinkers_rainbow.crate.sort_by_tag",
            "gui.tinkers_rainbow.crate.compact"
    };

    /** 左侧升级槽下方的排序/整理按钮。 */
    private void renderSortButtons(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        for (int i = 0; i < SORT_LABEL_KEYS.length; i++) {
            int x = this.leftPos + SORT_BUTTON_X;
            int y = this.topPos + SORT_BUTTON_Y + i * SORT_BUTTON_STEP;
            boolean hovered = mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18;
            guiGraphics.fill(x, y, x + 18, y + 18, hovered ? 0xFF5A6274 : 0xFF3A3F4B);
            guiGraphics.fill(x + 1, y + 1, x + 17, y + 17, hovered ? 0xFF4A5162 : 0xFF2C303A);
            var font = this.font;
            var label = net.minecraft.network.chat.Component.translatable(SORT_LABEL_KEYS[i]);
            int textX = x + (18 - font.width(label)) / 2;
            int textY = y + (18 - 8) / 2;
            guiGraphics.drawString(font, label, textX, textY, 0xFFE8ECF5, false);
        }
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
        if (button == 0) {
            for (int i = 0; i < SORT_LABEL_KEYS.length; i++) {
                int x = this.leftPos + SORT_BUTTON_X;
                int y = this.topPos + SORT_BUTTON_Y + i * SORT_BUTTON_STEP;
                if (mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18) {
                    net.neoforged.neoforge.network.PacketDistributor.sendToServer(
                            new org.moliyy.tinkers_rainbow.crate.CrateSortPayload(i));
                    return true;
                }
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
