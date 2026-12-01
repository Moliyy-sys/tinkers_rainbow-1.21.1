package org.moliyy.tinkers_rainbow.modifiers;

import java.util.function.Predicate;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.ranged.BowAmmoModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileLaunchModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;

import org.moliyy.tinkers_rainbow.Config;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.entity.FruitProjectile;
import org.moliyy.tinkers_rainbow.utils.FormulaParser;

import slimeknights.tconstruct.library.tools.stat.ToolStats;

/**
 * 水果滞销：用水果当弹药。
 *
 * <p>装着该词条的弓/弩在射击时，会优先消耗玩家背包里带有水果标签的物品（{@code #tinkers_rainbow:fruit_ammo}，
 * 包含 {@code #c:fruit}、{@code #c:foods/fruit}、本模组的苹果片/橘子片以及原版西瓜片），而不是箭矢。</p>
 *
 * <p>命中伤害的“箭伤害”部分改为按该水果的饱食度 + 饱和度计算：
 * {@code nutrition + nutrition * saturationModifier * 2}。</p>
 */
public class FruitGlutModifier extends Modifier
        implements BowAmmoModifierHook, ProjectileLaunchModifierHook {

    /** 可作为弹药的水果标签。 */
    public static final TagKey<Item> FRUIT_AMMO = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "fruit_ammo"));

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.BOW_AMMO, ModifierHooks.PROJECTILE_LAUNCH);
    }

    /** 背包里找第一份水果（含副手），返回真实堆叠以便 shrinkAmmo 消耗它。 */
    private static ItemStack findFruit(LivingEntity shooter) {
        if (!(shooter instanceof Player player)) {
            return ItemStack.EMPTY;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (isFruitAmmo(stack)) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (isFruitAmmo(stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean isFruitAmmo(ItemStack stack) {
        return !stack.isEmpty() && stack.is(FRUIT_AMMO);
    }

    @Override
    public ItemStack findAmmo(IToolStackView tool, ModifierEntry modifier, LivingEntity shooter,
                              ItemStack ammoStack, Predicate<ItemStack> predicate) {
        return findFruit(shooter);
    }

    // 7 参数版本是接口的抽象方法，实际调用的是下面带 ItemStack 的 8 参数版本
    @Override
    public void onProjectileLaunch(IToolStackView tool, ModifierEntry modifier, LivingEntity shooter,
                                   Projectile projectile, AbstractArrow arrow, ModDataNBT toolData,
                                   boolean isCrit) {
    }

    @Override
    public void onProjectileLaunch(IToolStackView tool, ModifierEntry modifier, LivingEntity shooter,
                                   ItemStack ammo, Projectile projectile, AbstractArrow arrow,
                                   ModDataNBT toolData, boolean isCrit) {
        if (arrow == null || !isFruitAmmo(ammo) || arrow.level().isClientSide) {
            return;
        }
        FoodProperties food = ammo.getItem().getFoodProperties(ammo, shooter);
        if (food == null) {
            return;
        }
        float damage = computeDamage(tool, modifier, food);
        // 把箭替换成“水果本身”的投掷物，避免发射出去变成箭
        FruitProjectile fruitProjectile = new FruitProjectile(arrow.level(), shooter, ammo, damage);
        fruitProjectile.setPos(arrow.getX(), arrow.getY(), arrow.getZ());
        fruitProjectile.setDeltaMovement(arrow.getDeltaMovement());
        fruitProjectile.setOwner(shooter);
        fruitProjectile.setXRot(arrow.getXRot());
        fruitProjectile.setYRot(arrow.getYRot());
        arrow.level().addFreshEntity(fruitProjectile);
        arrow.discard();
    }

    /** 用配置里的公式计算伤害：X=饱食度，Y=饱和度，S=工具弹射伤害，L=词条等级。 */
    private static float computeDamage(IToolStackView tool, ModifierEntry modifier, FoodProperties food) {
        java.util.Map<Character, Double> variables = new java.util.HashMap<>();
        variables.put('X', (double) food.nutrition());
        variables.put('Y', (double) food.saturation());
        variables.put('S', tool == null ? 0.0D : (double) tool.getStats().get(ToolStats.PROJECTILE_DAMAGE));
        variables.put('L', modifier == null ? 1.0D : (double) modifier.getLevel());
        double value = FormulaParser.evaluate(Config.COMMON.fruitGlutDamageFormula.get(), variables);
        if (Double.isNaN(value)) {
            value = food.nutrition() + food.saturation();
        }
        return (float) Math.max(0.5D, value);
    }
}
