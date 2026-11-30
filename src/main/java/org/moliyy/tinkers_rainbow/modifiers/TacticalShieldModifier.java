package org.moliyy.tinkers_rainbow.modifiers;

import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.moliyy.tinkers_rainbow.Config;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.utils.ICooldownModifier;
import org.moliyy.tinkers_rainbow.utils.SyncUtils;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.armor.EquipmentChangeModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.armor.ModifyDamageModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.context.EquipmentChangeContext;
import slimeknights.tconstruct.library.tools.context.EquipmentContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

public class TacticalShieldModifier extends Modifier
        implements ModifyDamageModifierHook, EquipmentChangeModifierHook, ICooldownModifier {

    public static final ResourceLocation COOLDOWN_KEY = ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "tactical_shield_cooldown");
    public static final ResourceLocation SHIELD_KEY = ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "tactical_shield_value");
    public static final ResourceLocation MAX_SHIELD_KEY = ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "tactical_shield_max");

    private static final EquipmentSlot[] PRIORITY_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.MODIFY_HURT, ModifierHooks.EQUIPMENT_CHANGE);
    }

    @Override
    public ResourceLocation getCooldownKey() {
        return COOLDOWN_KEY;
    }

    @Override
    public int getCooldownTicks(IToolStackView tool, ModifierEntry modifier) {
        return Config.COMMON.shieldCooldown.get();
    }

    @Override
    public void onEquip(IToolStackView tool, ModifierEntry modifier, EquipmentChangeContext context) {
        refresh(context);
    }

    @Override
    public void onUnequip(IToolStackView tool, ModifierEntry modifier, EquipmentChangeContext context) {
        refresh(context);
    }

    @Override
    public void onEquipmentChange(IToolStackView tool, ModifierEntry modifier,
                                  EquipmentChangeContext context, EquipmentSlot slotType) {
        refresh(context);
    }


    private void refresh(EquipmentChangeContext context) {
        if (!(context.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        long currentTime = player.level().getGameTime();
        EquipmentSlot primary = findPrimarySlot(player);
        float maxShield = (float) (player.getMaxHealth() * Config.COMMON.shieldHealthMultiplier.get());

        for (EquipmentSlot slot : PRIORITY_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ToolStack armor = ToolStack.from(stack);
            if (armor.getModifier(RainbowModifiers.tactical_shield.getId()) == null) {
                continue;
            }
            if (slot != primary) {

                armor.getPersistentData().remove(SHIELD_KEY);
                armor.getPersistentData().remove(MAX_SHIELD_KEY);
                armor.getPersistentData().remove(COOLDOWN_KEY);
                continue;
            }
            long cooldownUntil = armor.getPersistentData().get(COOLDOWN_KEY, (tag, key) -> tag.getLong(key));
            float existingMax = armor.getPersistentData().getFloat(MAX_SHIELD_KEY);
            if (existingMax <= 0.0F && currentTime >= cooldownUntil) {
                armor.getPersistentData().put(MAX_SHIELD_KEY, FloatTag.valueOf(maxShield));
                armor.getPersistentData().put(SHIELD_KEY, FloatTag.valueOf(maxShield));
                SyncUtils.syncArmor(player, slot);
            }
        }
    }


    private static EquipmentSlot findPrimarySlot(Player player) {
        for (EquipmentSlot slot : PRIORITY_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ToolStack armor = ToolStack.from(stack);
            if (armor.getModifier(RainbowModifiers.tactical_shield.getId()) != null) {
                return slot;
            }
        }
        return null;
    }


    @Override
    public float modifyDamageTaken(IToolStackView tool, ModifierEntry modifier,
                                   EquipmentContext context, EquipmentSlot slotType,
                                   DamageSource source, float amount, boolean isDirectDamage) {
        if (amount <= 0.0F) {
            return amount;
        }
        LivingEntity entity = context.getEntity();
        if (!(entity instanceof Player player) || player.level().isClientSide()) {
            return amount;
        }

        if (findPrimarySlot(player) != slotType) {
            return amount;
        }

        long currentTime = player.level().getGameTime();
        long cooldownUntil = tool.getPersistentData().get(COOLDOWN_KEY, (tag, key) -> tag.getLong(key));
        float currentShield = tool.getPersistentData().getFloat(SHIELD_KEY);
        float maxShield = tool.getPersistentData().getFloat(MAX_SHIELD_KEY);

        if (currentTime >= cooldownUntil) {
            if (maxShield <= 0.0F) {
                maxShield = (float) (player.getMaxHealth() * Config.COMMON.shieldHealthMultiplier.get());
                tool.getPersistentData().put(MAX_SHIELD_KEY, FloatTag.valueOf(maxShield));
            }
            if (currentShield <= 0.0F) {
                currentShield = maxShield;
                tool.getPersistentData().put(SHIELD_KEY, FloatTag.valueOf(currentShield));
            }
        }

        if (currentShield <= 0.0F) {
            return amount;
        }

        float reduction = Config.COMMON.tacticalDamageReduction.get().floatValue();
        float reducedDamage = amount * (1.0F - reduction);

        if (source.getEntity() instanceof LivingEntity attacker) {
            float reflectDamage = maxShield * Config.COMMON.tacticalReflectPercentage.get().floatValue();
            attacker.hurt(player.damageSources().thorns(player), reflectDamage);
        }

        if (currentShield >= reducedDamage) {
            tool.getPersistentData().put(SHIELD_KEY, FloatTag.valueOf(currentShield - reducedDamage));
            SyncUtils.syncArmor(player, slotType);
            return 0.0F;
        }

        float overflowDamage = reducedDamage - currentShield;
        tool.getPersistentData().put(SHIELD_KEY, FloatTag.valueOf(0.0F));
        tool.getPersistentData().put(COOLDOWN_KEY,
                LongTag.valueOf(currentTime + Config.COMMON.shieldCooldown.get()));
        SyncUtils.syncArmor(player, slotType);
        return overflowDamage;
    }
}
