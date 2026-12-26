package org.moliyy.tinkers_rainbow.flux;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.charm.CharmRegistry;
import org.moliyy.tinkers_rainbow.charm.CuriosCompat;
import org.moliyy.tinkers_rainbow.charm.HundredForgedCharmItem;
import org.moliyy.tinkers_rainbow.items.RainbowItems;
import org.moliyy.tinkers_rainbow.modifiers.FluxInjectionModifier;
import org.moliyy.tinkers_rainbow.modifiers.RainbowModifiers;
import org.moliyy.tinkers_rainbow.modifiers.ThousandForgedModifier;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.data.loadable.record.SingletonLoader;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.recipe.RecipeResult;
import slimeknights.tconstruct.library.recipe.modifiers.adding.IDisplayModifierRecipe;
import slimeknights.tconstruct.library.recipe.tinkerstation.ITinkerStationContainer;
import slimeknights.tconstruct.library.recipe.tinkerstation.ITinkerStationRecipe;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.nbt.LazyToolStack;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/**
 * Thousand Forged Fusion: consumes one Curios item, three blue steel blocks
 * and one Rio ingot, plus the configured ability slots, and records the
 * curio on the charm. The recorded item's attribute modifiers are then
 * applied while the charm is worn. Capacitors are handled as a special case
 * that transfers their FE storage to the charm, replacing Flux Injection.
 */
public class ThousandForgedFusionRecipe implements ITinkerStationRecipe, IDisplayModifierRecipe {
    public static final RecordLoadable<ThousandForgedFusionRecipe> LOADER =
            new SingletonLoader<>(new ThousandForgedFusionRecipe());

    public static final int MAX_FUSED_CURIOS = 64;
    private static volatile List<ItemStack> fusableCurioDisplayCache;
    private static final ResourceLocation DATA_KEY =
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "thousand_forged_curios");

    @Override
    public boolean matches(ITinkerStationContainer container, Level level) {
        return canFuse(container, false);
    }

    /** Shared match check used by both Thousand Forged Fusion and charm Flux Injection. */
    public static boolean canFuse(ITinkerStationContainer container, boolean capacitorsOnly) {
        ToolStack tool = container.getTinkerable();
        if (tool == null || !isCharm(container.getTinkerableStack())) {
            return false;
        }
        if (findStorageCurio(container, capacitorsOnly) >= 0) {
            return false;
        }
        // A valid capacitor still uses the normal fusion path.
        if (findCurio(container, capacitorsOnly) < 0 || !hasMaterials(container)) {
            return false;
        }
        return tool.getFreeSlots(SlotType.ABILITY) >= ConfigSlots.abilitySlots();
    }

    @Override
    public RecipeResult<LazyToolStack> getValidatedResult(ITinkerStationContainer container, RegistryAccess access) {
        return fuse(container, access, false);
    }

    /**
     * Shared fusion implementation. Flux Injection calls this with
     * {@code capacitorsOnly = true}; Thousand Forged Fusion calls it with
     * {@code false}, allowing every fusable Curio.
     */
    public static RecipeResult<LazyToolStack> fuse(ITinkerStationContainer container, RegistryAccess access,
                                                   boolean capacitorsOnly) {
        ToolStack tool = container.getTinkerable();
        if (tool == null || !isCharm(container.getTinkerableStack())) {
            return RecipeResult.pass();
        }
        int curioSlot = findCurio(container, capacitorsOnly);
        if (curioSlot < 0) {
            if (findStorageCurio(container, capacitorsOnly) >= 0) {
                return RecipeResult.failure("recipe.tinkers_rainbow.thousand_forged.storage");
            }
            return RecipeResult.pass();
        }
        ItemStack curioStack = container.getInput(curioSlot);
        if (curioStack.getItem() instanceof HundredForgedCharmItem) {
            return RecipeResult.failure("recipe.tinkers_rainbow.thousand_forged.duplicate");
        }
        if (isStorageCurio(curioStack)) {
            return RecipeResult.failure("recipe.tinkers_rainbow.thousand_forged.storage");
        }
        int abilitySlots = ConfigSlots.abilitySlots();
        if (tool.getFreeSlots(SlotType.ABILITY) < abilitySlots) {
            return RecipeResult.failure("recipe.tinkers_rainbow.thousand_forged.no_slots", abilitySlots);
        }
        if (!hasMaterials(container)) {
            return RecipeResult.failure("recipe.tinkers_rainbow.thousand_forged.materials");
        }
        String curioId = BuiltInRegistries.ITEM.getKey(curioStack.getItem()).toString();
        List<String> known = readCurios(tool);
        boolean capacitor = BlueSteelCapacitorItem.isCapacitor(curioStack);
        boolean already = known.contains(curioId);
        if (already && !capacitor) {
            return RecipeResult.failure("recipe.tinkers_rainbow.thousand_forged.duplicate");
        }
        if (!already && known.size() >= MAX_FUSED_CURIOS) {
            return RecipeResult.failure("recipe.tinkers_rainbow.thousand_forged.too_many", MAX_FUSED_CURIOS);
        }
        if (capacitor) {
            if (already) {
                return RecipeResult.failure("recipe.tinkers_rainbow.thousand_forged.capacitor");
            }
            if (ThousandForgedModifier.hasFlux(tool)) {
                return RecipeResult.failure("recipe.tinkers_rainbow.thousand_forged.flux_already");
            }
        }

        ToolStack result = tool.copy();
        result.getPersistentData().addSlots(SlotType.ABILITY, -abilitySlots);
        result.addModifier(ThousandForgedModifier.ID, 1);

        if (capacitor) {
            result.addModifier(FluxInjectionModifier.ID, 1);
            FluxEnergy.setToolCapacity(result, FluxEnergy.getCapacity(curioStack));
            FluxEnergy.setToolEnergy(result, FluxEnergy.getStored(curioStack));
        }
        if (!already) {
            known.add(curioId);
            writeCurios(result, known);
        }
        List<ItemStack> savedCurios = new ArrayList<>(ThousandForgedModifier.getFusedCurios(tool, access));
        if (!already) {
            savedCurios.add(curioStack.copy());
            ThousandForgedModifier.saveCurios(result, access, savedCurios);
        }

        Component error = result.tryValidate();
        if (error != null) {
            return RecipeResult.failure(error);
        }
        return ITinkerStationRecipe.success(result, container);
    }

    public static boolean isCharm(ItemStack stack) {
        return stack != null && stack.is(CharmRegistry.HUNDRED_FORGED_CHARM.get());
    }

    private static boolean hasMaterials(ITinkerStationContainer container) {
        int blueBlocks = 0;
        int rio = 0;
        for (int i = 0; i < container.getInputCount(); i++) {
            ItemStack stack = container.getInput(i);
            if (stack.is(RainbowItems.BLUE_STEEL_BLOCK_ITEM.get())) {
                blueBlocks += stack.getCount();
            } else if (stack.is(RainbowItems.RIO_INGOT.get())) {
                rio += stack.getCount();
            }
        }
        return blueBlocks >= 3 && rio >= 1;
    }

    /**
     * Backpacks and other storage curios would lose their contents when fused
     * because only the item id is recorded. Reject them defensively.
     */
    public static boolean isStorageCurio(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (stack.has(DataComponents.CONTAINER)
                || stack.has(DataComponents.BUNDLE_CONTENTS)
                || stack.has(DataComponents.CONTAINER_LOOT)) {
            return true;
        }
        try {
            if (stack.getCapability(Capabilities.ItemHandler.ITEM) != null) {
                return true;
            }
        } catch (Throwable ignored) {
            // Mods may expose item inventories lazily; a lookup failure is not storage.
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String path = id == null ? "" : id.getPath().toLowerCase(Locale.ROOT);
        String simpleName = stack.getItem().getClass().getSimpleName().toLowerCase(Locale.ROOT);
        return hasStorageKeyword(path) || hasStorageKeyword(simpleName);
    }

    /** Returns a container slot so the UI can explain why it was rejected. */
    private static int findStorageCurio(ITinkerStationContainer container, boolean capacitorsOnly) {
        for (int i = 0; i < container.getInputCount(); i++) {
            ItemStack stack = container.getInput(i);
            if (stack.isEmpty() || stack.getItem() instanceof HundredForgedCharmItem) {
                continue;
            }
            if (BlueSteelCapacitorItem.isCapacitor(stack)) {
                if (isStorageCurio(stack)) {
                    return i;
                }
                continue;
            }
            if (!capacitorsOnly && CuriosCompat.isCurioItem(stack) && isStorageCurio(stack)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean hasStorageKeyword(String name) {
        return name.contains("backpack")
                || name.contains("back_pack")
                || name.contains("satchel")
                || name.contains("pouch")
                || name.contains("rucksack")
                || name.contains("inventory")
                || name.equals("bag")
                || name.endsWith("_bag")
                || name.startsWith("bag_")
                || name.contains("_bag_");
    }

    public static boolean isFusableCurio(ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.getItem() instanceof HundredForgedCharmItem) {
            return false;
        }
        if (isStorageCurio(stack)) {
            return false;
        }
        return BlueSteelCapacitorItem.isCapacitor(stack) || CuriosCompat.isCurioItem(stack);
    }

    /** All fusable curios for JEI. Cached because JEI asks again every frame. */
    public static List<ItemStack> getFusableCurioStacks() {
        List<ItemStack> cached = fusableCurioDisplayCache;
        if (cached != null) {
            return cached;
        }
        synchronized (ThousandForgedFusionRecipe.class) {
            cached = fusableCurioDisplayCache;
            if (cached != null) {
                return cached;
            }
            List<ItemStack> result = new ArrayList<>();
            Set<ResourceLocation> seen = new HashSet<>();
            for (Item item : BuiltInRegistries.ITEM) {
                ItemStack stack = new ItemStack(item);
                if (!isFusableCurio(stack)) {
                    continue;
                }
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                if (seen.add(id)) {
                    result.add(stack);
                }
            }
            cached = List.copyOf(result);
            fusableCurioDisplayCache = cached;
            return cached;
        }
    }

    /** Clears the JEI cache after datapacks or mods register new curios. */
    public static void clearDisplayCache() {
        fusableCurioDisplayCache = null;
    }

    private static int findCurio(ITinkerStationContainer container, boolean capacitorsOnly) {
        for (int i = 0; i < container.getInputCount(); i++) {
            ItemStack stack = container.getInput(i);
            if (stack.isEmpty() || stack.getItem() instanceof HundredForgedCharmItem || isStorageCurio(stack)) {
                continue;
            }
            if (BlueSteelCapacitorItem.isCapacitor(stack)) {
                return i;
            }
            if (!capacitorsOnly && CuriosCompat.isCurioItem(stack)) {
                return i;
            }
        }
        return -1;
    }

    private static List<String> readCurios(ToolStack tool) {
        List<String> result = new ArrayList<>();
        var list = tool.getPersistentData().getList(DATA_KEY, 8);
        int limit = Math.min(list.size(), MAX_FUSED_CURIOS);
        for (int i = 0; i < limit; i++) {
            result.add(list.getString(i));
        }
        return result;
    }

    private static void writeCurios(ToolStack tool, List<String> ids) {
        var list = new net.minecraft.nbt.ListTag();
        for (String id : ids) {
            list.add(net.minecraft.nbt.StringTag.valueOf(id));
        }
        tool.getPersistentData().put(DATA_KEY, list);
    }

    public static void writeCurios(IToolStackView tool, List<String> ids) {
        var list = new net.minecraft.nbt.ListTag();
        for (String id : ids) {
            list.add(net.minecraft.nbt.StringTag.valueOf(id));
        }
        tool.getPersistentData().put(DATA_KEY, list);
    }

    @Override
    public void updateInputs(LazyToolStack result, slimeknights.tconstruct.library.recipe.tinkerstation.IMutableTinkerStationContainer container, boolean isServer) {
        consumeFusionInputs(container, false);
    }

    /** Shared input consumption for a charm fusion (capacitor or Curio). */
    public static void consumeFusionInputs(slimeknights.tconstruct.library.recipe.tinkerstation.IMutableTinkerStationContainer container,
                                           boolean capacitorsOnly) {
        int curioSlot = findCurio(container, capacitorsOnly);
        int blueBlocks = 0;
        int rioSlot = -1;
        for (int i = 0; i < container.getInputCount(); i++) {
            ItemStack stack = container.getInput(i);
            if (stack.is(RainbowItems.BLUE_STEEL_BLOCK_ITEM.get())) {
                blueBlocks += stack.getCount();
            } else if (stack.is(RainbowItems.RIO_INGOT.get()) && rioSlot < 0) {
                rioSlot = i;
            }
        }
        if (curioSlot >= 0) {
            container.shrinkInput(curioSlot, 1);
        }
        int remainingBlocks = Math.min(3, blueBlocks);
        for (int i = 0; i < container.getInputCount() && remainingBlocks > 0; i++) {
            ItemStack stack = container.getInput(i);
            if (stack.is(RainbowItems.BLUE_STEEL_BLOCK_ITEM.get())) {
                int take = Math.min(remainingBlocks, stack.getCount());
                container.shrinkInput(i, take);
                remainingBlocks -= take;
            }
        }
        if (rioSlot >= 0) {
            container.shrinkInput(rioSlot, 1);
        }
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FluxRegistry.THOUSAND_FORGED_FUSION_SERIALIZER.get();
    }

    @Override
    public Modifier getModifier() {
        return RainbowModifiers.thousand_forged.get();
    }

    @Override
    public ModifierEntry getDisplayResult() {
        return new ModifierEntry(ThousandForgedModifier.ID, 1);
    }

    @Override
    public SlotType.SlotCount getSlots() {
        return new SlotType.SlotCount(SlotType.ABILITY, ConfigSlots.abilitySlots());
    }

    @Override
    public int getInputCount() {
        return 3;
    }

    @Override
    public List<ItemStack> getDisplayItems(int slot) {
        return switch (slot) {
            case 0 -> getFusableCurioStacks();
            case 1 -> List.of(new ItemStack(RainbowItems.BLUE_STEEL_BLOCK_ITEM.get(), 3));
            case 2 -> List.of(new ItemStack(RainbowItems.RIO_INGOT.get()));
            default -> List.of();
        };
    }

    @Override
    public List<ItemStack> getToolWithoutModifier() {
        return sampleTools(false);
    }

    @Override
    public List<ItemStack> getToolWithModifier() {
        return sampleTools(true);
    }

    private static List<ItemStack> sampleTools(boolean withModifier) {
        ItemStack stack = IDisplayModifierRecipe.MAP_TOOL_FOR_RENDERING.apply(CharmRegistry.HUNDRED_FORGED_CHARM.get());
        if (stack == null || stack.isEmpty()) {
            return List.of();
        }
        if (withModifier) {
            stack = IDisplayModifierRecipe.withModifiers(stack,
                    List.of(new ModifierEntry(ThousandForgedModifier.ID, 1)));
        }
        return List.of(stack);
    }

    private static final class ConfigSlots {
        private ConfigSlots() {
        }

        private static int abilitySlots() {
            return org.moliyy.tinkers_rainbow.Config.COMMON.thousandForgedAbilitySlots.get();
        }
    }
}
