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
import net.minecraft.world.level.BlockGetter;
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

/** 精妙蓝钢板条箱：接入精妙存储的 StorageBlockEntity，全部精妙存储升级可用。 */
public class SophisticatedBlueSteelCrateBlock extends BaseEntityBlock implements IStorageBlock {

    public SophisticatedBlueSteelCrateBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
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
    public void setTicking(Level level, BlockPos pos, BlockState state, boolean ticking) {
        // 方块始终有 ticker，这里无需额外调度
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CrateRegistry.createSophisticatedBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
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
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (level.getBlockEntity(pos) instanceof BlockEntity blockEntity && SophisticatedSupport.isLoaded()) {
            if (SophisticatedSupport.isPackingTape(stack)) {
                if (!level.isClientSide) {
                    if (blockEntity instanceof SophisticatedBlueSteelCrateBlockEntity crate) {
                        crate.setPacked(true);
                    } else if (blockEntity instanceof BlueSteelCrateBlockEntity crate) {
                        crate.setPacked(true);
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hitResult) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (level.getBlockEntity(pos) instanceof SophisticatedBlueSteelCrateBlockEntity) {
                // 精妙版直接打开精妙存储原版界面，排序/整理/开关/升级页签全部原生可用
                serverPlayer.openMenu(new net.minecraft.world.SimpleMenuProvider(
                                (id, inventory, p) -> new net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageContainerMenu(
                                        CrateRegistry.SOPHISTICATED_CRATE_GUI.get(), id, p, pos),
                                Component.translatable("block.tinkers_rainbow.sophisticated_blue_steel_crate")),
                        buffer -> net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageContainerMenu
                                .writeMenuData(buffer, serverPlayer, pos));
            } else if (level.getBlockEntity(pos) instanceof net.minecraft.world.MenuProvider provider) {
                serverPlayer.openMenu(provider, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof SophisticatedBlueSteelCrateBlockEntity crate
                && !crate.isPacked() && crate.hasStoredItems()) {
            return 0.0F;
        }
        if (blockEntity instanceof BlueSteelCrateBlockEntity crate
                && !crate.isPacked() && crate.hasStoredItems()) {
            return 0.0F;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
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
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            CrateConverter.clear(level, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
