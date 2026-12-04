package org.moliyy.tinkers_rainbow.crate;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import org.jetbrains.annotations.NotNull;
import org.moliyy.tinkers_rainbow.TinkersRainbow;


public record CrateSortPayload(int mode) implements CustomPacketPayload {

    public static final int MODE_NAME = 0;
    public static final int MODE_QUANTITY = 1;
    public static final int MODE_TAG = 2;
    public static final int MODE_COMPACT = 3;

    public static final Type<CrateSortPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "crate_sort"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CrateSortPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, CrateSortPayload::mode, CrateSortPayload::new);

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, CrateSortPayload::handle);
    }

    private static void handle(CrateSortPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.containerMenu instanceof BlueSteelCrateMenu menu)) {
            return;
        }
        if (!(menu.getBlockEntity() instanceof BlueSteelCrateBlockEntity crate)) {
            return;
        }
        if (!menu.stillValid(player)) {
            return;
        }
        CrateSorting.sort(crate, payload.mode());
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                "gui.tinkers_rainbow.crate.sorted"), true);
    }
}
