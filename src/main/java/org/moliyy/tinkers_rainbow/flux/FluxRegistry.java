package org.moliyy.tinkers_rainbow.flux;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.charm.CuriosCompat;
import org.moliyy.tinkers_rainbow.modifiers.FluxInjectionModifier;
import org.moliyy.tinkers_rainbow.modifiers.WindEnergyModifier;
import slimeknights.mantle.recipe.helper.LoadableRecipeSerializer;
import slimeknights.tconstruct.library.modifiers.util.ModifierDeferredRegister;
import slimeknights.tconstruct.library.modifiers.util.StaticModifier;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;


public final class FluxRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TinkersRainbow.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, TinkersRainbow.MODID);
    public static final ModifierDeferredRegister MODIFIERS = ModifierDeferredRegister.create(TinkersRainbow.MODID);

    /** 四个等级的蓝钢电容 */
    public static final Map<CapacitorTier, DeferredItem<BlueSteelCapacitorItem>> CAPACITORS =
            new EnumMap<>(CapacitorTier.class);

    static {
        for (CapacitorTier tier : CapacitorTier.values()) {
            CAPACITORS.put(tier, ITEMS.register(tier.itemName(),
                    () -> new BlueSteelCapacitorItem(new Item.Properties().stacksTo(1), tier)));
        }
    }

    public static DeferredItem<BlueSteelCapacitorItem> capacitor(CapacitorTier tier) {
        return CAPACITORS.get(tier);
    }

    public static List<DeferredItem<BlueSteelCapacitorItem>> allCapacitors() {
        return List.copyOf(CAPACITORS.values());
    }

    @SuppressWarnings("deprecation")
    public static final StaticModifier<FluxInjectionModifier> FLUX_INJECTION =
            MODIFIERS.register("flux_injection", FluxInjectionModifier::new);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FluxInjectionRecipe>>
            FLUX_INJECTION_SERIALIZER = SERIALIZERS.register("flux_injection",
            () -> LoadableRecipeSerializer.of(FluxInjectionRecipe.LOADER));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ThousandForgedFusionRecipe>>
            THOUSAND_FORGED_FUSION_SERIALIZER = SERIALIZERS.register("thousand_forged_fusion",
            () -> LoadableRecipeSerializer.of(ThousandForgedFusionRecipe.LOADER));

    @SuppressWarnings("deprecation")
    public static final StaticModifier<WindEnergyModifier> WIND_CLEAN_ENERGY =
            MODIFIERS.register("wind_clean_energy", WindEnergyModifier::new);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<WindEnergyRecipe>>
            WIND_ENERGY_SERIALIZER = SERIALIZERS.register("wind_clean_energy",
            () -> LoadableRecipeSerializer.of(WindEnergyRecipe.LOADER));

    private FluxRegistry() {
    }

    public static void init(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        MODIFIERS.register(modEventBus);
        SERIALIZERS.register(modEventBus);
        modEventBus.addListener(FluxRegistry::registerCapabilities);
        modEventBus.addListener(FluxRegistry::commonSetup);
        modEventBus.addListener(FluxChunks::register);
        CapacitorChargeHandler.register();
    }

    private static void commonSetup(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {

            for (DeferredItem<BlueSteelCapacitorItem> capacitor : allCapacitors()) {
                CuriosCompat.register(capacitor.get(), CuriosCompat.CAPACITOR_SLOT);
            }
        });
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        for (DeferredItem<BlueSteelCapacitorItem> capacitor : allCapacitors()) {
            event.registerItem(Capabilities.EnergyStorage.ITEM,
                    (stack, context) -> new CapacitorEnergy(stack), capacitor.get());
        }

        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof IModifiable) {
                event.registerItem(Capabilities.EnergyStorage.ITEM,
                        (stack, context) -> new ToolEnergy(stack), item);
            }
        }
    }


    private static final class CapacitorEnergy implements IEnergyStorage {
        private final ItemStack stack;

        private CapacitorEnergy(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int stored = FluxEnergy.getStored(stack);
            int accepted = Math.min(maxReceive, FluxEnergy.getCapacity(stack) - stored);
            if (accepted <= 0) {
                return 0;
            }
            if (!simulate) {
                FluxEnergy.setStored(stack, stored + accepted);
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            int stored = FluxEnergy.getStored(stack);
            int extracted = Math.min(maxExtract, stored);
            if (extracted <= 0) {
                return 0;
            }
            if (!simulate) {
                FluxEnergy.setStored(stack, stored - extracted);
            }
            return extracted;
        }

        @Override
        public int getEnergyStored() {
            return FluxEnergy.getStored(stack);
        }

        @Override
        public int getMaxEnergyStored() {
            return FluxEnergy.getCapacity(stack);
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }

    /** 通量注入过的匠魂工具：FE 存在工具的持久化数据里。 */
    private static final class ToolEnergy implements IEnergyStorage {
        private final ItemStack stack;

        private ToolEnergy(ItemStack stack) {
            this.stack = stack;
        }

        private ToolStack tool() {
            if (stack.isEmpty() || !ToolStack.isInitialized(stack)) {
                return null;
            }
            ToolStack tool = ToolStack.from(stack);
            return FluxInjectionModifier.hasModifier(tool) ? tool : null;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            ToolStack tool = tool();
            if (tool == null) {
                return 0;
            }
            int stored = FluxEnergy.getToolEnergy(tool);
            int accepted = Math.min(maxReceive, FluxEnergy.getToolCapacity(tool) - stored);
            if (accepted <= 0) {
                return 0;
            }
            if (!simulate) {
                FluxEnergy.setToolEnergy(tool, stored + accepted);
                tool.updateStack(stack);
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            ToolStack tool = tool();
            if (tool == null) {
                return 0;
            }
            int stored = FluxEnergy.getToolEnergy(tool);
            int extracted = Math.min(maxExtract, stored);
            if (extracted <= 0) {
                return 0;
            }
            if (!simulate) {
                FluxEnergy.setToolEnergy(tool, stored - extracted);
                tool.updateStack(stack);
            }
            return extracted;
        }

        @Override
        public int getEnergyStored() {
            ToolStack tool = tool();
            return tool == null ? 0 : FluxEnergy.getToolEnergy(tool);
        }

        @Override
        public int getMaxEnergyStored() {
            ToolStack tool = tool();
            return tool == null ? 0 : FluxEnergy.getToolCapacity(tool);
        }

        @Override
        public boolean canExtract() {
            return tool() != null;
        }

        @Override
        public boolean canReceive() {
            return tool() != null;
        }
    }
}
