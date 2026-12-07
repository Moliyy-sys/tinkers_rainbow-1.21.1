package org.moliyy.tinkers_rainbow.searedfurnace;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.moliyy.tinkers_rainbow.TinkersRainbow;

/** 客户端 -> 服务端：滚动焦黑熔炉左侧槽位列表。 */
public record SearedFurnaceScrollPayload(int scroll) implements CustomPacketPayload {
    public static final Type<SearedFurnaceScrollPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "seared_furnace_scroll"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SearedFurnaceScrollPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, SearedFurnaceScrollPayload::scroll,
                    SearedFurnaceScrollPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, SearedFurnaceScrollPayload::handle);
    }

    private static void handle(SearedFurnaceScrollPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player
                && player.containerMenu instanceof SearedFurnaceMenu menu) {
            menu.setScroll(payload.scroll());
        }
    }
}
