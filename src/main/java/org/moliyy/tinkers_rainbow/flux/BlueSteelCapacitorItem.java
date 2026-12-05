package org.moliyy.tinkers_rainbow.flux;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.energy.IEnergyStorage;

public class BlueSteelCapacitorItem extends Item {
    private final CapacitorTier tier;

    public BlueSteelCapacitorItem(Item.Properties properties, CapacitorTier tier) {
        super(properties);
        this.tier = tier;
    }

    public CapacitorTier getTier() {
        return tier;
    }


    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (!tier.canBind() || player == null || !player.isShiftKeyDown()) {
            return super.useOn(context);
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        ItemStack stack = context.getItemInHand();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        IEnergyStorage storage = FluxEnergy.findBlockEnergy(level, pos);
        if (storage == null) {
            player.displayClientMessage(
                    Component.translatable("message.tinkers_rainbow.capacitor.not_energy").withStyle(ChatFormatting.RED),
                    true);
            return InteractionResult.FAIL;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.FAIL;
        }
        CapacitorBinding.Bound old = CapacitorBinding.get(stack);
        CapacitorBinding.Bound target = new CapacitorBinding.Bound(level.dimension(), pos);
        if (target.equals(old)) {
            release(serverLevel, player, old);
            CapacitorBinding.clear(stack);
            player.displayClientMessage(
                    Component.translatable("message.tinkers_rainbow.capacitor.unbound").withStyle(ChatFormatting.YELLOW),
                    false);
            level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.6F, 1.2F);
        } else {
            release(serverLevel, player, old);
            CapacitorBinding.set(stack, level.dimension(), pos);
            FluxChunks.keepLoaded(serverLevel, player.getUUID(), pos);
            player.displayClientMessage(
                    Component.translatable("message.tinkers_rainbow.capacitor.bound",
                            level.dimension().location().toString(), pos.getX(), pos.getY(), pos.getZ())
                            .withStyle(ChatFormatting.AQUA),
                    false);
            if (!storage.canExtract()) {
                player.displayClientMessage(Component.translatable(
                        "message.tinkers_rainbow.capacitor.no_extract").withStyle(ChatFormatting.YELLOW), false);
            }
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.6F, 1.4F);
        }
        return InteractionResult.SUCCESS;
    }


    private static void release(ServerLevel currentLevel, Player player, @Nullable CapacitorBinding.Bound bound) {
        if (bound == null) {
            return;
        }
        ServerLevel oldLevel = currentLevel.getServer().getLevel(bound.dimension());
        if (oldLevel != null) {
            FluxChunks.release(oldLevel, player.getUUID(), bound.pos());
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("item.tinkers_rainbow.blue_steel_capacitor.energy",
                        FluxEnergy.getStored(stack), tier.capacity())
                .withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("item.tinkers_rainbow.blue_steel_capacitor.description")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.tinkers_rainbow.blue_steel_capacitor.charge_player")
                .withStyle(ChatFormatting.GRAY));
        if (tier.canBind()) {
            CapacitorBinding.Bound bound = CapacitorBinding.get(stack);
            if (bound == null) {
                tooltip.add(Component.translatable("item.tinkers_rainbow.blue_steel_capacitor.bind_hint")
                        .withStyle(ChatFormatting.AQUA));
            } else {
                tooltip.add(Component.translatable("item.tinkers_rainbow.blue_steel_capacitor.bound_to",
                                bound.dimension().location().toString(),
                                bound.pos().getX(), bound.pos().getY(), bound.pos().getZ())
                        .withStyle(ChatFormatting.AQUA));
                tooltip.add(Component.translatable("item.tinkers_rainbow.blue_steel_capacitor.unbind_hint")
                        .withStyle(ChatFormatting.DARK_AQUA));
            }
        }
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    /** 每个电容单独存电，不能堆叠。 */
    @Override
    public int getMaxStackSize(ItemStack stack) {
        return 1;
    }

    /** 按等级取出容量，方便外部使用。 */
    public int getCapacity() {
        return tier.capacity();
    }

    /** 供 GUI/提示判断是否为终极电容。 */
    public boolean canBind() {
        return tier.canBind();
    }

    /** 便于外部判断堆叠是否是本模组电容。 */
    public static boolean isCapacitor(@Nullable ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof BlueSteelCapacitorItem;
    }
}
