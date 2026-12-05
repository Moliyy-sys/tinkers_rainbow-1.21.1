package org.moliyy.tinkers_rainbow.flux;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.moliyy.tinkers_rainbow.modifiers.FluxInjectionModifier;
import org.moliyy.tinkers_rainbow.modifiers.WindEnergyModifier;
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

public class WindEnergyRecipe implements ITinkerStationRecipe, IDisplayModifierRecipe {
    public static final RecordLoadable<WindEnergyRecipe> LOADER = new SingletonLoader<>(new WindEnergyRecipe());

    private static final ResourceLocation WIND_GENERATOR =
            ResourceLocation.fromNamespaceAndPath("mekanismgenerators", "wind_generator");
    private static final int MAX_TOOL_DISPLAY = 12;

    /** 风力发电机物品；没装 Mekanism Generators 时是空气，配方不会匹配。 */
    private static Item windGenerator() {
        return BuiltInRegistries.ITEM.get(WIND_GENERATOR);
    }

    @Override
    public boolean matches(ITinkerStationContainer container, Level level) {
        ToolStack tool = container.getTinkerable();
        if (tool == null || !ToolStack.isInitialized(container.getTinkerableStack())) {
            return false;
        }
        if (!FluxInjectionModifier.has(tool) || WindEnergyModifier.has(tool)) {
            return false;
        }
        if (tool.getFreeSlots(SlotType.UPGRADE) <= 0) {
            return false;
        }
        return findGenerator(container) >= 0;
    }

    @Override
    public RecipeResult<LazyToolStack> getValidatedResult(ITinkerStationContainer container, RegistryAccess access) {
        ToolStack tool = container.getTinkerable();
        if (tool == null) {
            return RecipeResult.pass();
        }
        if (!FluxInjectionModifier.has(tool)) {
            return RecipeResult.failure("recipe.tinkers_rainbow.wind_clean_energy.needs_flux");
        }
        if (WindEnergyModifier.has(tool)) {
            return RecipeResult.failure("recipe.tinkers_rainbow.wind_clean_energy.already");
        }
        if (tool.getFreeSlots(SlotType.UPGRADE) <= 0) {
            return RecipeResult.failure("recipe.tinkers_rainbow.wind_clean_energy.no_slots");
        }
        if (findGenerator(container) < 0) {
            return RecipeResult.pass();
        }
        ToolStack result = tool.copy();
        result.getPersistentData().addSlots(SlotType.UPGRADE, -1);
        result.addModifier(WindEnergyModifier.ID, 1);
        Component error = result.tryValidate();
        if (error != null) {
            return RecipeResult.failure(error);
        }
        return ITinkerStationRecipe.success(result, container);
    }

    private static int findGenerator(ITinkerStationContainer container) {
        Item generator = windGenerator();
        for (int i = 0; i < container.getInputCount(); i++) {
            ItemStack input = container.getInput(i);
            if (!input.isEmpty() && input.is(generator)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FluxRegistry.WIND_ENERGY_SERIALIZER.get();
    }

    // ------------------------------------------------------------------
    // JEI 展示
    // ------------------------------------------------------------------

    @Override
    public Modifier getModifier() {
        return FluxRegistry.WIND_CLEAN_ENERGY.get();
    }

    @Override
    public ModifierEntry getDisplayResult() {
        return new ModifierEntry(WindEnergyModifier.ID, 1);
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
        Item generator = windGenerator();
        if (slot != 0 || generator == null || generator == net.minecraft.world.item.Items.AIR) {
            return List.of();
        }
        return List.of(new ItemStack(generator));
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
        List<ItemStack> tools = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof IModifiable)) {
                continue;
            }
            ItemStack stack = IDisplayModifierRecipe.MAP_TOOL_FOR_RENDERING.apply(item);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            if (withModifier) {
                stack = IDisplayModifierRecipe.withModifiers(stack,
                        List.of(new ModifierEntry(WindEnergyModifier.ID, 1)));
            }
            tools.add(stack);
            if (tools.size() >= MAX_TOOL_DISPLAY) {
                break;
            }
        }
        return tools;
    }
}
