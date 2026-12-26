package org.moliyy.tinkers_rainbow.dimension;

import java.util.Optional;
import net.minecraft.BlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.Vec3;

public class RainbowPortalBlock extends NetherPortalBlock {
    public RainbowPortalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity.canUsePortal(false)) {
            entity.setAsInsidePortal(this, pos);
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        // This portal must never create zombified piglins outside the nether.
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction facing, BlockState facingState, LevelAccessor level,
                                     BlockPos currentPos, BlockPos facingPos) {
        if (facingState.is(this)) {
            return state;
        }
        if (facing.getAxis().isHorizontal() && facing.getAxis() != state.getValue(AXIS)) {
            return state;
        }
        return RainbowPortalShape.isComplete(level, currentPos, state.getValue(AXIS))
                ? state
                : Blocks.AIR.defaultBlockState();
    }

    @Override
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        boolean inSlime = level.dimension().equals(RainbowDimensions.SCORCHED_DIMENSION);
        ServerLevel target = level.getServer().getLevel(inSlime ? Level.OVERWORLD : RainbowDimensions.SCORCHED_DIMENSION);
        if (target == null) {
            return null;
        }

        double scale = inSlime ? 4.0D : 0.25D;
        WorldBorder border = target.getWorldBorder();
        BlockPos exitPos = border.clampToBounds(entity.getX() * scale, entity.getY(), entity.getZ() * scale);

        // Force-load the destination chunk; Level#getHeight returns minBuildHeight for unloaded chunks.
        int surfaceX = Mth.floor(exitPos.getX());
        int surfaceZ = Mth.floor(exitPos.getZ());
        target.getChunk(SectionPos.blockToSectionCoord(surfaceX), SectionPos.blockToSectionCoord(surfaceZ));
        int surfaceY = Mth.clamp(
                target.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, surfaceX, surfaceZ),
                target.getMinBuildHeight() + 1, target.getMaxBuildHeight() - 5);

        Optional<BlockPos> existing = target.getPortalForcer()
                .findClosestPortalPosition(new BlockPos(surfaceX, surfaceY, surfaceZ), false, border);
        // Entering the scorched world must always land at the surface, even if an
        // old underground portal happens to be nearby.
        if (existing.isPresent() && !inSlime) {
            int existingY = existing.get().getY();
            if (existingY < surfaceY - 12) {
                existing = Optional.empty();
            }
        }

        Direction.Axis sourceAxis = level.getBlockState(pos).getOptionalValue(AXIS).orElse(Direction.Axis.X);
        BlockUtil.FoundRectangle rectangle;
        if (existing.isPresent()) {
            BlockPos portalPos = existing.get();
            BlockState portalState = target.getBlockState(portalPos);
            Direction.Axis targetAxis = portalState.getOptionalValue(BlockStateProperties.HORIZONTAL_AXIS)
                    .orElse(sourceAxis);
            rectangle = BlockUtil.getLargestRectangleAround(portalPos, targetAxis, 21, Direction.Axis.Y, 21,
                    p -> target.getBlockState(p) == portalState);
        } else {
            BlockPos origin = new BlockPos(surfaceX, surfaceY, surfaceZ);
            if (!target.getWorldBorder().isWithinBounds(origin)
                    || !target.getWorldBorder().isWithinBounds(origin.relative(RainbowPortalShape.horizontal(sourceAxis), 2))) {
                return null;
            }
            RainbowPortalShape.Bounds created = RainbowPortalShape.createFrameAndPortal(target, origin, sourceAxis);
            rectangle = new BlockUtil.FoundRectangle(created.bottomLeft(), created.width(), created.height());
        }

        BlockState targetState = target.getBlockState(rectangle.minCorner);
        Direction.Axis targetAxis = targetState.getOptionalValue(BlockStateProperties.HORIZONTAL_AXIS)
                .orElse(sourceAxis);
        double x = rectangle.minCorner.getX()
                + (targetAxis == Direction.Axis.X ? rectangle.axis1Size / 2.0D : 0.5D);
        double z = rectangle.minCorner.getZ()
                + (targetAxis == Direction.Axis.Z ? rectangle.axis1Size / 2.0D : 0.5D);
        Vec3 destination = new Vec3(x, rectangle.minCorner.getY() + 0.1D, z);
        destination = PortalShape.findCollisionFreePosition(destination, target, entity, entity.getDimensions(entity.getPose()));
        float yRot = entity.getYRot() + (targetAxis == sourceAxis ? 0.0F : 90.0F);
        return new DimensionTransition(target, destination, entity.getDeltaMovement(), yRot, entity.getXRot(),
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    @Override
    public Portal.Transition getLocalTransition() {
        return Portal.Transition.CONFUSION;
    }
}
