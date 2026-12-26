package org.moliyy.tinkers_rainbow.modifiers;

import java.util.function.BiConsumer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.moliyy.tinkers_rainbow.Config;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.behavior.AttributesModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.build.ValidateModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

public class CharmBondModifier extends Modifier implements AttributesModifierHook, ValidateModifierHook {
    public static final ResourceLocation PET_ATTACK_ID =
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "charm_bond_pet_attack");
    public static final ResourceLocation ATTACK_BONUS =
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "charm_bond_attack");

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.ATTRIBUTES, ModifierHooks.VALIDATE);
    }

    @Override
    public Component validate(IToolStackView tool, ModifierEntry modifier) {
        return modifier.getLevel() > 1
                ? Component.translatable("modifier.tinkers_rainbow.charm_bond.too_high")
                : null;
    }

    @Override
    public void addAttributes(IToolStackView tool, ModifierEntry modifier, EquipmentSlot slot,
                              BiConsumer<Attribute, AttributeModifier> consumer) {
        if (slot != EquipmentSlot.CHEST) {
            return;
        }
        consumer.accept(Attributes.ATTACK_DAMAGE.value(), new AttributeModifier(
                ATTACK_BONUS, Config.COMMON.charmBondAttackBonus.get(),
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }
}
