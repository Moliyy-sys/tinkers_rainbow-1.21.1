package org.moliyy.tinkers_rainbow.modifiers;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.armor.EquipmentChangeModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.context.EquipmentChangeContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import org.moliyy.tinkers_rainbow.entity.FunnelEntities;
import org.moliyy.tinkers_rainbow.entity.FunnelEntity;

public class CrossDivinityModifier extends Modifier implements EquipmentChangeModifierHook {

    public static final int FUNNEL_COUNT = 4;
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.EQUIPMENT_CHANGE);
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
        ServerLevel level = (ServerLevel) player.level();
        boolean shouldHave = hasTraitEquipped(player);
        List<FunnelEntity> funnels = level.getEntitiesOfClass(FunnelEntity.class,
                player.getBoundingBox().inflate(8.0D),
                funnel -> player.getUUID().equals(funnel.getOwnerUUID()));

        if (!shouldHave) {
            funnels.forEach(net.minecraft.world.entity.Entity::discard);
            return;
        }
        if (funnels.isEmpty()) {
            spawnAll(level, player);
            return;
        }
        List<Integer> present = new ArrayList<>();
        for (FunnelEntity funnel : funnels) {
            present.add(funnel.getSlot());
        }
        for (int slot = 0; slot < FUNNEL_COUNT; slot++) {
            if (!present.contains(slot)) {
                spawnOne(level, player, slot);
            }
        }
    }

    private boolean hasTraitEquipped(Player player) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ToolStack tool = ToolStack.from(stack);
            if (tool.getModifier(RainbowModifiers.cross_divinity.getId()) != null) {
                return true;
            }
        }
        return false;
    }

    private void spawnAll(ServerLevel level, Player player) {
        for (int slot = 0; slot < FUNNEL_COUNT; slot++) {
            spawnOne(level, player, slot);
        }
    }

    private void spawnOne(ServerLevel level, Player player, int slot) {
        FunnelEntity funnel = FunnelEntities.FUNNEL.get().create(level);
        if (funnel == null) {
            return;
        }
        funnel.setOwner(player);
        funnel.setSlot(slot);
        funnel.setPos(player.getX(), player.getY() + 1.35D, player.getZ());
        level.addFreshEntity(funnel);
    }
}
