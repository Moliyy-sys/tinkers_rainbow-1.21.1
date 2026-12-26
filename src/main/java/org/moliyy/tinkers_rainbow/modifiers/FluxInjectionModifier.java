package org.moliyy.tinkers_rainbow.modifiers;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TooltipFlag;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.flux.FluxEnergy;
import slimeknights.mantle.client.TooltipKey;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.hook.behavior.ToolDamageModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.display.TooltipModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;


public class FluxInjectionModifier extends Modifier implements ToolDamageModifierHook, TooltipModifierHook {
    public static final ModifierId ID =
            new ModifierId(ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "flux_injection"));

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.TOOL_DAMAGE, ModifierHooks.TOOLTIP);
    }


    public static boolean has(IToolStackView tool) {
        if (tool == null) {
            return false;
        }
        if (ThousandForgedModifier.has(tool)) {
            return false;
        }
        ModifierEntry entry = tool.getModifier(ID);
        return entry != null && entry.getLevel() > 0 && ID.equals(entry.getId());
    }

    /** The actual modifier on the tool, including flux folded into a Thousand Forged charm. */
    public static boolean hasModifier(IToolStackView tool) {
        if (tool == null) {
            return false;
        }
        ModifierEntry entry = tool.getModifier(ID);
        return entry != null && entry.getLevel() > 0 && ID.equals(entry.getId());
    }

    @Override
    public int onDamageTool(IToolStackView tool, ModifierEntry modifier, int amount, LivingEntity holder) {
        if (amount <= 0) {
            return amount;
        }
        int stored = FluxEnergy.getToolEnergy(tool);
        if (stored <= 0) {
            return amount;
        }
        int needed = amount * FluxEnergy.FE_PER_DURABILITY;
        if (stored >= needed) {
            FluxEnergy.setToolEnergy(tool, stored - needed);
            return 0;
        }

        int covered = stored / FluxEnergy.FE_PER_DURABILITY;
        FluxEnergy.setToolEnergy(tool, stored - covered * FluxEnergy.FE_PER_DURABILITY);
        return amount - covered;
    }

    @Override
    public void addTooltip(IToolStackView tool, ModifierEntry modifier, @Nullable Player player,
                           List<Component> tooltip, TooltipKey key, TooltipFlag flag) {
        if (ThousandForgedModifier.has(tool)) {
            return;
        }
        tooltip.add(Component.translatable("tooltip.tinkers_rainbow.flux_injection.energy",
                        FluxEnergy.getToolEnergy(tool), FluxEnergy.getToolCapacity(tool))
                .withStyle(style -> style.withColor(0xFF3B30)));
        tooltip.add(Component.translatable("tooltip.tinkers_rainbow.flux_injection.rate",
                        FluxEnergy.FE_PER_DURABILITY)
                .withStyle(ChatFormatting.GRAY));
    }
}
