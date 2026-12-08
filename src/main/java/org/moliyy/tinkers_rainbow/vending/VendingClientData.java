package org.moliyy.tinkers_rainbow.vending;

import java.util.Collections;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** 客户端缓存的商店数据（打开售卖机时由服务端下发）。 */
public final class VendingClientData {
    private static List<ItemStack> items = Collections.emptyList();
    private static List<Integer> prices = Collections.emptyList();
    private static List<ItemStack> sellIcons = Collections.emptyList();
    private static List<String> sellNames = Collections.emptyList();
    private static List<Integer> sellPrices = Collections.emptyList();

    private VendingClientData() {
    }

    public static void set(List<ItemStack> newItems, List<Integer> newPrices, List<ItemStack> newSellIcons,
                           List<String> newSellNames, List<Integer> newSellPrices) {
        items = List.copyOf(newItems);
        prices = List.copyOf(newPrices);
        sellIcons = List.copyOf(newSellIcons);
        sellNames = List.copyOf(newSellNames);
        sellPrices = List.copyOf(newSellPrices);
    }

    public static List<ItemStack> items() {
        return items;
    }

    public static List<Integer> prices() {
        return prices;
    }

    public static List<ItemStack> sellIcons() {
        return sellIcons;
    }

    public static List<String> sellNames() {
        return sellNames;
    }

    public static List<Integer> sellPrices() {
        return sellPrices;
    }
}
