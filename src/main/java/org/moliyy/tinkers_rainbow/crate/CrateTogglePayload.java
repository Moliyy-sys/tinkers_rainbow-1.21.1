package org.moliyy.tinkers_rainbow.crate;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import org.moliyy.tinkers_rainbow.TinkersRainbow;

/** 客户端 -> 服务端：切换某个升级槽里精妙存储升级的开关。 */
public record CrateTogglePayload(int slot) implements CustomPacketPayload {

    public static final Type<CrateTogglePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "crate_upgrade_toggle"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CrateTogglePayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, CrateTogglePayload::slot, CrateTogglePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, CrateTogglePayload::handle);
    }

    private static void handle(CrateTogglePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.containerMenu instanceof BlueSteelCrateMenu menu)) {
            return;
        }
        if (!(menu.getBlockEntity() instanceof SophisticatedBlueSteelCrateBlockEntity crate)) {
            return;
        }
        var wrapper = crate.storageWrapper();
        if (wrapper == null) {
            return;
        }
        var upgradeWrapper = wrapper.getUpgradeHandler().getSlotWrappers().get(payload.slot());
        if (upgradeWrapper != null && upgradeWrapper.canBeDisabled()) {
            upgradeWrapper.setEnabled(!upgradeWrapper.isEnabled());
        }
    }
}
