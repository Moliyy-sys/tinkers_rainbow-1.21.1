package org.moliyy.tinkers_rainbow.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;

public final class RainbowPortalEvents {
    private RainbowPortalEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(RainbowPortalEvents::onUseFlint);
    }

    private static void onUseFlint(UseItemOnBlockEvent event) {
        if (event.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_AFTER_BLOCK
                || event.getLevel().isClientSide()
                || !(event.getPlayer() instanceof net.minecraft.world.entity.player.Player player)
                || !(event.getItemStack().getItem() instanceof FlintAndSteelItem)) {
            return;
        }
        Level level = event.getLevel();
        BlockPos clicked = event.getPos();
        Direction face = event.getFace();
        if (face == null) {
            return;
        }
        BlockPos firePos = clicked.relative(face);
        if (!level.getBlockState(firePos).isAir()
                && !level.getBlockState(firePos).is(net.minecraft.world.level.block.Blocks.FIRE)) {
            return;
        }
        BlockState frame = level.getBlockState(clicked);
        if (RainbowPortalShape.isFrame(frame)) {
            for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
                if (tryCreatePortal(level, firePos, axis)) {
                    event.cancelWithResult(net.minecraft.world.ItemInteractionResult.SUCCESS);
                    return;
                }
            }
        }
    }

    private static boolean tryCreatePortal(Level level, BlockPos pos, Direction.Axis axis) {
        RainbowPortalShape.Bounds bounds = RainbowPortalShape.find(level, pos, axis, true);
        if (bounds == null) {
            return false;
        }
        RainbowPortalShape.fill(level, bounds);
        level.playSound(null, pos, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }
}

