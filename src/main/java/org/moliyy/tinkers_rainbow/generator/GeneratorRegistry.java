package org.moliyy.tinkers_rainbow.generator;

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

/** 燃液发电仓的注册与能力绑定。 */
public final class GeneratorRegistry {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TinkersRainbow.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TinkersRainbow.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TinkersRainbow.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, TinkersRainbow.MODID);

    public static final DeferredBlock<FuelGeneratorBlock> FUEL_GENERATOR = BLOCKS.register(
            "fuel_generator", () -> new FuelGeneratorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(5.0F, 6.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.METAL)));

    public static final DeferredItem<BlockItem> FUEL_GENERATOR_ITEM =
            ITEMS.registerSimpleBlockItem(FUEL_GENERATOR);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FuelGeneratorBlockEntity>>
            FUEL_GENERATOR_BLOCK_ENTITY = BLOCK_ENTITIES.register("fuel_generator",
            () -> BlockEntityType.Builder.of(FuelGeneratorBlockEntity::new, FUEL_GENERATOR.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<FuelGeneratorMenu>> FUEL_GENERATOR_MENU =
            MENUS.register("fuel_generator", () -> IMenuTypeExtension.create(FuelGeneratorMenu::new));

    private GeneratorRegistry() {
    }

    public static void init(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        modEventBus.addListener(GeneratorRegistry::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // context 为 null 表示内部/无方向访问；有方向时按该面的配置决定是否暴露能力
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FUEL_GENERATOR_BLOCK_ENTITY.get(),
                (blockEntity, context) -> context == null || blockEntity.allowsFluid(context)
                        ? blockEntity.getFluidHandler() : null);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, FUEL_GENERATOR_BLOCK_ENTITY.get(),
                (blockEntity, context) -> context == null || blockEntity.allowsEnergy(context)
                        ? blockEntity.getEnergyStorage() : null);
    }
}
