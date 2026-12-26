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

public class CharmLifeBoostModifier extends Modifier implements AttributesModifierHook, ValidateModifierHook {
    public static final ResourceLocation HEALTH_FLAT =
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "charm_life_boost_flat");
    public static final ResourceLocation HEALTH_PERCENT =
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "charm_life_boost_percent");

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.ATTRIBUTES, ModifierHooks.VALIDATE);
    }

    @Override
    public Component validate(IToolStackView tool, ModifierEntry modifier) {
        return modifier.getLevel() > Config.COMMON.charmLifeMaxLevel.get()
                ? Component.translatable("modifier.tinkers_rainbow.charm_life_boost.too_high")
                : null;
    }

    @Override
    public void addAttributes(IToolStackView tool, ModifierEntry modifier, EquipmentSlot slot,
                              BiConsumer<Attribute, AttributeModifier> consumer) {
        if (slot != EquipmentSlot.CHEST) {
            return;
        }
        int level = Math.min(modifier.getLevel(), Config.COMMON.charmLifeMaxLevel.get());
        if (level <= 0) {
            return;
        }
        consumer.accept(Attributes.MAX_HEALTH.value(), new AttributeModifier(
                HEALTH_FLAT, Config.COMMON.charmLifeBonusHealth.get() * level, AttributeModifier.Operation.ADD_VALUE));
        consumer.accept(Attributes.MAX_HEALTH.value(), new AttributeModifier(
                HEALTH_PERCENT, Config.COMMON.charmLifeBonusPercent.get() * level,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }
}
