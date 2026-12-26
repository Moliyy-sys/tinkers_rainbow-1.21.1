package org.moliyy.tinkers_rainbow.modifiers;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.flux.FluxEnergy;
import slimeknights.mantle.client.TooltipKey;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.hook.display.TooltipModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InventoryTickModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

public class WindEnergyModifier extends Modifier implements InventoryTickModifierHook, TooltipModifierHook {
    public static final ModifierId ID =
            new ModifierId(ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "wind_clean_energy"));

    public static final int FE_PER_SECOND = 160;

    public static final int FE_PER_TICK = FE_PER_SECOND ;

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.INVENTORY_TICK, ModifierHooks.TOOLTIP);
    }

    public static boolean has(IToolStackView tool) {
        if (tool == null) {
            return false;
        }
        ModifierEntry entry = tool.getModifier(ID);
        return entry != null && entry.getLevel() > 0 && ID.equals(entry.getId());
    }

    @Override
    public void onInventoryTick(IToolStackView tool, ModifierEntry modifier, Level world, LivingEntity holder,
                               int itemSlot, boolean isSelected, boolean isCorrectSlot, ItemStack stack) {
        if (world.isClientSide || stack.isEmpty()) {
            return;
        }
        ToolStack toolStack = ToolStack.from(stack);
        if (!FluxInjectionModifier.hasModifier(toolStack)) {
            return;
        }
        int capacity = FluxEnergy.getToolCapacity(toolStack);
        int stored = FluxEnergy.getToolEnergy(toolStack);
        if (stored >= capacity) {
            return;
        }
        int produced = FE_PER_TICK * Math.max(1, modifier.getLevel());
        FluxEnergy.setToolEnergy(toolStack, (int) Math.min((long) capacity, (long) stored + produced));
        toolStack.updateStack(stack);
    }

    @Override
    public List<Component> getDescriptionList() {
        return List.of(
                Component.translatable("modifier.tinkers_rainbow.wind_clean_energy.description"),
                Component.translatable("recipe.tinkers_rainbow.wind_clean_energy.needs_flux"));
    }

    @Override
    public void addTooltip(IToolStackView tool, ModifierEntry modifier, @Nullable Player player,
                           List<Component> tooltip, TooltipKey key, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.tinkers_rainbow.wind_clean_energy.rate",
                        FE_PER_SECOND * Math.max(1, modifier.getLevel()))
                .withStyle(ChatFormatting.AQUA));
    }
}
