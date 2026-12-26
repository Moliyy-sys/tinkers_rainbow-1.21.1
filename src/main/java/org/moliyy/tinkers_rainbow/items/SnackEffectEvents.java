package org.moliyy.tinkers_rainbow.items;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.moliyy.tinkers_rainbow.effects.RainbowEffects;

public class SnackEffectEvents {
    private static final double HAPPINESS_RADIUS = 16.0D;
    private static final double FRESH_FOLLOW_RADIUS = 16.0D;

    @SubscribeEvent
    public void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (!(event.getEntity() instanceof Enemy)) {
            return;
        }

        Player nearbyPlayer = event.getLevel().getLevel().getNearestPlayer(
                event.getX(), event.getY(), event.getZ(), HAPPINESS_RADIUS,
                entity -> entity instanceof Player player
                        && !player.isSpectator()
                        && player.hasEffect(RainbowEffects.HAPPINESS));
        if (nearbyPlayer != null && event.getLevel().getLevel().random.nextFloat() < 0.5F) {
            event.setSpawnCancelled(true);
        }
    }

    @SubscribeEvent
    public void onVillagerTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Villager villager)
                || villager.level().isClientSide()
                || villager.tickCount % 10 != 0
                || villager.isSleeping()
                || villager.isTrading()
                || villager.isPassenger()) {
            return;
        }

        Player player = villager.level().getNearestPlayer(
                villager.getX(), villager.getY(), villager.getZ(), FRESH_FOLLOW_RADIUS,
                entity -> entity instanceof Player candidate
                        && !candidate.isSpectator()
                        && candidate.hasEffect(RainbowEffects.FRESH));
        if (player == null) {
            return;
        }

        villager.getLookControl().setLookAt(player, 30.0F, 30.0F);
        if (villager.distanceToSqr(player) <= 9.0D) {
            villager.getNavigation().stop();
        } else {
            villager.getNavigation().moveTo(player, 0.55D);
        }
    }

    @SubscribeEvent
    public void onIncomingDamage(LivingIncomingDamageEvent event) {
        Entity directEntity = event.getSource().getDirectEntity();
        if (directEntity instanceof Player player && player.hasEffect(RainbowEffects.ANGER)) {
            event.setAmount(event.getAmount() * 1.2F + 2.0F);
        }
    }
}
