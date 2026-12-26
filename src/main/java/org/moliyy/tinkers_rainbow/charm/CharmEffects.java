package org.moliyy.tinkers_rainbow.charm;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import com.google.common.collect.Multimap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.moliyy.tinkers_rainbow.Config;
import org.moliyy.tinkers_rainbow.modifiers.CharmBondModifier;
import org.moliyy.tinkers_rainbow.modifiers.CharmLifeBoostModifier;
import org.moliyy.tinkers_rainbow.modifiers.RainbowModifiers;
import org.moliyy.tinkers_rainbow.modifiers.ThousandForgedModifier;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.armor.ProtectionModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.combat.LootingModifierHook;
import slimeknights.tconstruct.library.tools.context.EquipmentContext;
import slimeknights.tconstruct.library.tools.context.LootingContext;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.context.ToolHarvestContext;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

/**
 * 百锻护符的佩戴与词条转嫁逻辑。
 * <p>
 * 护符佩戴在 Curios 的护符栏位里（读取饰品栏的部分在 {@link CuriosCompat} 里用反射完成），
 * 它自己的词条（升级、防御、材料特性）通过这里转嫁给佩戴者：
 * 伤害、保护、抢夺、挖掘都在这里统一处理，事件监听只是薄薄一层。
 */
public final class CharmEffects {
    private static final Map<UUID, List<ItemStack>> ACTIVE_FUSED = new HashMap<>();
    private CharmEffects() {
    }

    /** 一副戴在身上的护符，连同它的物品堆（护符耐久直接写回这个堆）。 */
    public record EquippedCharm(ItemStack stack, ToolStack tool) {
    }

    /**
     * 找到实体护符栏位中第一个还能生效的百锻护符。
     *
     * @return 没有佩戴、已损坏或 Curios 不可用时返回 null
     */
    @Nullable
    public static EquippedCharm find(LivingEntity entity) {
        ItemStack stack = CuriosCompat.findEquippedCharm(entity);
        if (stack == null || !ToolStack.isInitialized(stack)) {
            return null;
        }
        ToolStack tool = ToolStack.from(stack);
        if (!isActive(tool)) {
            return null;
        }
        return new EquippedCharm(stack, tool);
    }

    /** 耐久度为 0 的护符与损坏的盔甲一样不再生效任何词条。 */
    public static boolean isActive(IToolStackView tool) {
        return !tool.isBroken() && tool.getCurrentDurability() > 0;
    }

    /** 护符词条提供的攻击力，来自锋利等升级的数值加成。 */
    public static float attackDamage(EquippedCharm charm) {
        return charm.tool().getStats().get(ToolStats.ATTACK_DAMAGE);
    }

    /** 按盔甲的方式消耗护符耐久。 */
    public static void damage(EquippedCharm charm, int amount, LivingEntity wearer) {
        if (amount <= 0 || wearer.level().isClientSide()) {
            return;
        }
        if (wearer instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return;
        }
        ToolDamageUtil.damage(charm.tool(), amount, wearer, charm.stack());
    }

    public static void applyWearerAttributes(LivingEntity wearer, EquippedCharm charm) {
        ToolStack tool = charm.tool();
        var health = wearer.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.removeModifier(CharmLifeBoostModifier.HEALTH_FLAT);
            health.removeModifier(CharmLifeBoostModifier.HEALTH_PERCENT);
            ModifierEntry life = tool.getModifier(RainbowModifiers.charm_life_boost.getId());
            if (life != null && life.getLevel() > 0) {
                int level = Math.min(life.getLevel(), Config.COMMON.charmLifeMaxLevel.get());
                health.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        CharmLifeBoostModifier.HEALTH_FLAT,
                        Config.COMMON.charmLifeBonusHealth.get() * level,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
                health.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        CharmLifeBoostModifier.HEALTH_PERCENT,
                        Config.COMMON.charmLifeBonusPercent.get() * level,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
        var attack = wearer.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.removeModifier(CharmBondModifier.ATTACK_BONUS);
            if (tool.getModifier(RainbowModifiers.charm_bond.getId()) != null) {
                attack.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        CharmBondModifier.ATTACK_BONUS,
                        Config.COMMON.charmBondAttackBonus.get(),
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
        applyThousandForgedAttributes(wearer, charm);
    }

    public static void clearWearerAttributes(LivingEntity wearer) {
        var health = wearer.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.removeModifier(CharmLifeBoostModifier.HEALTH_FLAT);
            health.removeModifier(CharmLifeBoostModifier.HEALTH_PERCENT);
        }
        var attack = wearer.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.removeModifier(CharmBondModifier.ATTACK_BONUS);
        }
        removeThousandForgedAttributes(wearer);
    }

    private static final String THOUSAND_FORGED_PREFIX = "thousand_forged_mirror_";

    /**
     * Mirrors simple Curios attribute modifiers onto the charm wearer. This is
     * intentionally limited to attributes; complex Curios tick/event behavior
     * stays with the original item and is not emulated.
     */
    public static void applyThousandForgedAttributes(LivingEntity wearer, EquippedCharm charm) {
        removeThousandForgedAttributes(wearer);
        if (!ThousandForgedModifier.has(charm.tool())) {
            return;
        }
        AttributeMap attributes = wearer.getAttributes();
        int index = 0;
        for (ItemStack curio : ThousandForgedModifier.getFusedCurios(charm.tool(), wearer.level().registryAccess())) {
            Multimap<Holder<Attribute>, AttributeModifier> modifiers =
                    CuriosCompat.getCurioAttributeModifiers(curio, wearer, "charm", index);
            for (var entry : modifiers.entries()) {
                AttributeInstance instance = attributes.getInstance(entry.getKey());
                if (instance == null) {
                    continue;
                }
                AttributeModifier original = entry.getValue();
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID,
                        THOUSAND_FORGED_PREFIX + index + "_" + original.id().getPath());
                instance.addTransientModifier(new AttributeModifier(id, original.amount(), original.operation()));
                index++;
            }
        }
    }

    public static void removeThousandForgedAttributes(LivingEntity wearer) {
        AttributeMap attributes = wearer.getAttributes();
        for (AttributeInstance instance : attributes.getSyncableAttributes()) {
            for (AttributeModifier modifier : List.copyOf(instance.getModifiers())) {
                if (modifier.id().getNamespace().equals(TinkersRainbow.MODID)
                        && modifier.id().getPath().startsWith(THOUSAND_FORGED_PREFIX)) {
                    instance.removeModifier(modifier);
                }
            }
        }
    }

    /**
     * Runs every fused curio for one wearer tick. The item stack copy keeps any
     * state the curio writes while still using the original Curio implementation.
     */
    public static void tickFusedCurios(LivingEntity wearer, @Nullable EquippedCharm charm, boolean active) {
        if (wearer == null || wearer.level().isClientSide()) {
            return;
        }
        UUID id = wearer.getUUID();
        List<ItemStack> previous = ACTIVE_FUSED.remove(id);
        if (!active || charm == null) {
            if (previous != null) {
                for (int i = 0; i < previous.size(); i++) {
                    CuriosCompat.curioOnUnequip(previous.get(i), wearer, "charm", i);
                }
            }
            return;
        }
        List<ItemStack> fused = ThousandForgedModifier.getFusedCurios(charm.tool(), wearer.level().registryAccess());
        boolean changed = previous == null || previous.size() != fused.size();
        if (!changed) {
            for (int i = 0; i < fused.size(); i++) {
                if (previous.get(i).getItem() != fused.get(i).getItem()) {
                    changed = true;
                    break;
                }
            }
        }
        if (changed && previous != null) {
            for (int i = 0; i < previous.size(); i++) {
                CuriosCompat.curioOnUnequip(previous.get(i), wearer, "charm", i);
            }
        }
        List<ItemStack> before = new ArrayList<>(fused.size());
        for (ItemStack stack : fused) {
            before.add(stack.copy());
        }
        for (int i = 0; i < fused.size(); i++) {
            ItemStack curio = fused.get(i);
            if (curio.isEmpty()) {
                continue;
            }
            if (changed) {
                CuriosCompat.curioOnEquip(curio, wearer, "charm", i);
            }
            curio.inventoryTick(wearer.level(), wearer, -1, false);
            CuriosCompat.curioTick(curio, wearer, "charm", i);
        }
        boolean dirty = false;
        for (int i = 0; i < fused.size() && i < before.size(); i++) {
            if (!ItemStack.isSameItemSameComponents(before.get(i), fused.get(i))) {
                dirty = true;
                break;
            }
        }
        if (dirty) {
            ThousandForgedModifier.saveCurios(charm.tool(), wearer.level().registryAccess(), fused);
            charm.tool().updateStack(charm.stack());
        }
        ACTIVE_FUSED.put(id, fused);
    }

    /** 护符上盔甲词条提供的保护值，与盔甲的保护算法一致（受保护上限约束）。 */
    public static float protection(EquippedCharm charm, LivingEntity wearer, DamageSource source) {
        ToolStack tool = charm.tool();
        List<ModifierEntry> modifiers = tool.getModifierList();
        if (modifiers.isEmpty()) {
            return 0;
        }
        EquipmentContext context = EquipmentContext.withTool(wearer, tool, EquipmentSlot.CHEST);
        float protection = 0;
        for (ModifierEntry entry : modifiers) {
            if (CharmTraitFilter.isBlocked(entry)) {
                continue;
            }
            protection = entry.getHook(ModifierHooks.PROTECTION)
                    .getProtectionModifier(tool, entry, context, EquipmentSlot.CHEST, source, protection);
        }
        if (protection <= 0) {
            return 0;
        }
        return (float) Math.min(protection, ProtectionModifierHook.getProtectionCap(wearer));
    }

    /** 护符上武器词条为一次近战攻击提供的额外伤害。 */
    public static float meleeDamage(EquippedCharm charm, Player attacker, LivingEntity target, float baseDamage, float damage) {
        ToolStack tool = charm.tool();
        List<ModifierEntry> modifiers = tool.getModifierList();
        float result = damage + attackDamage(charm);
        if (modifiers.isEmpty()) {
            return result;
        }
        ToolAttackContext context = ToolAttackContext.attacker(attacker)
                .target(target)
                .hand(InteractionHand.MAIN_HAND)
                .applyStats(tool)
                .defaultCooldown()
                .build();
        for (ModifierEntry entry : modifiers) {
            if (CharmTraitFilter.isBlocked(entry)) {
                continue;
            }
            result = entry.getHook(ModifierHooks.MELEE_DAMAGE).getMeleeDamage(tool, entry, context, baseDamage, result);
        }
        return result;
    }

    /** 护符上武器词条提供的抢夺等级。 */
    public static int looting(EquippedCharm charm, LivingEntity holder, Entity target, DamageSource source) {
        ToolStack tool = charm.tool();
        if (tool.getModifierList().isEmpty()) {
            return 0;
        }
        LootingContext context = new LootingContext(holder, target, source, EquipmentSlot.MAINHAND);
        return LootingModifierHook.getLooting(tool, context, 0);
    }

    /** 主手匠魂工具破坏方块后，触发护符上的挖掘类词条（不消耗护符耐久）。 */
    public static void afterBlockBreak(EquippedCharm charm, ServerLevel level, ServerPlayer player, BlockState state, BlockPos pos) {
        ToolStack tool = charm.tool();
        List<ModifierEntry> modifiers = tool.getModifierList();
        if (modifiers.isEmpty()) {
            return;
        }
        ToolHarvestContext context = new ToolHarvestContext(level, player, state, pos, Direction.UP, true, true);
        for (ModifierEntry entry : modifiers) {
            if (CharmTraitFilter.isBlocked(entry)) {
                continue;
            }
            entry.getHook(ModifierHooks.BLOCK_BREAK).afterBlockBreak(tool, entry, context);
        }
    }
}
