package org.moliyy.tinkers_rainbow.generator;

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
 * 客户端 -> 服务端：燃液发电仓的面配置与主动输出/抽入。
 *
 * <p>action：0 = 切换某个面的模式（face 为 Direction.ordinal()），1 = 主动输出能量，2 = 主动抽入流体。
 * 只作用在玩家当前打开的发电仓菜单上，防止伪造包操作其他方块。</p>
 */
public record FuelGeneratorPayload(int action, int face) implements CustomPacketPayload {

    public static final int ACTION_CYCLE_SIDE = 0;
    public static final int ACTION_PUSH_ENERGY = 1;
    public static final int ACTION_PULL_FLUID = 2;

    public static final Type<FuelGeneratorPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "fuel_generator_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FuelGeneratorPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, FuelGeneratorPayload::action,
                    ByteBufCodecs.VAR_INT, FuelGeneratorPayload::face,
                    FuelGeneratorPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, FuelGeneratorPayload::handle);
    }

    private static void handle(FuelGeneratorPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (!(serverPlayer.containerMenu instanceof FuelGeneratorMenu menu)) {
            return;
        }
        FuelGeneratorBlockEntity generator = menu.getBlockEntity();
        if (generator == null || !menu.stillValid(serverPlayer)) {
            return;
        }
        switch (payload.action()) {
            case ACTION_CYCLE_SIDE -> {
                Direction[] directions = Direction.values();
                if (payload.face() >= 0 && payload.face() < directions.length) {
                    generator.cycleSideMode(directions[payload.face()]);
                }
            }
            case ACTION_PUSH_ENERGY -> generator.toggleAutoPush();
            case ACTION_PULL_FLUID -> generator.toggleAutoPull();
            default -> {
            }
        }
    }
}
