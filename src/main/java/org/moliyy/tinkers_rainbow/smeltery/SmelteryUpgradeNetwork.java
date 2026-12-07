package org.moliyy.tinkers_rainbow.smeltery;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** 网络包注册。 */
public final class SmelteryUpgradeNetwork {
    private SmelteryUpgradeNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(OpenSmelteryUpgradePayload.TYPE,
                OpenSmelteryUpgradePayload.STREAM_CODEC, OpenSmelteryUpgradePayload::handle);
    }
}
