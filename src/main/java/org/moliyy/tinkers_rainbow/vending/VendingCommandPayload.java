package org.moliyy.tinkers_rainbow.vending;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.moliyy.tinkers_rainbow.TinkersRainbow;

/**
 * 客户端 -> 服务端：让玩家执行一条售卖机管理命令。
 * 命令本身带权限校验（需要 OP 等级 2），所以客户端伪造也用不了。
 */
public record VendingCommandPayload(String command) implements CustomPacketPayload {
    public static final Type<VendingCommandPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "vending_command"));

    public static final StreamCodec<RegistryFriendlyByteBuf, VendingCommandPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, VendingCommandPayload::command,
                    VendingCommandPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, VendingCommandPayload::handle);
    }

    private static void handle(VendingCommandPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.getServer() == null) {
            return;
        }
        String command = payload.command();
        if (!command.startsWith("tinkers_rainbow vending ")) {
            return;
        }
        player.getServer().getCommands().performPrefixedCommand(
                player.createCommandSourceStack().withSuppressedOutput(), command);
    }
}
