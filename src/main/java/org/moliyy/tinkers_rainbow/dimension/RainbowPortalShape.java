package org.moliyy.tinkers_rainbow.dimension;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.moliyy.tinkers_rainbow.blocks.RainbowBlocks;

/**
 * The seared-brick portal uses the same rectangle rules as a nether portal,
 * but keeps its frame and portal block separate from vanilla.
 */
public final class RainbowPortalShape {
    public static final int MAX_WIDTH = 21;
    public static final int MAX_HEIGHT = 21;
    private static final ResourceLocation SEARED_BRICKS_ID =
            ResourceLocation.fromNamespaceAndPath("tconstruct", "seared_bricks");

    public record Bounds(BlockPos bottomLeft, int width, int height, Direction.Axis axis) {
    }

    private RainbowPortalShape() {
    }

    @Nullable
    public static Bounds find(BlockGetter level, BlockPos pos, Direction.Axis axis, boolean allowPortal) {
        BlockPos bottom = pos;
        while (bottom.getY() > level.getMinBuildHeight()
                && isInterior(level.getBlockState(bottom.below()), allowPortal)) {
            bottom = bottom.below();
        }

        Direction right = horizontal(axis);
        BlockPos left = bottom;
        int leftSteps = 0;
        while (leftSteps <= MAX_WIDTH) {
            BlockPos next = left.relative(right.getOpposite());
            if (!isInterior(level.getBlockState(next), allowPortal)) {
                break;
            }
            left = next;
            leftSteps++;
        }
        if (leftSteps > MAX_WIDTH) {
            return null;
        }

        int width = 0;
        while (width < MAX_WIDTH && isInterior(level.getBlockState(left.relative(right, width)), allowPortal)) {
            width++;
        }
        if (width < 2) {
            return null;
        }

        int height = 0;
        while (height < MAX_HEIGHT && isInterior(level.getBlockState(left.above(height)), allowPortal)) {
            height++;
        }
        if (height < 3) {
            return null;
        }

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (!isInterior(level.getBlockState(left.relative(right, x).above(y)), allowPortal)) {
                    return null;
                }
            }
        }

        for (int x = 0; x < width; x++) {
            if (!isFrame(level.getBlockState(left.below().relative(right, x)))
                    || !isFrame(level.getBlockState(left.above(height).relative(right, x)))) {
                return null;
            }
        }
        for (int y = 0; y < height; y++) {
            if (!isFrame(level.getBlockState(left.relative(right, -1).above(y)))
                    || !isFrame(level.getBlockState(left.relative(right, width).above(y)))) {
                return null;
            }
        }

        return new Bounds(left.immutable(), width, height, axis);
    }

    public static boolean isComplete(BlockGetter level, BlockPos pos, Direction.Axis axis) {
        Bounds bounds = find(level, pos, axis, true);
        if (bounds == null) {
            return false;
        }
        Direction right = horizontal(axis);
        for (int x = 0; x < bounds.width(); x++) {
            for (int y = 0; y < bounds.height(); y++) {
                if (!level.getBlockState(bounds.bottomLeft().relative(right, x).above(y))
                        .is(RainbowBlocks.RAINBOW_PORTAL.get())) {
                    return false;
                }
            }
        }
        return true;
    }

    public static void fill(LevelAccessor level, Bounds bounds) {
        BlockState portal = RainbowBlocks.RAINBOW_PORTAL.get().defaultBlockState()
                .setValue(NetherPortalBlock.AXIS, bounds.axis());
        Direction right = horizontal(bounds.axis());
        for (int x = 0; x < bounds.width(); x++) {
            for (int y = 0; y < bounds.height(); y++) {
                level.setBlock(bounds.bottomLeft().relative(right, x).above(y), portal, 18);
            }
        }
    }

    /**
     * Builds a 2x3 interior portal with a 4x5 seared-brick frame at the
     * supplied bottom-left interior position. The caller chooses a clear
     * position above the target terrain.
     */
    public static Bounds createFrameAndPortal(LevelAccessor level, BlockPos bottomLeft, Direction.Axis axis) {
        Direction right = horizontal(axis);
        Block frame = BuiltInRegistries.BLOCK.get(SEARED_BRICKS_ID);
        BlockState frameState = frame.defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int x = -1; x <= 2; x++) {
            for (int y = -1; y <= 3; y++) {
                cursor.setWithOffset(bottomLeft, right.getStepX() * x, y, right.getStepZ() * x);
                boolean border = x == -1 || x == 2 || y == -1 || y == 3;
                level.setBlock(cursor, border ? frameState : Blocks.AIR.defaultBlockState(), 3);
            }
        }

        Bounds result = new Bounds(bottomLeft.immutable(), 2, 3, axis);
        fill(level, result);
        return result;
    }

    public static Direction horizontal(Direction.Axis axis) {
        return axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
    }

    public static boolean isFrame(BlockState state) {
        return state.is(BuiltInRegistries.BLOCK.get(SEARED_BRICKS_ID));
    }

    private static boolean isInterior(BlockState state, boolean allowPortal) {
        return state.isAir()
                || state.is(Blocks.FIRE)
                || state.is(Blocks.SOUL_FIRE)
                || (allowPortal && state.is(RainbowBlocks.RAINBOW_PORTAL.get()));
    }
}
