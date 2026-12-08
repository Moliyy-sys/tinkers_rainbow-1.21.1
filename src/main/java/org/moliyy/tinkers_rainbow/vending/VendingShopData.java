package org.moliyy.tinkers_rainbow.vending;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * 世界存档里的售卖机交易表：全服共用一份，OP 改完所有售卖机立即生效（含已放置的）。
 * 存在 {@code <world>/data/tinkers_rainbow_vending.dat}。
 */
public class VendingShopData extends SavedData {
    private static final String FILE_ID = "tinkers_rainbow_vending";

    private final List<String> buy = new ArrayList<>();
    private final List<Integer> buyPrice = new ArrayList<>();
    private final List<String> sell = new ArrayList<>();
    private final List<Integer> sellPrice = new ArrayList<>();
    private final List<Boolean> sellIsTag = new ArrayList<>();

    public VendingShopData() {
    }

    // ------------------------------------------------------------------ 访问
    public List<String> buyEntries() {
        return buy;
    }

    public List<Integer> buyPrices() {
        return buyPrice;
    }

    public List<String> sellEntries() {
        return sell;
    }

    public List<Integer> sellPrices() {
        return sellPrice;
    }

    public List<Boolean> sellIsTag() {
        return sellIsTag;
    }

    public void clear() {
        buy.clear();
        buyPrice.clear();
        sell.clear();
        sellPrice.clear();
        sellIsTag.clear();
        setDirty();
    }

    /** 添加一条买入商品（价格单位：信用点）。 */
    public void addBuy(String itemId, int price) {
        buy.add(itemId);
        buyPrice.add(price);
        setDirty();
    }

    /** 添加一条收购规则：tag 为 true 时 entry 是物品标签，否则是物品 id。 */
    public void addSell(String entry, int price, boolean tag) {
        sell.add(entry);
        sellPrice.add(price);
        sellIsTag.add(tag);
        setDirty();
    }

    public boolean removeBuy(String itemId) {
        int index = buy.indexOf(itemId);
        if (index < 0) {
            return false;
        }
        buy.remove(index);
        buyPrice.remove(index);
        setDirty();
        return true;
    }

    public boolean removeSell(String entry) {
        int index = sell.indexOf(entry);
        if (index < 0) {
            return false;
        }
        sell.remove(index);
        sellPrice.remove(index);
        sellIsTag.remove(index);
        setDirty();
        return true;
    }

    // ------------------------------------------------------------------ 序列化
    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag buyTag = new ListTag();
        for (int i = 0; i < buy.size(); i++) {
            CompoundTag entry = new CompoundTag();
            entry.putString("id", buy.get(i));
            entry.putInt("price", buyPrice.get(i));
            buyTag.add(entry);
        }
        tag.put("Buy", buyTag);

        ListTag sellTag = new ListTag();
        for (int i = 0; i < sell.size(); i++) {
            CompoundTag entry = new CompoundTag();
            entry.putString("id", sell.get(i));
            entry.putInt("price", sellPrice.get(i));
            entry.putBoolean("tag", sellIsTag.get(i));
            sellTag.add(entry);
        }
        tag.put("Sell", sellTag);
        return tag;
    }

    public static VendingShopData load(CompoundTag tag, HolderLookup.Provider registries) {
        VendingShopData data = new VendingShopData();
        ListTag buyTag = tag.getList("Buy", Tag.TAG_COMPOUND);
        for (int i = 0; i < buyTag.size(); i++) {
            CompoundTag entry = buyTag.getCompound(i);
            data.buy.add(entry.getString("id"));
            data.buyPrice.add(entry.getInt("price"));
        }
        ListTag sellTag = tag.getList("Sell", Tag.TAG_COMPOUND);
        for (int i = 0; i < sellTag.size(); i++) {
            CompoundTag entry = sellTag.getCompound(i);
            data.sell.add(entry.getString("id"));
            data.sellPrice.add(entry.getInt("price"));
            data.sellIsTag.add(entry.getBoolean("tag"));
        }
        return data;
    }

    /** 从 datapack 默认表填充（首次生成世界 / 手动 reset 时）。 */
    public void fillFrom(VendingShop shop) {
        clear();
        for (VendingShop.BuyOffer offer : shop.buyOffers()) {
            buy.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(offer.result().getItem()).toString());
            buyPrice.add(offer.price());
        }
        for (VendingShop.SellRule rule : shop.sellRules()) {
            if (rule.ingredient().getItems().length > 0) {
                sell.add(net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .getKey(rule.ingredient().getItems()[0].getItem()).toString());
                sellPrice.add(rule.price());
                sellIsTag.add(false);
            }
        }
        setDirty();
    }



    /** 如果存档里还没有交易表，用 datapack 默认表填充一次。 */
    public VendingShopData ensureInitialized(MinecraftServer server) {
        if (buy.isEmpty() && sell.isEmpty()) {
            VendingShop defaults = VendingShopLoader.shop();
            if (!defaults.buyOffers().isEmpty() || !defaults.sellRules().isEmpty()) {
                fillFrom(defaults);
                // 立刻落盘，保证世界数据目录里能马上看到交易表文件
                try {
                    server.overworld().getDataStorage().save();
                } catch (Exception ignored) {
                }
            }
        }
        return this;
    }

    /** 转成运行时可用的商品表。 */
    public VendingShop toShop() {
        java.util.List<VendingShop.BuyOffer> buys = new java.util.ArrayList<>();
        for (int i = 0; i < buy.size(); i++) {
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM
                    .get(net.minecraft.resources.ResourceLocation.parse(buy.get(i)));
            if (item != null) {
                buys.add(new VendingShop.BuyOffer(new net.minecraft.world.item.ItemStack(item, 1), buyPrice.get(i)));
            }
        }
        java.util.List<VendingShop.SellRule> sells = new java.util.ArrayList<>();
        for (int i = 0; i < sell.size(); i++) {
            String entry = sell.get(i);
            int price = sellPrice.get(i);
            if (sellIsTag.get(i)) {
                var tag = net.minecraft.tags.ItemTags.create(net.minecraft.resources.ResourceLocation.parse(entry));
                sells.add(new VendingShop.SellRule(net.minecraft.world.item.crafting.Ingredient.of(tag), price));
            } else {
                var item = net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .get(net.minecraft.resources.ResourceLocation.parse(entry));
                if (item != null) {
                    sells.add(new VendingShop.SellRule(net.minecraft.world.item.crafting.Ingredient.of(item), price));
                }
            }
        }
        return new VendingShop(java.util.List.copyOf(buys), java.util.List.copyOf(sells));
    }

    public static VendingShopData get(MinecraftServer server) {
        var storage = server.overworld().getDataStorage();
        return storage.computeIfAbsent(
                new SavedData.Factory<>(VendingShopData::new, VendingShopData::load), FILE_ID);
    }
}
