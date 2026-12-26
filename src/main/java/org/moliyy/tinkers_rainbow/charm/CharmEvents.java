package org.moliyy.tinkers_rainbow.charm;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.moliyy.tinkers_rainbow.Config;
import org.moliyy.tinkers_rainbow.modifiers.CharmBondModifier;
import org.moliyy.tinkers_rainbow.modifiers.CharmLifeBoostModifier;
import org.moliyy.tinkers_rainbow.modifiers.RainbowModifiers;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/**
 * 百锻护符的事件入口。
 * <p>
 * 佩戴者受伤时护符提供保护并消耗耐久；佩戴者用主手匠魂工具攻击时护符提供武器词条的加成；
 * 用主手匠魂工具挖掘时触发护符的挖掘类词条（不消耗耐久）；击杀生物时护符提供抢夺。
 */
public final class CharmEvents {
    private CharmEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(CharmEvents::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(CharmEvents::onBlockBreak);
        NeoForge.EVENT_BUS.addListener(CharmEvents::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(CharmEvents::onPlayerTick);
        // Touhou Little Maid is optional; only hook its classes when the mod is present.
        TouhouLittleMaidCompat.register();
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        CharmEffects.EquippedCharm charm = CharmEffects.find(player);
        if (charm == null) {
            CharmEffects.clearWearerAttributes(player);
            CharmEffects.tickFusedCurios(player, null, false);
            return;
        }
        CharmEffects.applyWearerAttributes(player, charm);
        CharmEffects.tickFusedCurios(player, charm, true);
        ModifierEntry bond = charm.tool().getModifier(RainbowModifiers.charm_bond.getId());
        if (bond == null) {
            removePetBoosts(player);
            return;
        }
        for (TamableAnimal pet : player.level().getEntitiesOfClass(TamableAnimal.class,
                player.getBoundingBox().inflate(32.0D), p -> p.isAlive() && p.getOwner() == player)) {
            var attack = pet.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            if (attack != null && attack.getModifier(CharmBondModifier.PET_ATTACK_ID) == null) {
                attack.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        CharmBondModifier.PET_ATTACK_ID,
                        Config.COMMON.charmBondAttackBonus.get(),
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
    }

    private static void removePetBoosts(Player player) {
        for (TamableAnimal pet : player.level().getEntitiesOfClass(TamableAnimal.class,
                player.getBoundingBox().inflate(32.0D), p -> p.getOwner() == player)) {
            var attack = pet.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            if (attack != null) {
                attack.removeModifier(CharmBondModifier.PET_ATTACK_ID);
            }
        }
    }

    /** 受伤：护符的保护词条生效，并按盔甲的方式消耗耐久。 */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer.level().isClientSide()) {
            return;
        }
        DamageSource source = event.getSource();

        // 1) 佩戴者受到伤害（自己打自己不算）
        if (source.getEntity() != wearer) {
            CharmEffects.EquippedCharm charm = CharmEffects.find(wearer);
            if (charm != null) {
                float amount = event.getAmount();
                float protection = CharmEffects.protection(charm, wearer, source);
                if (protection > 0) {
                    event.setAmount(amount * (1 - protection));
                }
                if (amount > 0) {
                    // 与盔甲类似：每 4 点伤害多掉 1 点耐久
                    CharmEffects.damage(charm, 1 + (int) (amount / 4), wearer);
                }
            }
        }

        // 2) 佩戴者用主手匠魂工具攻击：护符的武器词条生效
        if (!(source.getDirectEntity() instanceof Player attacker) || attacker == wearer || !wearer.isAlive()) {
            return;
        }
        ItemStack mainHand = attacker.getMainHandItem();
        if (!(mainHand.getItem() instanceof IModifiable) || !ToolStack.isInitialized(mainHand)) {
            return;
        }
        if (ToolStack.from(mainHand).isBroken()) {
            return;
        }
        CharmEffects.EquippedCharm charm = CharmEffects.find(attacker);
        if (charm == null) {
            return;
        }
        float amount = event.getAmount();
        float damage = CharmEffects.meleeDamage(charm, attacker, wearer, amount, amount);
        if (damage > amount) {
            event.setAmount(damage);
        }
    }

    /** 挖掘：主手匠魂工具挖掘时触发护符的挖掘类词条，不消耗护符耐久。 */
    private static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Player player = event.getPlayer();
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ItemStack mainHand = serverPlayer.getMainHandItem();
        if (!(mainHand.getItem() instanceof IModifiable) || !ToolStack.isInitialized(mainHand)) {
            return;
        }
        if (ToolStack.from(mainHand).isBroken()) {
            return;
        }
        CharmEffects.EquippedCharm charm = CharmEffects.find(serverPlayer);
        if (charm == null) {
            return;
        }
        CharmEffects.afterBlockBreak(charm, level, serverPlayer, event.getState(), event.getPos());
    }

    /** 击杀：护符的抢夺词条为主手击杀额外增加掉落。 */
    private static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity target = event.getEntity();
        Level level = target.level();
        if (level.isClientSide()) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof Player player)) {
            return;
        }
        CharmEffects.EquippedCharm charm = CharmEffects.find(player);
        if (charm == null) {
            return;
        }
        int looting = CharmEffects.looting(charm, player, target, event.getSource());
        if (looting <= 0 || event.getDrops().isEmpty()) {
            return;
        }
        RandomSource random = player.getRandom();
        int extra = random.nextInt(looting + 1);
        if (extra <= 0) {
            return;
        }
        List<ItemEntity> drops = new ArrayList<>(event.getDrops());
        for (int i = 0; i < extra; i++) {
            ItemStack stack = drops.get(random.nextInt(drops.size())).getItem().copy();
            if (stack.isEmpty()) {
                continue;
            }
            Block.popResource(level, target.blockPosition(), stack);
        }
    }
}
