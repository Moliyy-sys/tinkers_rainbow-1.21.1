package org.moliyy.tinkers_rainbow;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;
import org.moliyy.tinkers_rainbow.client.CooldownHudRenderer;
import org.moliyy.tinkers_rainbow.client.HudEditorScreen;
import org.moliyy.tinkers_rainbow.client.MuffinRenderer;
import org.moliyy.tinkers_rainbow.client.ShieldHudRenderer;
import org.moliyy.tinkers_rainbow.entity.RainbowEntityTypes;
import org.moliyy.tinkers_rainbow.model.MuffinModel;
import org.moliyy.tinkers_rainbow.modifiers.RainbowModifiers;
import org.moliyy.tinkers_rainbow.modifiers.TacticalShieldModifier;
import org.moliyy.tinkers_rainbow.utils.ICooldownModifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.ArrayList;
import java.util.List;

@Mod(value = TinkersRainbow.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = TinkersRainbow.MODID, value = Dist.CLIENT)
public class TinkersRainbowClient {

    public static final KeyMapping EDIT_HUD_KEY = new KeyMapping(
            "key.tinkers_rainbow.edit_hud",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "key.categories.tinkers_rainbow"
    );

    private static boolean hasCooldownTool = false;
    private static float cachedProgress = 1.0f;
    private static int cachedRemainingSeconds = 0;
    private static boolean cachedReady = true;

    private static boolean hasShieldTool = false;
    private static float cachedShield = 0f;
    private static float cachedMaxShield = 0f;
    private static boolean cachedShieldOnCooldown = false;
    private static float cachedShieldCooldownProgress = 1.0f;
    private static int cachedShieldCooldownSeconds = 0;

    public TinkersRainbowClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        NeoForge.EVENT_BUS.addListener(TinkersRainbowClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(TinkersRainbowClient::onRenderGui);
        NeoForge.EVENT_BUS.addListener(TinkersRainbowClient::onKeyInput);
        NeoForge.EVENT_BUS.addListener(TinkersRainbowClient::onScreenRenderPost);
    }

    @SubscribeEvent
    static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(EDIT_HUD_KEY);
    }

    @SubscribeEvent
    static void registerMenuScreens(RegisterMenuScreensEvent event) {
        // the high speed cooler works without AE2
        event.register(org.moliyy.tinkers_rainbow.cooler.CoolerRegistry.HIGH_SPEED_COOLER_MENU.get(),
                org.moliyy.tinkers_rainbow.cooler.client.HighSpeedCoolerScreen::new);
        event.register(org.moliyy.tinkers_rainbow.generator.GeneratorRegistry.FUEL_GENERATOR_MENU.get(),
                org.moliyy.tinkers_rainbow.generator.client.FuelGeneratorScreen::new);
        event.register(org.moliyy.tinkers_rainbow.crate.CrateRegistry.BLUE_STEEL_CRATE_MENU.get(),
                org.moliyy.tinkers_rainbow.crate.client.BlueSteelCrateScreen::new);
        if (net.neoforged.fml.ModList.get().isLoaded("sophisticatedstorage")) {
            event.register((net.minecraft.world.inventory.MenuType) org.moliyy.tinkers_rainbow.crate.CrateRegistry
                            .SOPHISTICATED_CRATE_GUI.get(),
                    net.p3pp3rf1y.sophisticatedstorage.client.gui.StorageScreen::constructScreen);
        }
        if (!TinkersRainbow.isAe2Loaded()) {
            return;
        }
        org.moliyy.tinkers_rainbow.integration.ae2.client.Ae2ClientIntegration.registerScreens(event);
    }

    /** 装有本模组堆叠升级的精妙存储方块：悬停物品格时显示合并后的真实上限。 */
    public static void onScreenRenderPost(net.neoforged.neoforge.client.event.ScreenEvent.Render.Post event) {
        if (!net.neoforged.fml.ModList.get().isLoaded("sophisticatedstorage")) {
            return;
        }
        if (!(event.getScreen() instanceof net.p3pp3rf1y.sophisticatedstorage.client.gui.StorageScreen screen)) {
            return;
        }
        if (!(screen.getMenu() instanceof net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageContainerMenu menu)) {
            return;
        }
        if (!(menu.getStorageBlockEntity()
                instanceof net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity storage)) {
            return;
        }
        var wrapper = storage.getStorageWrapper();
        if (wrapper == null) {
            return;
        }
        var slot = screen.getSlotUnderMouse();
        if (slot == null || !slot.hasItem()) {
            return;
        }
        int containerSlot = slot.getContainerSlot();
        if (containerSlot < 0 || containerSlot >= wrapper.getInventoryHandler().getSlots()) {
            return;
        }
        java.util.List<ItemStack> upgradeStacks = new java.util.ArrayList<>();
        for (var menuSlot : menu.slots) {
            upgradeStacks.add(menuSlot.getItem());
        }
        int multiplier = org.moliyy.tinkers_rainbow.crate.CrateStackUpgrades.computeMultiplierFromStacks(upgradeStacks);
        if (multiplier <= 1) {
            return;
        }
        int max = net.p3pp3rf1y.sophisticatedcore.upgrades.stack.StackUpgradeItem
                .getInventorySlotLimit(wrapper) * multiplier;
        var font = screen.getMinecraft().font;
        var text = net.minecraft.network.chat.Component.literal(slot.getItem().getCount() + " / " + max);
        event.getGuiGraphics().renderTooltip(font, text, event.getMouseX(), event.getMouseY());
    }

    /** 精妙容器（含原版精妙箱子）在客户端也应用合并后的上限，保证拖拽/分堆正确。 */
    private static void applyClientStorageStackLimit(Player player) {
        if (!net.neoforged.fml.ModList.get().isLoaded("sophisticatedstorage")) {
            return;
        }
        if (!(player.containerMenu
                instanceof net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageContainerMenu menu)) {
            return;
        }
        if (!(menu.getStorageBlockEntity()
                instanceof net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity storage)) {
            return;
        }
        var wrapper = storage.getStorageWrapper();
        if (wrapper == null || wrapper.getInventoryHandler() == null) {
            return;
        }
        java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
        for (var slot : menu.slots) {
            stacks.add(slot.getItem());
        }
        int multiplier = org.moliyy.tinkers_rainbow.crate.CrateStackUpgrades.computeMultiplierFromStacks(stacks);
        int target = net.p3pp3rf1y.sophisticatedcore.upgrades.stack.StackUpgradeItem
                .getInventorySlotLimit(wrapper) * multiplier;
        if (wrapper.getInventoryHandler().getBaseSlotLimit() != target) {
            wrapper.getInventoryHandler().setBaseSlotLimit(target);
        }
    }

    public static void onKeyInput(InputEvent.Key event) {
        if (EDIT_HUD_KEY.consumeClick()) {
            Minecraft.getInstance().setScreen(new HudEditorScreen());
        }
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) {
            hasCooldownTool = false;
            hasShieldTool = false;
            return;
        }

        applyClientStorageStackLimit(player);

        hasCooldownTool = false;
        hasShieldTool = false;
        ToolStack targetTool = null;
        ModifierEntry targetEntry = null;
        ToolStack shieldTool = null;

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;

            ToolStack tool = ToolStack.from(stack);
            if (tool.isBroken() || tool.getModifierList().isEmpty()) continue;

            if (targetTool == null) {
                List<ModifierEntry> currentMods = new ArrayList<>();
                for (ModifierEntry entry : tool.getModifierList()) {
                    if (entry.getModifier() instanceof ICooldownModifier &&
                            !(entry.getModifier() instanceof TacticalShieldModifier)) {
                        currentMods.add(entry);
                    }
                }
                if (currentMods.size() == 1) {
                    targetTool = tool;
                    targetEntry = currentMods.get(0);
                }
            }
        }

        EquipmentSlot[] prioritySlots = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };
        for (EquipmentSlot slot : prioritySlots) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;

            ToolStack tool = ToolStack.from(stack);
            if (tool.isBroken() || tool.getModifierList().isEmpty()) continue;

            if (tool.getModifier(RainbowModifiers.tactical_shield.getId()) != null) {
                shieldTool = tool;
                break;
            }
        }

        if (targetTool != null && targetEntry != null) {
            ICooldownModifier coolMod = (ICooldownModifier) targetEntry.getModifier();
            long currentTime = mc.level.getGameTime();
            int totalTicks = coolMod.getCooldownTicks(targetTool, targetEntry);

            if (totalTicks > 0) {
                long lastUse = targetTool.getPersistentData().get(coolMod.getCooldownKey(), (tag, key) -> tag.getLong(key));
                int elapsed = (int) (currentTime - lastUse);

                hasCooldownTool = true;
                if (lastUse == 0 || elapsed >= totalTicks) {
                    cachedReady = true;
                    cachedProgress = 1.0f;
                    cachedRemainingSeconds = 0;
                } else {
                    cachedReady = false;
                    cachedProgress = (float) elapsed / totalTicks;
                    cachedRemainingSeconds = (int) Math.ceil((totalTicks - elapsed) / 20.0);
                }
            }
        }

        if (shieldTool != null) {
            long currentTime = mc.level.getGameTime();
            long cooldownUntil = shieldTool.getPersistentData().get(TacticalShieldModifier.COOLDOWN_KEY, (tag, key) -> tag.getLong(key));

            cachedMaxShield = shieldTool.getPersistentData().get(TacticalShieldModifier.MAX_SHIELD_KEY, (tag, key) -> tag.getFloat(key));
            cachedShield = shieldTool.getPersistentData().get(TacticalShieldModifier.SHIELD_KEY, (tag, key) -> tag.getFloat(key));

            hasShieldTool = true;

            if (cachedMaxShield <= 0) {
                cachedMaxShield = (float) (player.getMaxHealth() * Config.COMMON.shieldHealthMultiplier.get());
                cachedShield = cachedMaxShield;
            }

            if (currentTime >= cooldownUntil && cachedShield > 0) {
                cachedShieldOnCooldown = false;
                cachedShieldCooldownProgress = 1.0f;
                cachedShieldCooldownSeconds = 0;
            } else if (currentTime < cooldownUntil) {
                cachedShieldOnCooldown = true;
                int totalCooldownTicks = Config.COMMON.shieldCooldown.get();
                long timeLeft = cooldownUntil - currentTime;

                cachedShieldCooldownProgress = 1.0f - ((float) timeLeft / totalCooldownTicks);
                cachedShieldCooldownSeconds = (int) Math.ceil(timeLeft / 20.0);
            } else {
                cachedShieldOnCooldown = false;
                cachedShieldCooldownProgress = 1.0f;
                cachedShieldCooldownSeconds = 0;
                cachedShield = cachedMaxShield;
            }
        }
    }
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(RainbowEntityTypes.MUFFIN.get(), MuffinRenderer::new);
        event.registerEntityRenderer(RainbowEntityTypes.FRUIT_PROJECTILE.get(),
                net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(
                org.moliyy.tinkers_rainbow.entity.FunnelEntities.FUNNEL.get(),
                org.moliyy.tinkers_rainbow.client.FunnelRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(MuffinModel.LAYER_LOCATION, MuffinModel::createBodyLayer);
    }

    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen instanceof HudEditorScreen) return;

        GuiGraphics guiGraphics = event.getGuiGraphics();
        int screenWidth = guiGraphics.guiWidth();
        int screenHeight = guiGraphics.guiHeight();

        if (hasCooldownTool) {
            int configX = Config.COMMON.cooldownBarX.get();
            int configY = Config.COMMON.cooldownBarY.get();
            int x = configX == -1 ? (screenWidth / 2 - (CooldownHudRenderer.RENDER_WIDTH / 2)) : configX;
            int y = configY == -1 ? (screenHeight - 80) : configY;
            CooldownHudRenderer.render(guiGraphics, mc.font, x, y, cachedProgress, cachedRemainingSeconds, cachedReady);
        }

        if (hasShieldTool) {
            int configX = Config.COMMON.shieldBarX.get();
            int configY = Config.COMMON.shieldBarY.get();
            int x = configX == -1 ? (screenWidth / 2 - (ShieldHudRenderer.RENDER_WIDTH / 2)) : configX;
            int y = configY == -1 ? (screenHeight - 100) : configY;
            ShieldHudRenderer.render(guiGraphics, mc.font, x, y, cachedShield, cachedMaxShield, cachedShieldOnCooldown, cachedShieldCooldownProgress, cachedShieldCooldownSeconds);
        }
    }
}