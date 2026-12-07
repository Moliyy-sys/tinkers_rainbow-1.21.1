package org.moliyy.tinkers_rainbow.searedfurnace;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.moliyy.tinkers_rainbow.TinkersRainbow;

/** 焦黑熔炉相关的注册（方块、方块实体、菜单、能力、网络包）。 */
public final class SearedFurnaceRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TinkersRainbow.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TinkersRainbow.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TinkersRainbow.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, TinkersRainbow.MODID);

    public static final DeferredBlock<SearedFurnaceBlock> SEARED_FURNACE = BLOCKS.register("seared_furnace",
            () -> new SearedFurnaceBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(3.0F, 20.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    public static final DeferredItem<BlockItem> SEARED_FURNACE_ITEM = ITEMS.registerSimpleBlockItem(SEARED_FURNACE);

    /** 独立焦黑燃料罐（本模组自带，不需要冶炼炉也能存燃料） */
    public static final DeferredBlock<SearedFuelTankBlock> SEARED_FUEL_TANK = BLOCKS.register("seared_fuel_tank",
            () -> new SearedFuelTankBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(3.0F, 20.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    public static final DeferredItem<BlockItem> SEARED_FUEL_TANK_ITEM = ITEMS.registerSimpleBlockItem(SEARED_FUEL_TANK);

    /** 焦黑熔炉进料口：无 GUI，给漏斗/管道自动输入用 */
    public static final DeferredBlock<SearedFurnaceInputBlock> SEARED_FURNACE_INPUT = BLOCKS.register("seared_furnace_input",
            () -> new SearedFurnaceInputBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(3.0F, 20.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    public static final DeferredItem<BlockItem> SEARED_FURNACE_INPUT_ITEM = ITEMS.registerSimpleBlockItem(SEARED_FURNACE_INPUT);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SearedFurnaceBlockEntity>> SEARED_FURNACE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("seared_furnace",
                    () -> BlockEntityType.Builder.of(SearedFurnaceBlockEntity::new, SEARED_FURNACE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SearedFuelTankBlockEntity>> SEARED_FUEL_TANK_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("seared_fuel_tank",
                    () -> BlockEntityType.Builder.of(SearedFuelTankBlockEntity::new, SEARED_FUEL_TANK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SearedFurnaceInputBlockEntity>> SEARED_FURNACE_INPUT_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("seared_furnace_input",
                    () -> BlockEntityType.Builder.of(SearedFurnaceInputBlockEntity::new,
                            SEARED_FURNACE_INPUT.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<SearedFurnaceMenu>> SEARED_FURNACE_MENU =
            MENUS.register("seared_furnace", () -> IMenuTypeExtension.create(SearedFurnaceMenu::fromNetwork));

    private SearedFurnaceRegistry() {
    }

    public static void init(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        modEventBus.addListener(SearedFurnaceScrollPayload::register);
        SearedFurnaceUpgradeHandler.register();
        modEventBus.addListener(SearedFuelTankBlockEntity::registerCapabilities);
        modEventBus.addListener(SearedFurnaceInputBlockEntity::registerCapabilities);
        modEventBus.addListener(SearedFurnaceBlockEntity::registerCapabilities);
    }
}
