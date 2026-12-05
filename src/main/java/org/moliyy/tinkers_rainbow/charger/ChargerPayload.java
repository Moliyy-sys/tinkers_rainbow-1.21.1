package org.moliyy.tinkers_rainbow.charger;

import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import org.moliyy.tinkers_rainbow.TinkersRainbow;

/**
 * 客户端 -> 服务端：充能器的六面配置与主动输出 / 主动输入。
 *
 * <p>action：0 = 切换某个面的模式（face 为 Direction.ordinal()），1 = 切换主动输出，2 = 切换主动输入。
 * 只作用在玩家当前打开的充能器菜单上，防止伪造包操作其它方块。</p>
 */
public record ChargerPayload(int action, int face) implements CustomPacketPayload {

    public static final int ACTION_CYCLE_SIDE = 0;
    public static final int ACTION_TOGGLE_PUSH = 1;
    public static final int ACTION_TOGGLE_PULL = 2;

    public static final Type<ChargerPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "charger_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChargerPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, ChargerPayload::action,
                    ByteBufCodecs.VAR_INT, ChargerPayload::face,
                    ChargerPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, ChargerPayload::handle);
    }

    private static void handle(ChargerPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (!(serverPlayer.containerMenu instanceof ChargerMenu menu)) {
            return;
        }
        ChargerBlockEntity charger = menu.getBlockEntity();
        if (charger == null || !menu.stillValid(serverPlayer)) {
            return;
        }
        switch (payload.action()) {
            case ACTION_CYCLE_SIDE -> {
                Direction[] directions = Direction.values();
                if (payload.face() >= 0 && payload.face() < directions.length) {
                    charger.cycleSideMode(directions[payload.face()]);
                }
            }
            case ACTION_TOGGLE_PUSH -> charger.toggleAutoPush();
            case ACTION_TOGGLE_PULL -> charger.toggleAutoPull();
            default -> {
            }
        }
    }
}
