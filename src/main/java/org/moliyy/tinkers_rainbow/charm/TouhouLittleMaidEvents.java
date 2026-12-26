package org.moliyy.tinkers_rainbow.charm;

import com.github.tartaricacid.touhoulittlemaid.api.event.MaidHurtEvent;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.moliyy.tinkers_rainbow.Config;
import org.moliyy.tinkers_rainbow.modifiers.RainbowModifiers;

/** Maid-specific listeners. Loaded only when Touhou Little Maid is installed. */
final class TouhouLittleMaidEvents {
    private TouhouLittleMaidEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(TouhouLittleMaidEvents::onMaidTick);
        NeoForge.EVENT_BUS.addListener(TouhouLittleMaidEvents::onMaidHurt);
    }

    private static void onMaidTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof EntityMaid maid) || maid.level().isClientSide()) {
            return;
        }
        CharmEffects.EquippedCharm charm = CharmEffects.find(maid);
        if (maid.tickCount % 10 == 0) {
            if (charm != null) {
                CharmEffects.applyWearerAttributes(maid, charm);
            } else {
                CharmEffects.clearWearerAttributes(maid);
            }
        }
        CharmEffects.tickFusedCurios(maid, charm, charm != null);
    }

    private static void onMaidHurt(MaidHurtEvent event) {
        EntityMaid maid = event.getMaid();
        if (maid == null || maid.level().isClientSide()) {
            return;
        }
        if (!(maid.getOwner() instanceof Player owner) || event.getSource().getEntity() == maid) {
            return;
        }
        CharmEffects.EquippedCharm ownerCharm = CharmEffects.find(owner);
        CharmEffects.EquippedCharm maidCharm = CharmEffects.find(maid);
        CharmEffects.EquippedCharm charm = ownerCharm != null && ownerCharm.tool()
                .getModifier(RainbowModifiers.charm_bond.getId()) != null ? ownerCharm : maidCharm;
        if (charm == null || charm.tool().getModifier(RainbowModifiers.charm_bond.getId()) == null) {
            return;
        }
        float amount = event.getAmount();
        float transfer = amount * Config.COMMON.charmBondDamageTransfer.get().floatValue();
        if (transfer <= 0.0F) {
            return;
        }
        event.setAmount(Math.max(0.0F, amount - transfer));
        CharmEffects.damage(charm, Math.max(1, (int) (transfer / 4.0F)), owner);
        owner.hurt(owner.damageSources().generic(), transfer);
    }
}
