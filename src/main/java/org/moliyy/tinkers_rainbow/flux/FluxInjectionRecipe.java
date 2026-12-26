package org.moliyy.tinkers_rainbow.flux;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.moliyy.tinkers_rainbow.modifiers.FluxInjectionModifier;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.data.loadable.record.SingletonLoader;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.recipe.RecipeResult;
import slimeknights.tconstruct.library.recipe.modifiers.adding.IDisplayModifierRecipe;
import slimeknights.tconstruct.library.recipe.tinkerstation.ITinkerStationContainer;
import slimeknights.tconstruct.library.recipe.tinkerstation.ITinkerStationRecipe;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.LazyToolStack;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

public class FluxInjectionRecipe implements ITinkerStationRecipe, IDisplayModifierRecipe {
    public static final RecordLoadable<FluxInjectionRecipe> LOADER = new SingletonLoader<>(new FluxInjectionRecipe());


    private static final int MAX_TOOL_DISPLAY = 24;

    @Override
    public boolean matches(ITinkerStationContainer container, Level level) {
        if (ThousandForgedFusionRecipe.canFuse(container, true)) {
            return true;
        }
        ToolStack tool = container.getTinkerable();
        if (tool == null || !ToolStack.isInitialized(container.getTinkerableStack())) {
            return false;
        }
        if (ThousandForgedFusionRecipe.isCharm(container.getTinkerableStack())
                || org.moliyy.tinkers_rainbow.modifiers.ThousandForgedModifier.has(tool)) {
            return false;
        }
        if (findCapacitor(container) < 0) {
            return false;
        }
        return FluxInjectionModifier.hasModifier(tool) || tool.getFreeSlots(SlotType.UPGRADE) > 0;
    }

    @Override
    public RecipeResult<LazyToolStack> getValidatedResult(ITinkerStationContainer container, RegistryAccess access) {
        if (ThousandForgedFusionRecipe.isCharm(container.getTinkerableStack())
                && findCapacitor(container) >= 0) {
            return ThousandForgedFusionRecipe.fuse(container, access, true);
        }
        ToolStack tool = container.getTinkerable();
        if (tool == null) {
            return RecipeResult.pass();
        }
        if (org.moliyy.tinkers_rainbow.modifiers.ThousandForgedModifier.has(tool)) {
            return RecipeResult.failure("recipe.tinkers_rainbow.thousand_forged.flux_in_thousand");
        }
        int slot = findCapacitor(container);
        if (slot < 0) {
            return RecipeResult.pass();
        }
        ItemStack capacitor = container.getInput(slot);
        int newCapacity = FluxEnergy.getCapacity(capacitor);
        int capacitorEnergy = FluxEnergy.getStored(capacitor);

        ToolStack result = tool.copy();
        if (FluxInjectionModifier.has(tool)) {
            int toolCapacity = FluxEnergy.getToolCapacity(tool);
            if (newCapacity <= toolCapacity && capacitorEnergy <= 0) {

                return RecipeResult.failure("recipe.tinkers_rainbow.flux_injection.already");
            }

            int targetCapacity = Math.max(toolCapacity, newCapacity);
            long merged = (long) FluxEnergy.getToolEnergy(tool) + capacitorEnergy;
            FluxEnergy.setToolCapacity(result, targetCapacity);
            FluxEnergy.setToolEnergy(result, (int) Math.min(merged, targetCapacity));
        } else {
            if (tool.getFreeSlots(SlotType.UPGRADE) <= 0) {
                return RecipeResult.failure("recipe.tinkers_rainbow.flux_injection.no_slots");
            }
            result.getPersistentData().addSlots(SlotType.UPGRADE, -1);
            result.addModifier(FluxInjectionModifier.ID, 1);
            FluxEnergy.setToolCapacity(result, newCapacity);
            FluxEnergy.setToolEnergy(result, capacitorEnergy);
        }
        Component error = result.tryValidate();
        if (error != null) {
            return RecipeResult.failure(error);
        }
        return ITinkerStationRecipe.success(result, container);
    }

    /** 找到材料槽里的蓝钢电容；同时有多枚时取等级最高的那枚。 */
    public static int findCapacitor(ITinkerStationContainer container) {
        int best = -1;
        int bestCapacity = -1;
        for (int i = 0; i < container.getInputCount(); i++) {
            ItemStack input = container.getInput(i);
            if (!BlueSteelCapacitorItem.isCapacitor(input)) {
                continue;
            }
            int capacity = FluxEnergy.getCapacity(input);
            if (capacity > bestCapacity) {
                bestCapacity = capacity;
                best = i;
            }
        }
        return best;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FluxRegistry.FLUX_INJECTION_SERIALIZER.get();
    }


    @Override
    public Modifier getModifier() {
        return FluxRegistry.FLUX_INJECTION.get();
    }

    @Override
    public ModifierEntry getDisplayResult() {
        return new ModifierEntry(FluxInjectionModifier.ID, 1);
    }

    @Override
    public SlotType.SlotCount getSlots() {
        return new SlotType.SlotCount(SlotType.UPGRADE, 1);
    }

    @Override
    public int getInputCount() {
        return 1;
    }

    @Override
    public List<ItemStack> getDisplayItems(int slot) {
        if (slot != 0) {
            return List.of();
        }
        // 四档电容都能用来强化，JEI 里把它们全列出来（JEI 会做成循环切换的展示）
        List<ItemStack> capacitors = new ArrayList<>();
        for (CapacitorTier tier : CapacitorTier.values()) {
            capacitors.add(new ItemStack(FluxRegistry.capacitor(tier).get()));
        }
        return capacitors;
    }

    @Override
    public List<ItemStack> getToolWithoutModifier() {
        return sampleTools(false);
    }

    @Override
    public void updateInputs(LazyToolStack result,
                             slimeknights.tconstruct.library.recipe.tinkerstation.IMutableTinkerStationContainer container,
                             boolean isServer) {
        if (ThousandForgedFusionRecipe.isCharm(container.getTinkerableStack())) {
            ThousandForgedFusionRecipe.consumeFusionInputs(container, true);
            return;
        }
        int capacitor = findCapacitor(container);
        if (capacitor >= 0) {
            container.shrinkInput(capacitor, 1);
        }
    }

    @Override
    public List<ItemStack> getToolWithModifier() {
        return sampleTools(true);
    }

    private static List<ItemStack> sampleTools(boolean withModifier) {
        List<ItemStack> tools = new ArrayList<>();
        Set<ResourceLocation> seen = new HashSet<>();

        ItemStack charm = displayStack(org.moliyy.tinkers_rainbow.charm.CharmRegistry.HUNDRED_FORGED_CHARM.get(),
                withModifier);
        if (charm != null) {
            tools.add(charm);
            seen.add(org.moliyy.tinkers_rainbow.charm.CharmRegistry.CHARM_DEFINITION.getId());
        }

        for (Item item : BuiltInRegistries.ITEM) {
            if (tools.size() >= MAX_TOOL_DISPLAY) {
                break;
            }
            if (!(item instanceof IModifiable modifiable)) {
                continue;
            }
            var definition = modifiable.getToolDefinition();
            if (definition == null || definition == slimeknights.tconstruct.library.tools.definition.ToolDefinition.EMPTY) {
                continue;
            }
            if (!seen.add(definition.getId())) {
                continue;
            }
            ItemStack stack = displayStack(item, withModifier);
            if (stack != null) {
                tools.add(stack);
            }
        }
        return tools;
    }

    private static ItemStack displayStack(Item item, boolean withModifier) {
        ItemStack stack = IDisplayModifierRecipe.MAP_TOOL_FOR_RENDERING.apply(item);
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        if (withModifier) {
            stack = IDisplayModifierRecipe.withModifiers(stack,
                    List.of(new ModifierEntry(FluxInjectionModifier.ID, 1)));
        }
        return stack;
    }
}
