package org.moliyy.tinkers_rainbow.vending;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;


public class VendingShop {
    public record BuyOffer(ItemStack result, int price) {
    }

    public record SellRule(Ingredient ingredient, int price, String sourceEntry, boolean tag) {
        public SellRule(Ingredient ingredient, int price) {
            this(ingredient, price, "", false);
        }
    }

    private static final List<BuyOffer> DEFAULTS_BUY = List.of();
    private static final List<SellRule> DEFAULTS_SELL = List.of();

    private final List<BuyOffer> buyOffers;
    private final List<SellRule> sellRules;

    public VendingShop(List<BuyOffer> buyOffers, List<SellRule> sellRules) {
        this.buyOffers = buyOffers;
        this.sellRules = sellRules;
    }

    public static VendingShop empty() {
        return new VendingShop(DEFAULTS_BUY, DEFAULTS_SELL);
    }

    public List<BuyOffer> buyOffers() {
        return buyOffers;
    }

    public List<SellRule> sellRules() {
        return sellRules;
    }

    public int sellPrice(ItemStack stack) {
        for (SellRule rule : sellRules) {
            if (rule.ingredient().test(stack)) {
                return rule.price();
            }
        }
        return 0;
    }


    public record JsonOffer(String item, String tag, int count, int price) {
        public static final Codec<JsonOffer> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.optionalFieldOf("item", "").forGetter(JsonOffer::item),
                Codec.STRING.optionalFieldOf("tag", "").forGetter(JsonOffer::tag),
                Codec.INT.optionalFieldOf("count", 1).forGetter(JsonOffer::count),
                Codec.INT.optionalFieldOf("price", -1).forGetter(JsonOffer::price)
        ).apply(instance, JsonOffer::new));
    }

    public record JsonShop(List<JsonOffer> buy, List<JsonOffer> sell) {
        public static final Codec<JsonShop> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                JsonOffer.CODEC.listOf().optionalFieldOf("buy", List.of()).forGetter(JsonShop::buy),
                JsonOffer.CODEC.listOf().optionalFieldOf("sell", List.of()).forGetter(JsonShop::sell)
        ).apply(instance, JsonShop::new));

        public VendingShop toShop() {
            java.util.ArrayList<BuyOffer> buys = new java.util.ArrayList<>();
            for (JsonOffer offer : buy) {
                if (offer.item().isEmpty()) {
                    continue;
                }
                Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(offer.item()));
                if (item == null) {
                    continue;
                }
                int price = offer.price() >= 0 ? offer.price() : offer.count();
                buys.add(new BuyOffer(new ItemStack(item, 1), Math.max(1, price)));
            }
            java.util.ArrayList<SellRule> sells = new java.util.ArrayList<>();
            for (JsonOffer offer : sell) {
                int price = offer.price() >= 0 ? offer.price() : offer.count();
                if (!offer.tag().isEmpty()) {
                    String id = offer.tag();
                    ResourceLocation tagId = id.contains(":") ? ResourceLocation.parse(id)
                            : ResourceLocation.fromNamespaceAndPath("c", id);
                    TagKey<Item> tag = ItemTags.create(tagId);
                    sells.add(new SellRule(Ingredient.of(tag), Math.max(1, price), tagId.toString(), true));
                } else if (!offer.item().isEmpty()) {
                    Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(offer.item()));
                    if (item != null) {
                        sells.add(new SellRule(Ingredient.of(item), Math.max(1, price), offer.item(), false));
                    }
                }
            }
            return new VendingShop(List.copyOf(buys), List.copyOf(sells));
        }
    }
}
