package org.moliyy.tinkers_rainbow.integration.ae2;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import org.moliyy.tinkers_rainbow.TinkersRainbow;

import appeng.api.AECapabilities;

/**
 * Everything that references Applied Energistics 2 lives in this class (and its package). The class is only
 * touched from {@link TinkersRainbow} when the AE2 mod is actually present, so this mod still loads without
 * AE2 installed.
 */
public final class Ae2Integration {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TinkersRainbow.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TinkersRainbow.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TinkersRainbow.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, TinkersRainbow.MODID);

    /** 旧 id：只用于兼容已经放置在世界里的焦黑接口，不进入创造模式物品栏、也没有配方。 */
    public static final String LEGACY_ID = "seared_pattern_interface";

    public static final DeferredBlock<SearedInterfaceBlock> seared_interface = BLOCKS.register(
            "seared_interface", () -> new SearedInterfaceBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(3.0F, 9.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.STONE)));

    /**
     * 兼容方块：旧版本把焦黑接口注册为 {@code seared_pattern_interface}。重命名后旧存档里的方块会变成空气，
     * 这里保留同一个 id 作为别名（共用方块实体类型），旧存档可以无缝继续使用；新玩家只会看到
     * {@code seared_interface}。
     */
    public static final DeferredBlock<SearedInterfaceBlock> legacy_seared_interface = BLOCKS.register(
            LEGACY_ID, () -> new SearedInterfaceBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(3.0F, 9.0F)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.STONE)));

    public static final DeferredItem<BlockItem> seared_interface_ITEM =
            ITEMS.registerSimpleBlockItem(seared_interface);

    public static final DeferredItem<BlockItem> legacy_seared_interface_ITEM =
            ITEMS.registerSimpleBlockItem(legacy_seared_interface);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SearedInterfaceBlockEntity>>
            seared_interface_BLOCK_ENTITY = BLOCK_ENTITIES.register("seared_interface",
            () -> BlockEntityType.Builder.of(SearedInterfaceBlockEntity::new,
                    seared_interface.get(), legacy_seared_interface.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<SearedInterfaceMenu>>
            seared_interface_MENU = MENUS.register("seared_interface",
            () -> IMenuTypeExtension.create(SearedInterfaceMenu::new));

    private Ae2Integration() {
    }

    /** Called from the mod constructor, only when AE2 is loaded. */
    public static void init(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        modEventBus.addListener(Ae2Integration::addCreativeTabItems);
        modEventBus.addListener(Ae2Integration::registerCapabilities);
    }

    private static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(TinkersRainbow.RAINBOW_TAB.getKey())) {
            event.accept(seared_interface_ITEM.get());
        }
    }

    /**
     * AE2 discovers connectable block entities through the {@code ae2:in_world_grid_node_host} block
     * capability, not through a plain instanceof check. Without this registration ME cables (and every other
     * AE2 device) cannot see the interface and it never joins an AE network.
     */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,
                seared_interface_BLOCK_ENTITY.get(),
                (blockEntity, context) -> blockEntity);
        // I/O bridge: external automation (AE interfaces, pipes, hoppers) can push items/fluids into the
        // smeltery through the interface. Output is handled by the interface itself through the ME network.
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                seared_interface_BLOCK_ENTITY.get(),
                (blockEntity, context) -> blockEntity.getItemInputHandler());
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                seared_interface_BLOCK_ENTITY.get(),
                (blockEntity, context) -> blockEntity.getFluidInputHandler());
    }
}
