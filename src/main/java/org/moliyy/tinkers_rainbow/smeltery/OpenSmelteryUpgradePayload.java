package org.moliyy.tinkers_rainbow.smeltery;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.searedfurnace.SearedFurnaceBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.controller.HeatingStructureBlockEntity;

/** 客户端 -> 服务端：请求打开冶炼炉的扩展升级界面。 */
public record OpenSmelteryUpgradePayload(BlockPos pos) implements CustomPacketPayload {
    public static final Type<OpenSmelteryUpgradePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "open_smeltery_upgrades"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenSmelteryUpgradePayload> STREAM_CODEC =
            StreamCodec.composite(BlockPos.STREAM_CODEC, OpenSmelteryUpgradePayload::pos,
                    OpenSmelteryUpgradePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenSmelteryUpgradePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        BlockEntity blockEntity = player.level().getBlockEntity(payload.pos());
        // 冶炼炉/熔铸炉/熔化炉，以及本模组的焦黑熔炉，都共享同一套 4 槽升级界面
        if (!(blockEntity instanceof HeatingStructureBlockEntity)
                && !(blockEntity instanceof SearedFurnaceBlockEntity)) {
            return;
        }
        if (player.distanceToSqr(payload.pos().getX() + 0.5D, payload.pos().getY() + 0.5D,
                payload.pos().getZ() + 0.5D) > 64.0D) {
            return;
        }
        Component title = blockEntity instanceof SearedFurnaceBlockEntity
                ? Component.translatable("gui.tinkers_rainbow.seared_furnace_upgrades.title")
                : Component.translatable("gui.tinkers_rainbow.smeltery_upgrades.title");
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, p) -> new SmelteryUpgradeMenu(id, inventory, blockEntity), title), payload.pos());
    }
}
