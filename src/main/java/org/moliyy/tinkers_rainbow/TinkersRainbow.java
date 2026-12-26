package org.moliyy.tinkers_rainbow;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import org.moliyy.tinkers_rainbow.blocks.RainbowBlocks;
import org.moliyy.tinkers_rainbow.charger.ChargerRegistry;
import org.moliyy.tinkers_rainbow.charm.CharmRegistry;
import org.moliyy.tinkers_rainbow.cooler.CoolerRegistry;
import org.moliyy.tinkers_rainbow.crate.CrateRegistry;
import org.moliyy.tinkers_rainbow.effects.RainbowEffects;
import org.moliyy.tinkers_rainbow.dimension.RainbowDimensionEvents;
import org.moliyy.tinkers_rainbow.dimension.RainbowPortalEvents;
import org.moliyy.tinkers_rainbow.entity.RainbowEntityTypes;
import org.moliyy.tinkers_rainbow.fluids.RainbowFluids;
import org.moliyy.tinkers_rainbow.flux.FluxRegistry;
import org.moliyy.tinkers_rainbow.generator.GeneratorRegistry;
import org.moliyy.tinkers_rainbow.integration.ae2.Ae2Integration;
import org.moliyy.tinkers_rainbow.items.RainbowItems;
import org.moliyy.tinkers_rainbow.items.SnackEffectEvents;
import org.moliyy.tinkers_rainbow.modifiers.HonorAndFaithModifier;
import org.moliyy.tinkers_rainbow.modifiers.RainbowModifiers;
import org.moliyy.tinkers_rainbow.searedfurnace.SearedFurnaceRegistry;
import org.moliyy.tinkers_rainbow.smeltery.SearedControlPayload;
import org.moliyy.tinkers_rainbow.smeltery.SmelteryUpgradeRegistry;
import org.moliyy.tinkers_rainbow.vending.VendingRegistry;
import org.moliyy.tinkers_rainbow.vending.VendingShopLoader;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(TinkersRainbow.MODID)
public class TinkersRainbow {
    public static final String MODID = "tinkers_rainbow";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final boolean AE2_LOADED = detectAe2();

    public static boolean isAe2Loaded() {
        return AE2_LOADED;
    }

    private static boolean detectAe2() {
        try {
            Class.forName("appeng.api.stacks.AEKey", false, TinkersRainbow.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }


    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> RAINBOW_TAB =
            CREATIVE_MODE_TABS.register("rainbow_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.tinkers_rainbow"))
                    .withTabsBefore(CreativeModeTabs.INGREDIENTS)
                    .icon(() -> RainbowItems.BLUE_STEEL_INGOT.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {

                        RainbowItems.ITEMS.getEntries().forEach(entry -> {
                            var item = entry.get();
                            if (item != Items.AIR) {
                                output.accept(item);
                            }
                        });

                        RainbowBlocks.BLOCKS.getEntries().forEach(entry -> {
                            var item = entry.get().asItem();
                            if (item != Items.AIR) {
                                output.accept(item);
                            }
                        });

                        RainbowFluids.ALL.forEach(fluid -> {
                            var bucket = fluid.getBucket();
                            if (bucket != Items.AIR && bucket != null) {
                                output.accept(bucket);
                            }
                        });

                        output.accept(org.moliyy.tinkers_rainbow.cooler.CoolerRegistry.HIGH_SPEED_COOLER_ITEM.get());

                        output.accept(org.moliyy.tinkers_rainbow.crate.CrateRegistry.BLUE_STEEL_CRATE_ITEM.get());

                        output.accept(org.moliyy.tinkers_rainbow.crate.CrateRegistry.BASIC_STACK_UPGRADE.get());
                        output.accept(org.moliyy.tinkers_rainbow.crate.CrateRegistry.ADVANCED_STACK_UPGRADE.get());
                        output.accept(org.moliyy.tinkers_rainbow.crate.CrateRegistry.SUPER_STACK_UPGRADE.get());

                        output.accept(org.moliyy.tinkers_rainbow.generator.GeneratorRegistry.FUEL_GENERATOR_ITEM.get());

                        org.moliyy.tinkers_rainbow.upgrade.UpgradeItems.ITEMS.getEntries()
                                .forEach(entry -> output.accept(entry.get()));

                        // 百锻护符：两个部件、铸模，以及用蓝钢做出来的护符本身
                        output.accept(org.moliyy.tinkers_rainbow.charm.CharmRegistry.HUNDRED_FORGED_GEM.get());
                        output.accept(org.moliyy.tinkers_rainbow.charm.CharmRegistry.HUNDRED_FORGED_CHAIN.get());
                        org.moliyy.tinkers_rainbow.charm.CharmRegistry.GEM_CASTS
                                .forEach(cast -> output.accept(cast.get()));
                        org.moliyy.tinkers_rainbow.charm.CharmRegistry.CHAIN_CASTS
                                .forEach(cast -> output.accept(cast.get()));
                        if (org.moliyy.tinkers_rainbow.charm.CharmRegistry.CHARM_DEFINITION.isDataLoaded()
                                && slimeknights.tconstruct.library.materials.MaterialRegistry.isFullyLoaded()) {
                            slimeknights.tconstruct.library.materials.definition.MaterialVariantId blueSteel =
                                    slimeknights.tconstruct.library.materials.definition.MaterialVariantId.parse("tinkers_rainbow:blue_steel");
                            output.accept(slimeknights.tconstruct.library.tools.helper.ToolBuildHandler.buildItemFromMaterials(
                                    org.moliyy.tinkers_rainbow.charm.CharmRegistry.HUNDRED_FORGED_CHARM.get(),
                                    slimeknights.tconstruct.library.tools.nbt.MaterialNBT.of(
                                            slimeknights.tconstruct.library.materials.definition.MaterialVariant.of(blueSteel),
                                            slimeknights.tconstruct.library.materials.definition.MaterialVariant.of(blueSteel))));
                        }

                        // 蓝钢电容（四个等级）与充能器
                        org.moliyy.tinkers_rainbow.flux.FluxRegistry.allCapacitors()
                                .forEach(capacitor -> output.accept(capacitor.get()));
                        output.accept(org.moliyy.tinkers_rainbow.charger.ChargerRegistry.CHARGER_ITEM.get());
                        output.accept(org.moliyy.tinkers_rainbow.searedfurnace.SearedFurnaceRegistry.SEARED_FURNACE_ITEM.get());
                        output.accept(org.moliyy.tinkers_rainbow.searedfurnace.SearedFurnaceRegistry.SEARED_FUEL_TANK_ITEM.get());
                        output.accept(org.moliyy.tinkers_rainbow.searedfurnace.SearedFurnaceRegistry.SEARED_FURNACE_INPUT_ITEM.get());
                        output.accept(org.moliyy.tinkers_rainbow.items.RainbowItems.SNACK_VENDING_MACHINE_ITEM.get());
                        output.accept(org.moliyy.tinkers_rainbow.items.RainbowItems.CREDIT.get());
                        for (var food : org.moliyy.tinkers_rainbow.items.RainbowItems.SNACK_FOODS.values()) {
                            output.accept(food.get());
                        }

                    }).build());

    public TinkersRainbow(IEventBus modEventBus, ModContainer modContainer) {

        modEventBus.addListener(this::commonSetup);

        modEventBus.addListener(SearedControlPayload::register);
        modEventBus.addListener(org.moliyy.tinkers_rainbow.crate.CrateSortPayload::register);
        modEventBus.addListener(org.moliyy.tinkers_rainbow.generator.FuelGeneratorPayload::register);
        modEventBus.addListener(org.moliyy.tinkers_rainbow.charger.ChargerPayload::register);

        modEventBus.addListener(TinkersRainbow::onAddPackFinders);

        org.moliyy.tinkers_rainbow.crate.CrateIntegration.init(modEventBus);

        RainbowBlocks.BLOCKS.register(modEventBus);

        RainbowItems.ITEMS.register(modEventBus);

        RainbowFluids.FLUIDS.register(modEventBus);

        RainbowEffects.MOB_EFFECTS.register(modEventBus);

        CREATIVE_MODE_TABS.register(modEventBus);

        RainbowModifiers.init(modEventBus);

        org.moliyy.tinkers_rainbow.upgrade.UpgradeItems.init(modEventBus);

        RainbowEntityTypes.register(modEventBus);

        CoolerRegistry.init(modEventBus);

        CrateRegistry.init(modEventBus);

        GeneratorRegistry.init(modEventBus);

        CharmRegistry.init(modEventBus);

        FluxRegistry.init(modEventBus);

        ChargerRegistry.init(modEventBus);

        SmelteryUpgradeRegistry.init(modEventBus);

        SearedFurnaceRegistry.init(modEventBus);

        VendingRegistry.init(modEventBus);

        RainbowPortalEvents.register();
        RainbowDimensionEvents.register();

        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(new SnackEffectEvents());

        modEventBus.addListener(this::addCreative);

        if (AE2_LOADED) {
            Ae2Integration.init(modEventBus);
            LOGGER.info("Applied Energistics 2 detected, seared pattern interface enabled");
        } else {
            LOGGER.info("Applied Energistics 2 not detected, seared pattern interface disabled");
        }

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        modContainer.registerConfig(ModConfig.Type.CLIENT, Config.SPEC);
    }

    private static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.CLIENT_RESOURCES) {
            event.addPackFinders(
                    ResourceLocation.fromNamespaceAndPath(MODID, "resourcepacks/old_moliyy_texture"),
                    PackType.CLIENT_RESOURCES,
                    Component.literal("Old Moliyy Texture"),
                    PackSource.BUILT_IN,
                    false,
                    Pack.Position.TOP
            );
        }
    }


    private void commonSetup(FMLCommonSetupEvent event) {

        LOGGER.info("HELLO FROM COMMON SETUP");
        org.moliyy.tinkers_rainbow.flux.ThousandForgedFusionRecipe.clearDisplayCache();

        if (Config.COMMON.logDirtBlock.get()) {
            LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));
        }

        LOGGER.info("{}{}", Config.COMMON.magicNumberIntroduction.get(), Config.COMMON.magicNumber.get());

        Config.COMMON.itemStrings.get().forEach((item) -> LOGGER.info("ITEM >> {}", item));
    }


    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(RainbowItems.BLUE_STEEL_INGOT.get());
        }
    }

    @SubscribeEvent
    public void onLivingFall(LivingFallEvent event) {
        HonorAndFaithModifier.onPlayerFall(event);
    }

    @SubscribeEvent
    public void onAddReloadListener(AddReloadListenerEvent event) {

        event.addListener(new VendingShopLoader());
    }

    @SubscribeEvent
    public void onRegisterCommands(net.neoforged.neoforge.event.RegisterCommandsEvent event) {
        org.moliyy.tinkers_rainbow.vending.VendingCommands.register(event);
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("HELLO from server starting");
        // 首次进入世界时把 datapack 默认交易表写入世界存档
        org.moliyy.tinkers_rainbow.vending.VendingShopData.get(event.getServer())
                .ensureInitialized(event.getServer());

    }

}
