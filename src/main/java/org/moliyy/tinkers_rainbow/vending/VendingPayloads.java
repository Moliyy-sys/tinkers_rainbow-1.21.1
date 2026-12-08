package org.moliyy.tinkers_rainbow.vending;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.moliyy.tinkers_rainbow.TinkersRainbow;

/** 售卖机网络包：商店同步（S2C）、买、卖一个、卖全部。 */
public final class VendingPayloads {
    private VendingPayloads() {
    }

    // ------------------------------------------------------------------ 商店同步
    public record ShopPayload(List<ItemStack> items, List<Integer> prices, List<ItemStack> sellIcons,
                              List<String> sellNames, List<Integer> sellPrices) implements CustomPacketPayload {
        public static final Type<ShopPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "vending_shop"));

        public static final StreamCodec<RegistryFriendlyByteBuf, ShopPayload> STREAM_CODEC =
                CustomPacketPayload.codec(ShopPayload::write, ShopPayload::read);

        private static void write(ShopPayload payload, RegistryFriendlyByteBuf buf) {
            buf.writeVarInt(payload.items().size());
            for (int i = 0; i < payload.items().size(); i++) {
                ItemStack.STREAM_CODEC.encode(buf, payload.items().get(i));
                buf.writeVarInt(payload.prices().get(i));
            }
            buf.writeVarInt(payload.sellIcons().size());
            for (int i = 0; i < payload.sellIcons().size(); i++) {
                ItemStack.STREAM_CODEC.encode(buf, payload.sellIcons().get(i));
                buf.writeUtf(payload.sellNames().get(i));
                buf.writeVarInt(payload.sellPrices().get(i));
            }
        }

        private static ShopPayload read(RegistryFriendlyByteBuf buf) {
            int size = buf.readVarInt();
            List<ItemStack> items = new ArrayList<>();
            List<Integer> prices = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                items.add(ItemStack.STREAM_CODEC.decode(buf));
                prices.add(buf.readVarInt());
            }
            int sellSize = buf.readVarInt();
            List<ItemStack> icons = new ArrayList<>();
            List<String> names = new ArrayList<>();
            List<Integer> sellPrices = new ArrayList<>();
            for (int i = 0; i < sellSize; i++) {
                icons.add(ItemStack.STREAM_CODEC.decode(buf));
                names.add(buf.readUtf());
                sellPrices.add(buf.readVarInt());
            }
            return new ShopPayload(items, prices, icons, names, sellPrices);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ------------------------------------------------------------------ 购买
    public record BuyPayload(int index) implements CustomPacketPayload {
        public static final Type<BuyPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "vending_buy"));

        public static final StreamCodec<RegistryFriendlyByteBuf, BuyPayload> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, BuyPayload::index, BuyPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ------------------------------------------------------------------ 卖一个（指定收购规则）
    public record SellOnePayload(int index) implements CustomPacketPayload {
        public static final Type<SellOnePayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "vending_sell_one"));

        public static final StreamCodec<RegistryFriendlyByteBuf, SellOnePayload> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, SellOnePayload::index, SellOnePayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ------------------------------------------------------------------ 卖全部（按所有规则）
    public record SellPayload() implements CustomPacketPayload {
        public static final Type<SellPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "vending_sell"));

        public static final StreamCodec<RegistryFriendlyByteBuf, SellPayload> STREAM_CODEC =
                CustomPacketPayload.codec((payload, buf) -> {
                }, buf -> new SellPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(ShopPayload.TYPE, ShopPayload.STREAM_CODEC, VendingPayloads::handleShop);
        registrar.playToServer(BuyPayload.TYPE, BuyPayload.STREAM_CODEC, VendingPayloads::handleBuy);
        registrar.playToServer(SellOnePayload.TYPE, SellOnePayload.STREAM_CODEC, VendingPayloads::handleSellOne);
        registrar.playToServer(SellPayload.TYPE, SellPayload.STREAM_CODEC, VendingPayloads::handleSell);
    }

    public static void sendShop(ServerPlayer player, VendingShop shop) {
        List<ItemStack> items = new ArrayList<>();
        List<Integer> prices = new ArrayList<>();
        for (VendingShop.BuyOffer offer : shop.buyOffers()) {
            items.add(offer.result());
            prices.add(offer.price());
        }
        List<ItemStack> sellIcons = new ArrayList<>();
        List<String> sellNames = new ArrayList<>();
        List<Integer> sellPrices = new ArrayList<>();
        for (VendingShop.SellRule rule : shop.sellRules()) {
            ItemStack[] stacks = rule.ingredient().getItems();
            ItemStack icon = stacks.length > 0 ? stacks[0] : ItemStack.EMPTY;
            sellIcons.add(icon);
            sellNames.add(icon.isEmpty() ? "?" : icon.getHoverName().getString());
            sellPrices.add(rule.price());
        }
        PacketDistributor.sendToPlayer(player, new ShopPayload(items, prices, sellIcons, sellNames, sellPrices));
    }

    private static void handleShop(ShopPayload payload, IPayloadContext context) {
        VendingClientData.set(payload.items(), payload.prices(), payload.sellIcons(),
                payload.sellNames(), payload.sellPrices());
    }

    private static void handleBuy(BuyPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player
                && player.containerMenu instanceof VendingMenu menu) {
            menu.buy(player, payload.index());
        }
    }

    private static void handleSellOne(SellOnePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player
                && player.containerMenu instanceof VendingMenu menu) {
            menu.sellOne(player, payload.index());
        }
    }

    private static void handleSell(SellPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player
                && player.containerMenu instanceof VendingMenu menu) {
            menu.sell(player);
        }
    }
}
