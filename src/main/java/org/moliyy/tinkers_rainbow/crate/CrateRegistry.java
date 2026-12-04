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


public final class CrateRegistry {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TinkersRainbow.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TinkersRainbow.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TinkersRainbow.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, TinkersRainbow.MODID);

    private static BlockBehaviour.Properties crateProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_BLUE)
                .strength(4.0F, 12.0F)
                .requiresCorrectToolForDrops()
                .noLootTable()
                .noOcclusion()
                .sound(SoundType.METAL);
    }


    public static final DeferredBlock<BlueSteelCrateBlock> BLUE_STEEL_CRATE =
            BLOCKS.register("blue_steel_crate", () -> new BlueSteelCrateBlock(crateProperties()));

    public static final DeferredItem<BlockItem> BLUE_STEEL_CRATE_ITEM =
            ITEMS.registerSimpleBlockItem(BLUE_STEEL_CRATE);

    @SuppressWarnings("ConstantConditions")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> BLUE_STEEL_CRATE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("blue_steel_crate",
                    () -> BlockEntityType.Builder.of(CrateRegistry::createSimpleBlockEntity,
                            BLUE_STEEL_CRATE.get()).build(null));

    public static net.minecraft.world.level.block.entity.BlockEntity createSimpleBlockEntity(
            net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        return new BlueSteelCrateBlockEntity(BLUE_STEEL_CRATE_BLOCK_ENTITY.get(), pos, state);
    }

    public static final DeferredItem<net.minecraft.world.item.Item> BASIC_STACK_UPGRADE =
            ITEMS.register("basic_stack_upgrade", () -> CrateIntegration.createStackUpgrade(2));

    public static final DeferredItem<net.minecraft.world.item.Item> ADVANCED_STACK_UPGRADE =
            ITEMS.register("advanced_stack_upgrade", () -> CrateIntegration.createStackUpgrade(4));

    public static final DeferredItem<net.minecraft.world.item.Item> SUPER_STACK_UPGRADE =
            ITEMS.register("super_stack_upgrade", () -> CrateIntegration.createStackUpgrade(8));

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
                (blockEntity, context) -> blockEntity instanceof BlueSteelCrateBlockEntity crate
                        ? crate.getInventory() : null);
    }
}
