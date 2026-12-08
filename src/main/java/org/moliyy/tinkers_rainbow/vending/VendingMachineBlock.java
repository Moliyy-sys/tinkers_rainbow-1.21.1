package org.moliyy.tinkers_rainbow.vending;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;


public class VendingMachineBlock extends Block {
    public VendingMachineBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 2.0D, 1.0D);
    }

    @Override
    public void setPlacedBy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state,
                            net.minecraft.world.entity.LivingEntity placer, @NotNull ItemStack stack) {
        if (!level.isClientSide) {
            level.setBlock(pos.above(), org.moliyy.tinkers_rainbow.blocks.RainbowBlocks.SNACK_VENDING_MACHINE_UPPER.get().defaultBlockState(), 3);
        }
        super.setPlacedBy(level, pos, state, placer, stack);
    }

    @Override
    public void onRemove(BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState,
                         boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide
                && level.getBlockState(pos.above()).is(org.moliyy.tinkers_rainbow.blocks.RainbowBlocks.SNACK_VENDING_MACHINE_UPPER.get())) {
            level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 3);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level,
                                                        @NotNull BlockPos pos, @NotNull Player player,
                                                        @NotNull BlockHitResult hitResult) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            VendingPayloads.sendShop(serverPlayer, VendingShopData.get(serverPlayer.getServer()).toShop());
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> new VendingMenu(id, inventory, pos),
                    Component.translatable("block.tinkers_rainbow.snack_vending_machine")), pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
