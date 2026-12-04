package org.moliyy.tinkers_rainbow.crate;

import java.util.List;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageContainerMenu;

import org.moliyy.tinkers_rainbow.TinkersRainbow;


public class SophisticatedCrateIntegration implements CrateIntegration.Holder {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TinkersRainbow.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TinkersRainbow.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TinkersRainbow.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, TinkersRainbow.MODID);

    public static final DeferredBlock<SophisticatedBlueSteelCrateBlock> SOPHISTICATED_CRATE =
            BLOCKS.register("sophisticated_blue_steel_crate", () -> new SophisticatedBlueSteelCrateBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_BLUE)
                            .strength(4.0F, 12.0F)
                            .requiresCorrectToolForDrops()
                            .noLootTable()
                            .noOcclusion()
                            .sound(SoundType.METAL)));

    public static final DeferredItem<BlockItem> SOPHISTICATED_CRATE_ITEM =
            ITEMS.registerSimpleBlockItem(SOPHISTICATED_CRATE);

    @SuppressWarnings("ConstantConditions")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SophisticatedBlueSteelCrateBlockEntity>>
            SOPHISTICATED_CRATE_BLOCK_ENTITY = BLOCK_ENTITIES.register("sophisticated_blue_steel_crate",
            () -> BlockEntityType.Builder.of(SophisticatedBlueSteelCrateBlockEntity::new,
                    SOPHISTICATED_CRATE.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<?>> SOPHISTICATED_CRATE_GUI =
            MENUS.register("sophisticated_blue_steel_crate_gui",
                    () -> IMenuTypeExtension.create(StorageContainerMenu::fromBuffer));

    /** 由 {@link CrateIntegration#init(IEventBus)} 反射调用。 */
    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        modEventBus.addListener(SophisticatedCrateIntegration::addCreativeTabItems);
        modEventBus.addListener(SophisticatedCrateIntegration::registerCapabilities);
    }

    private static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(TinkersRainbow.RAINBOW_TAB.getKey())) {
            event.accept(SOPHISTICATED_CRATE_ITEM.get());
        }
    }

    @SuppressWarnings("ConstantValue")
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SOPHISTICATED_CRATE_BLOCK_ENTITY.get(),
                (blockEntity, context) -> blockEntity instanceof StorageBlockEntity storage
                        && storage.getStorageWrapper() != null
                        ? storage.getStorageWrapper().getInventoryForInputOutput()
                        : null);
    }

    // ---------------------------------------------------------------- Holder

    @Override
    public Item createStackUpgrade(int multiplier) {
        return new SophisticatedCrateStackUpgradeItem(multiplier);
    }

    @Override
    public boolean isSophisticated(BlockEntity blockEntity) {
        return blockEntity instanceof SophisticatedBlueSteelCrateBlockEntity;
    }

    @Override
    public List<Slot> createMenuSlots(BlockEntity blockEntity) {
        return SophisticatedMenuSlots.createSlots(blockEntity);
    }

    @Override
    public ItemStack createDrop(BlockEntity blockEntity, BlockState state) {
        return blockEntity instanceof SophisticatedBlueSteelCrateBlockEntity crate
                ? crate.createPackedItem(state)
                : null;
    }

    @Override
    public void clearAll(BlockEntity blockEntity) {
        if (blockEntity instanceof SophisticatedBlueSteelCrateBlockEntity crate) {
            crate.clearAll();
        }
    }

    @SuppressWarnings("ConstantValue")
    @Override
    public IItemHandler getItemHandler(BlockEntity blockEntity) {
        if (blockEntity instanceof StorageBlockEntity storage && storage.getStorageWrapper() != null) {
            return storage.getStorageWrapper().getInventoryForInputOutput();
        }
        return null;
    }
}
