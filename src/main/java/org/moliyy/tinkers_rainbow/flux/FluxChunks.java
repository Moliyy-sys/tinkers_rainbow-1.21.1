package org.moliyy.tinkers_rainbow.flux;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;


public final class FluxChunks {
    public static final ResourceLocation CONTROLLER_ID =
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "flux_capacitor");

    private static TicketController controller;

    private FluxChunks() {
    }

    public static void register(RegisterTicketControllersEvent event) {
        controller = new TicketController(CONTROLLER_ID);
        event.register(controller);
    }

    /** 保持目标方块所在区块加载。 */
    public static boolean keepLoaded(ServerLevel level, UUID owner, BlockPos pos) {
        if (controller == null || level == null) {
            return false;
        }
        return controller.forceChunk(level, owner,
                SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()), true, true);
    }

    /** 释放目标方块所在区块的强制加载。 */
    public static boolean release(ServerLevel level, UUID owner, BlockPos pos) {
        if (controller == null || level == null) {
            return false;
        }
        return controller.forceChunk(level, owner,
                SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()), false, false);
    }
}
