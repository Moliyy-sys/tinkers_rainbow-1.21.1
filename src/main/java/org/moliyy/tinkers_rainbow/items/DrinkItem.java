package org.moliyy.tinkers_rainbow.items;

import java.util.function.Consumer;
import java.util.Optional;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

public class DrinkItem extends Item {
    private final Consumer<LivingEntity> consumedAction;

    public DrinkItem(Properties properties, Consumer<LivingEntity> consumedAction) {
        super(properties);
        this.consumedAction = consumedAction;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        FoodProperties food = stack.getFoodProperties(entity);
        if (food == null) {
            return stack;
        }

        Player player = entity instanceof Player ? (Player) entity : null;
        if (player instanceof ServerPlayer serverPlayer) {
            CriteriaTriggers.CONSUME_ITEM.trigger(serverPlayer, stack);
        }

        if (!level.isClientSide()) {
            if (player != null) {
                player.getFoodData().eat(food);
            }
            for (FoodProperties.PossibleEffect effect : food.effects()) {
                if (entity.getRandom().nextFloat() < effect.probability()) {
                    entity.addEffect(effect.effect());
                }
            }
            consumedAction.accept(entity);
        }

        if (player != null) {
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        stack.consume(1, entity);

        if (player == null || !player.hasInfiniteMaterials()) {
            Optional<ItemStack> container = food.usingConvertsTo();
            if (container.isPresent()) {
                if (stack.isEmpty()) {
                    stack = container.get().copy();
                } else if (player != null && !level.isClientSide()) {
                    ItemStack containerStack = container.get().copy();
                    if (!player.getInventory().add(containerStack)) {
                        player.drop(containerStack, false);
                    }
                }
            }
        }

        entity.gameEvent(GameEvent.DRINK);
        return stack;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public SoundEvent getDrinkingSound() {
        return SoundEvents.GENERIC_DRINK;
    }

    @Override
    public SoundEvent getEatingSound() {
        // The food completion path calls getEatingSound even when the use animation is DRINK.
        return SoundEvents.GENERIC_DRINK;
    }
}
