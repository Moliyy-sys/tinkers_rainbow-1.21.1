package org.moliyy.tinkers_rainbow.vending.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.moliyy.tinkers_rainbow.generator.client.TexturedButton;
import org.moliyy.tinkers_rainbow.vending.VendingClientData;
import org.moliyy.tinkers_rainbow.vending.VendingMenu;
import org.moliyy.tinkers_rainbow.vending.VendingPayloads;

import java.util.List;

/** 自动售卖机界面：顶部「买 / 卖」两个自绘标签切换页面。 */
public class VendingScreen extends AbstractContainerScreen<VendingMenu> {
    private static final int WIDTH = 176;
    private static final int HEIGHT = 222;
    private static final int COLUMNS = 2;
    private static final int ROWS = 5;
    private static final int PAGE_SIZE = COLUMNS * ROWS;
    private static final int ROW_HEIGHT = 20;
    private static final int ITEM_X = 9;
    private static final int COLUMN_PITCH = 84;
    private static final int ITEM_PADDING_Y = 1;
    private static final int LIST_TOP = 40;

    private boolean sellPage;
    /** 两个标签的可点区域：x, y, w, h */
    private final int[][] tabRects = new int[][]{{0, 0, 0, 0}, {0, 0, 0, 0}};
    private int page;
    private AbstractWidget buyTab;
    private AbstractWidget sellTab;
    private AbstractWidget prevButton;
    private AbstractWidget nextButton;
    private AbstractWidget sellAllButton;

    public VendingScreen(VendingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = WIDTH;
        this.imageHeight = HEIGHT;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelY = 174;
    }

    @Override
    protected void init() {
        super.init();
        // 标签直接用贴图（购买/收购），这里只做点击区域与文字，不再叠加按钮贴图
        this.tabRects[0] = new int[]{this.leftPos + 7, this.topPos + 21, 58, 15};
        this.tabRects[1] = new int[]{this.leftPos + 71, this.topPos + 21, 58, 15};
        this.prevButton = new TexturedButton(this.leftPos + 111, this.topPos + 3, 12, 12,
                Component.literal("<"), b -> {
                    if (this.page > 0) {
                        this.page--;
                    }
                });
        this.nextButton = new TexturedButton(this.leftPos + 125, this.topPos + 3, 12, 12,
                Component.literal(">"), b -> {
                    if (this.page < maxPage()) {
                        this.page++;
                    }
                });
        // 出售按钮放在标签行右侧（标签占 7..132，右侧 136..172 是空的）
        this.sellAllButton = new TexturedButton(this.leftPos + 131, this.topPos + 21, 41, 15,
                Component.translatable("gui.tinkers_rainbow.vending.sell_short"),
                b -> PacketDistributor.sendToServer(new VendingPayloads.SellPayload()));
        this.addRenderableWidget(this.prevButton);
        // OP 才能看到编辑按钮
        if (this.minecraft != null && this.minecraft.player != null
                && this.minecraft.player.hasPermissions(2)) {
            this.addRenderableWidget(net.minecraft.client.gui.components.Button
                    .builder(Component.translatable("gui.tinkers_rainbow.vending.edit.short"),
                            b -> this.minecraft.setScreen(new VendingEditScreen()))
                    .bounds(this.leftPos + 139, this.topPos + 3, 19, 12)
                    .build());
        }
        this.addRenderableWidget(this.nextButton);
        this.addRenderableWidget(this.sellAllButton);
        refreshTabs();
    }

    private void refreshTabs() {
        this.prevButton.visible = !this.sellPage;
        this.nextButton.visible = !this.sellPage;
        this.sellAllButton.visible = this.sellPage;
    }

    private int maxPage() {
        int offers = VendingClientData.items().size();
        return Math.max(0, (offers - 1) / PAGE_SIZE);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(org.moliyy.tinkers_rainbow.client.GuiTextures.getGuiTexture("vending"),
                this.leftPos, this.topPos, 0, 0, WIDTH, HEIGHT);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        boolean dark = org.moliyy.tinkers_rainbow.client.GuiTextures.isDarkTheme();
        int text = dark ? 0xFFE6E6EC : 0xFF2B2B33;
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, text, false);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        drawTabs(graphics);

        if (this.sellPage) {
            renderSellPage(graphics, mouseX, mouseY);
        } else {
            renderBuyPage(graphics, mouseX, mouseY);
        }
    }

    private void renderBuyPage(GuiGraphics graphics, int mouseX, int mouseY) {
        List<ItemStack> items = VendingClientData.items();
        List<Integer> prices = VendingClientData.prices();
        int start = this.page * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE && start + i < items.size(); i++) {
            int col = i % COLUMNS;
            int row = i / COLUMNS;
            int x = this.leftPos + ITEM_X + col * COLUMN_PITCH;
            int y = this.topPos + LIST_TOP + row * ROW_HEIGHT + ITEM_PADDING_Y + 1;
            graphics.renderItem(items.get(start + i), x, y);
            graphics.drawString(this.font, String.valueOf(prices.get(start + i)), x + 19, y + 4,
                    0xFFF0C040, false);
            if (mouseX >= x && mouseX < x + 76 && mouseY >= y && mouseY < y + ROW_HEIGHT - 2) {
                graphics.renderTooltip(this.font, Component.translatable(
                        "gui.tinkers_rainbow.vending.offer", items.get(start + i).getHoverName(),
                        prices.get(start + i)), mouseX, mouseY);
            }
        }
    }

    private void renderSellPage(GuiGraphics graphics, int mouseX, int mouseY) {
        List<ItemStack> icons = VendingClientData.sellIcons();
        List<String> names = VendingClientData.sellNames();
        List<Integer> prices = VendingClientData.sellPrices();
        int start = this.page * (ROWS * 2);
        int index = 0;
        for (int i = start; i < icons.size() && index < ROWS * 2; i++, index++) {
            int col = index % 2;
            int row = index / 2;
            int x = this.leftPos + ITEM_X + col * COLUMN_PITCH;
            int y = this.topPos + LIST_TOP + row * ROW_HEIGHT + ITEM_PADDING_Y + 1;
            ItemStack icon = icons.get(i);
            if (icon.isEmpty() || icon.is(net.minecraft.world.item.Items.BARRIER)) {
                icon = new ItemStack(org.moliyy.tinkers_rainbow.items.RainbowItems.CREDIT.get());
            }
            graphics.renderItem(icon, x, y);
            graphics.drawString(this.font, names.get(i), x + 19, y + 4, 0xFFE6E6EC, false);
            graphics.drawString(this.font, String.valueOf(prices.get(i)), x + 58, y + 4,
                    0xFFF0C040, false);
            if (mouseX >= x && mouseX < x + 76 && mouseY >= y && mouseY < y + ROW_HEIGHT - 2) {
                graphics.renderTooltip(this.font, Component.translatable(
                        "gui.tinkers_rainbow.vending.sell_one_hint", icons.get(i).getHoverName(),
                        prices.get(i)), mouseX, mouseY);
            }
        }
        if (icons.isEmpty()) {
            graphics.drawString(this.font, Component.translatable("gui.tinkers_rainbow.vending.no_sell_rules"),
                    this.leftPos + ITEM_X, this.topPos + LIST_TOP + ITEM_PADDING_Y,
                    0xFF9A9AA6, false);
        }
    }

    private void drawTabs(GuiGraphics graphics) {
        String[] labels = {
                Component.translatable("gui.tinkers_rainbow.vending.tab.buy").getString(),
                Component.translatable("gui.tinkers_rainbow.vending.tab.sell").getString()
        };
        for (int i = 0; i < 2; i++) {
            int[] rect = this.tabRects[i];
            boolean active = (i == 0) != this.sellPage;
            int textColor = active ? 0xFFFFE08A : 0xFFB8B8C0;
            int textX = rect[0] + (rect[2] - this.font.width(labels[i])) / 2;
            graphics.drawString(this.font, labels[i], textX, rect[1] + 4, textColor, false);
            if (active) {
                graphics.fill(rect[0] + 2, rect[1] + rect[3] - 1, rect[0] + rect[2] - 2, rect[1] + rect[3],
                        0xFFFFC040);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int i = 0; i < 2; i++) {
                int[] rect = this.tabRects[i];
                if (mouseX >= rect[0] && mouseX < rect[0] + rect[2]
                        && mouseY >= rect[1] && mouseY < rect[1] + rect[3]) {
                    if ((i == 1) != this.sellPage) {
                        this.sellPage = i == 1;
                        this.page = 0;
                        refreshTabs();
                    }
                    return true;
                }
            }
        }
        if (button == 0 && this.sellPage) {
            int start = this.page * (ROWS * 2);
            int index = 0;
            List<ItemStack> icons = VendingClientData.sellIcons();
            for (int i = start; i < icons.size() && index < ROWS * 2; i++, index++) {
                int col = index % 2;
                int row = index / 2;
                int x = this.leftPos + ITEM_X + col * COLUMN_PITCH;
                int y = this.topPos + LIST_TOP + row * ROW_HEIGHT + ITEM_PADDING_Y + 1;
                if (mouseX >= x && mouseX < x + 76 && mouseY >= y && mouseY < y + ROW_HEIGHT - 2) {
                    PacketDistributor.sendToServer(new VendingPayloads.SellOnePayload(i));
                    return true;
                }
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (button == 0 && !this.sellPage) {
            List<ItemStack> items = VendingClientData.items();
            int start = this.page * PAGE_SIZE;
            for (int i = 0; i < PAGE_SIZE && start + i < items.size(); i++) {
                int col = i % COLUMNS;
                int row = i / COLUMNS;
                int x = this.leftPos + ITEM_X + col * COLUMN_PITCH;
                int y = this.topPos + LIST_TOP + row * ROW_HEIGHT + ITEM_PADDING_Y + 1;
                if (mouseX >= x && mouseX < x + 76 && mouseY >= y && mouseY < y + ROW_HEIGHT - 2) {
                    PacketDistributor.sendToServer(new VendingPayloads.BuyPayload(start + i));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
