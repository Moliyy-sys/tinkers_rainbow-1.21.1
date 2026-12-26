package org.moliyy.tinkers_rainbow.searedfurnace;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.NotNull;

/**
 * 焦黑燃料罐：本模组自带的独立储液方块，专供焦黑熔炉当燃料（不需要依赖匠魂的多方块冶炼炉）。
 * 用桶/流体管道灌入岩浆、烈焰血等高温流体即可。
 */
public class SearedFuelTankBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** 液位 0..4（用于切换模型显示液面高度） */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty LEVEL =
            net.minecraft.world.level.block.state.properties.IntegerProperty.create("level", 0, 4);
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty FILL =
            net.minecraft.world.level.block.state.properties.IntegerProperty.create("fill", 0, 15);

    public static int levelFor(int amount, int capacity) {
        if (amount <= 0 || capacity <= 0) {
            return 0;
        }
        return Math.min(4, 1 + (int) Math.floor(amount * 4.0D / capacity));
    }

    public static int fillFor(int amount, int capacity) {
        if (amount <= 0 || capacity <= 0) {
            return 0;
        }
        return Math.max(1, Math.min(15, (int) Math.round(amount * 15.0D / capacity)));
    }

    public SearedFuelTankBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH).setValue(LEVEL, 0).setValue(FILL, 0));
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(SearedFuelTankBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LEVEL, FILL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new SearedFuelTankBlockEntity(pos, state);
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack stack, @NotNull BlockState state,
                                                      @NotNull Level level, @NotNull BlockPos pos,
                                                      @NotNull Player player, @NotNull InteractionHand hand,
                                                      @NotNull BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof SearedFuelTankBlockEntity tank)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        IFluidHandlerItem itemHandler = stack.getCapability(Capabilities.FluidHandler.ITEM);
        if (itemHandler == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        // 先尝试用物品往罐里灌，再尝试从罐里抽到物品（桶/流体罐都适用）
        FluidStack drained = itemHandler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (!drained.isEmpty() && tank.tank().fill(drained, IFluidHandler.FluidAction.SIMULATE) > 0) {
            int filled = tank.tank().fill(drained, IFluidHandler.FluidAction.EXECUTE);
            if (filled > 0) {
                itemHandler.drain(filled, IFluidHandler.FluidAction.EXECUTE);
                player.setItemInHand(hand, itemHandler.getContainer());
            }
            return ItemInteractionResult.SUCCESS;
        }
        FluidStack stored = tank.tank().getFluid();
        if (!stored.isEmpty()) {
            int filled = itemHandler.fill(stored, IFluidHandler.FluidAction.EXECUTE);
            if (filled > 0) {
                tank.tank().drain(filled, IFluidHandler.FluidAction.EXECUTE);
                player.setItemInHand(hand, itemHandler.getContainer());
            }
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level,
                                                        @NotNull BlockPos pos, @NotNull Player player,
                                                        @NotNull BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SearedFuelTankBlockEntity tank
                && player instanceof ServerPlayer serverPlayer) {
            tank.reportStatus(serverPlayer);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState,
                         boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SearedFuelTankBlockEntity tank) {
            tank.dropContents(level, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
