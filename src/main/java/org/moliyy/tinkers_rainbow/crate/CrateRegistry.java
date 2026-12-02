package org.moliyy.tinkers_rainbow.crate;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import org.moliyy.tinkers_rainbow.TinkersRainbow;

/** 蓝钢板条箱的注册与能力绑定。 */
public final class CrateRegistry {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TinkersRainbow.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TinkersRainbow.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TinkersRainbow.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, TinkersRainbow.MODID);

    public static final DeferredBlock<BlueSteelCrateBlock> BLUE_STEEL_CRATE = BLOCKS.register(
            "blue_steel_crate", () -> new BlueSteelCrateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE)
                    .strength(4.0F, 12.0F)
                    .requiresCorrectToolForDrops()
                    .noLootTable()
                    .noOcclusion()
                    .sound(SoundType.METAL)));

    public static final DeferredItem<BlockItem> BLUE_STEEL_CRATE_ITEM =
            ITEMS.registerSimpleBlockItem(BLUE_STEEL_CRATE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> BLUE_STEEL_CRATE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("blue_steel_crate",
                    () -> BlockEntityType.Builder.of(CrateRegistry::createBlockEntity, BLUE_STEEL_CRATE.get())
                            .build(null));

    /** 安装精妙存储时使用精妙存储版方块实体，否则使用独立版。 */
    public static net.minecraft.world.level.block.entity.BlockEntity createBlockEntity(
            net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        if (SophisticatedSupport.isLoaded()) {
            try {
                return new SophisticatedBlueSteelCrateBlockEntity(pos, state);
            } catch (Throwable ignored) {
                // 极端情况下（精妙存储损坏/版本不匹配）退回独立版，保证箱子可用
            }
        }
        return new BlueSteelCrateBlockEntity(pos, state);
    }

    public static final DeferredBlock<SophisticatedBlueSteelCrateBlock> SOPHISTICATED_CRATE = BLOCKS.register(
            "sophisticated_blue_steel_crate", () -> new SophisticatedBlueSteelCrateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE)
                    .strength(4.0F, 12.0F)
                    .requiresCorrectToolForDrops()
                    .noLootTable()
                    .noOcclusion()
                    .sound(SoundType.METAL)));

    public static final DeferredItem<BlockItem> SOPHISTICATED_CRATE_ITEM =
            ITEMS.registerSimpleBlockItem(SOPHISTICATED_CRATE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> SOPHISTICATED_CRATE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("sophisticated_blue_steel_crate",
                    () -> BlockEntityType.Builder.of(CrateRegistry::createSophisticatedBlockEntity,
                            SOPHISTICATED_CRATE.get()).build(null));

    /** 独立版方块实体（不含精妙存储）。 */
    public static net.minecraft.world.level.block.entity.BlockEntity createSimpleBlockEntity(
            net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        return new BlueSteelCrateBlockEntity(BLUE_STEEL_CRATE_BLOCK_ENTITY.get(), pos, state);
    }

    /** 精妙版方块实体；未安装精妙存储时退回独立版（同一个方块也能用）。 */
    public static net.minecraft.world.level.block.entity.BlockEntity createSophisticatedBlockEntity(
            net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        if (SophisticatedSupport.isLoaded()) {
            try {
                return new SophisticatedBlueSteelCrateBlockEntity(pos, state);
            } catch (Throwable ignored) {
                // 退回独立版
            }
        }
        return new BlueSteelCrateBlockEntity(SOPHISTICATED_CRATE_BLOCK_ENTITY.get(), pos, state);
    }

    /** 精妙蓝钢板条箱直接使用精妙存储原版界面（排序/开关/升级页签等全部功能）。 */
    public static final DeferredHolder<MenuType<?>, MenuType<?>> SOPHISTICATED_CRATE_GUI =
            MENUS.register("sophisticated_blue_steel_crate_gui",
                    () -> IMenuTypeExtension.create(
                            net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageContainerMenu::fromBuffer));

    public static final DeferredItem<CrateStackUpgradeItem> BASIC_STACK_UPGRADE =
            ITEMS.register("basic_stack_upgrade", () -> new CrateStackUpgradeItem(2, new net.minecraft.world.item.Item.Properties()));

    public static final DeferredItem<CrateStackUpgradeItem> ADVANCED_STACK_UPGRADE =
            ITEMS.register("advanced_stack_upgrade", () -> new CrateStackUpgradeItem(4, new net.minecraft.world.item.Item.Properties()));

    public static final DeferredItem<CrateStackUpgradeItem> SUPER_STACK_UPGRADE =
            ITEMS.register("super_stack_upgrade", () -> new CrateStackUpgradeItem(8, new net.minecraft.world.item.Item.Properties()));

    public static final DeferredHolder<MenuType<?>, MenuType<BlueSteelCrateMenu>> BLUE_STEEL_CRATE_MENU =
            MENUS.register("blue_steel_crate", () -> IMenuTypeExtension.create(BlueSteelCrateMenu::new));

    private CrateRegistry() {
    }

    public static void init(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        modEventBus.addListener(CrateRegistry::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BLUE_STEEL_CRATE_BLOCK_ENTITY.get(),
                (blockEntity, context) -> {
                    if (blockEntity instanceof BlueSteelCrateBlockEntity crate) {
                        if (!SophisticatedSupport.isLoaded()) {
                            return crate.getInventory();
                        }
                        // 装有精妙存储时统一走精妙存储的包装器（同一方块实体只可能是两者之一）
                        if (blockEntity instanceof net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity storage
                                && storage.getStorageWrapper() != null) {
                            return storage.getStorageWrapper().getInventoryForInputOutput();
                        }
                        return crate.getInventory();
                    }
                    return null;
                });
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SOPHISTICATED_CRATE_BLOCK_ENTITY.get(),
                (blockEntity, context) -> {
                    if (blockEntity instanceof BlueSteelCrateBlockEntity crate) {
                        if (!SophisticatedSupport.isLoaded()) {
                            return crate.getInventory();
                        }
                        if (blockEntity instanceof net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity storage
                                && storage.getStorageWrapper() != null) {
                            return storage.getStorageWrapper().getInventoryForInputOutput();
                        }
                        return crate.getInventory();
                    }
                    return null;
                });
    }
}
