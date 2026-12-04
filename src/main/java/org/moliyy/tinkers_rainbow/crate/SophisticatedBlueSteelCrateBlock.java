package org.moliyy.tinkers_rainbow.crate;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import net.p3pp3rf1y.sophisticatedstorage.block.IStorageBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageContainerMenu;
import org.jetbrains.annotations.NotNull;


public class SophisticatedBlueSteelCrateBlock extends BaseEntityBlock implements IStorageBlock {

    public SophisticatedBlueSteelCrateBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(SophisticatedBlueSteelCrateBlock::new);
    }

    @Override
    public int getNumberOfInventorySlots() {
        return BlueSteelCrateBlockEntity.SLOT_COUNT;
    }

    @Override
    public int getNumberOfUpgradeSlots() {
        return BlueSteelCrateBlockEntity.UPGRADE_SLOTS;
    }

    @Override
    public void setTicking(@NotNull Level level, @NotNull BlockPos pos,
                           @NotNull BlockState state, boolean ticking) {
        // 方块始终有 ticker，这里无需额外调度
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new SophisticatedBlueSteelCrateBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state,
                                                                  @NotNull BlockEntityType<T> type) {
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof SophisticatedBlueSteelCrateBlockEntity crate) {
                // 客户端也要应用合并后的堆叠上限，否则界面上限/tooltip 会停在精妙自己的数值
                crate.applyCrateStackUpgradeLimit();
                if (!tickLevel.isClientSide) {
                    StorageBlockEntity.serverTick(tickLevel, pos, crate);
                }
            }
        };
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack stack, @NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos,
                                                       @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hitResult) {
        if (level.getBlockEntity(pos) instanceof BlockEntity blockEntity && SophisticatedSupport.isLoaded()) {
            if (SophisticatedSupport.isPackingTape(stack)) {
                if (!level.isClientSide) {
                    ItemStack drop = CrateConverter.createDrop(level, pos, state);
                    if (drop != null) {
                        Block.popResource(level, pos, drop);
                        level.removeBlock(pos, false);
                        if (!player.getAbilities().instabuild) {
                            stack.shrink(1);
                        }
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player,
                                               @NotNull BlockHitResult hitResult) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (level.getBlockEntity(pos) instanceof SophisticatedBlueSteelCrateBlockEntity) {
                // 精妙版直接打开精妙存储原版界面，排序/整理/开关/升级页签全部原生可用
                serverPlayer.openMenu(new net.minecraft.world.SimpleMenuProvider(
                                (id, inventory, p) -> new StorageContainerMenu(
                                        SophisticatedCrateIntegration.SOPHISTICATED_CRATE_GUI.get(), id, p, pos),
                                Component.translatable("block.tinkers_rainbow.sophisticated_blue_steel_crate")),
                        buffer -> StorageContainerMenu
                                .writeMenuData(buffer, serverPlayer, pos));
            } else if (level.getBlockEntity(pos) instanceof net.minecraft.world.MenuProvider provider) {
                serverPlayer.openMenu(provider, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public @NotNull BlockState playerWillDestroy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull Player player) {
        if (!level.isClientSide) {
            boolean packingTape = SophisticatedSupport.isPackingTape(player.getMainHandItem())
                    || SophisticatedSupport.isPackingTape(player.getOffhandItem());
            if (!packingTape && !player.getAbilities().instabuild) {
                player.displayClientMessage(
                        Component.translatable("message.tinkers_rainbow.crate_use_packing_tape"), true);
            }
            if (player.getAbilities().instabuild) {
                CrateConverter.clear(level, pos);
            } else {
                ItemStack drop = CrateConverter.createDrop(level, pos, state);
                if (drop != null) {
                    Block.popResource(level, pos, drop);
                }
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            CrateConverter.clear(level, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
