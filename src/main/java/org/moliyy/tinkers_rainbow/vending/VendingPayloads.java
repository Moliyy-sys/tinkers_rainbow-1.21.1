package org.moliyy.tinkers_rainbow.vending;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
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

public final class VendingPayloads {
    private VendingPayloads() {
    }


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

    public enum EditAction {
        ADD_BUY,
        ADD_SELL,
        REMOVE_BUY,
        REMOVE_SELL,
        RESET
    }

    public record EditPayload(EditAction action, String entry, String price) implements CustomPacketPayload {
        public static final Type<EditPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "vending_edit"));

        public static final StreamCodec<RegistryFriendlyByteBuf, EditPayload> STREAM_CODEC =
                CustomPacketPayload.codec(EditPayload::write, EditPayload::read);

        private static void write(EditPayload payload, RegistryFriendlyByteBuf buf) {
            buf.writeVarInt(payload.action().ordinal());
            buf.writeUtf(payload.entry(), 256);
            buf.writeUtf(payload.price(), 16);
        }

        private static EditPayload read(RegistryFriendlyByteBuf buf) {
            int ordinal = buf.readVarInt();
            EditAction[] actions = EditAction.values();
            EditAction action = ordinal >= 0 && ordinal < actions.length ? actions[ordinal] : EditAction.RESET;
            return new EditPayload(action, buf.readUtf(256), buf.readUtf(16));
        }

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
        registrar.playToServer(EditPayload.TYPE, EditPayload.STREAM_CODEC, VendingPayloads::handleEdit);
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

    private static void handleEdit(EditPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.getServer() == null
                || !player.hasPermissions(2)) {
            return;
        }
        VendingShopData data = VendingShopData.get(player.getServer());
        String entry = payload.entry().trim();
        int price = parsePrice(payload.price());
        boolean ok = switch (payload.action()) {
            case ADD_BUY -> {
                ResourceLocation id = ResourceLocation.tryParse(entry);
                if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
                    yield false;
                }
                data.addBuy(id.toString(), price);
                yield true;
            }
            case ADD_SELL -> {
                if (entry.isEmpty()) {
                    yield false;
                }
                if (entry.startsWith("#")) {
                    ResourceLocation id = ResourceLocation.tryParse(entry.substring(1));
                    if (id == null) {
                        yield false;
                    }
                    data.addSell(id.toString(), price, true);
                } else {
                    ResourceLocation id = ResourceLocation.tryParse(entry);
                    if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
                        yield false;
                    }
                    data.addSell(id.toString(), price, false);
                }
                yield true;
            }
            case REMOVE_BUY -> {
                ResourceLocation id = ResourceLocation.tryParse(entry);
                yield id != null && data.removeBuy(id.toString());
            }
            case REMOVE_SELL -> {
                boolean tag = entry.startsWith("#");
                ResourceLocation id = ResourceLocation.tryParse(tag ? entry.substring(1) : entry);
                yield id != null && data.removeSell(id.toString());
            }
            case RESET -> {
                data.fillFrom(VendingShopLoader.shop());
                yield true;
            }
        };

        player.displayClientMessage(Component.literal(ok
                ? "Vending trades updated"
                : "Invalid vending edit"), true);
        sendShop(player, data.toShop());
    }

    private static int parsePrice(String raw) {
        try {
            return Math.max(1, Integer.parseInt(raw.trim()));
        } catch (NumberFormatException ignored) {
            return 1;
        }
    }
}
