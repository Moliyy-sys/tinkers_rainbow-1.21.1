package org.moliyy.tinkers_rainbow.vending;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.moliyy.tinkers_rainbow.TinkersRainbow;


public class VendingShopLoader extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "vending";
    private static final Gson GSON = new Gson();

    private static volatile VendingShop shop = VendingShop.empty();

    public VendingShopLoader() {
        super(GSON, DIRECTORY);
    }

    public static VendingShop shop() {
        return shop;
    }

    public static void setShop(VendingShop newShop) {
        shop = newShop;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager manager,
                         ProfilerFiller profiler) {
        VendingShop.JsonShop merged = new VendingShop.JsonShop(java.util.List.of(), java.util.List.of());
        java.util.ArrayList<VendingShop.JsonOffer> buy = new java.util.ArrayList<>();
        java.util.ArrayList<VendingShop.JsonOffer> sell = new java.util.ArrayList<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : objects.entrySet()) {
            VendingShop.JsonShop.CODEC.parse(JsonOps.INSTANCE, entry.getValue())
                    .resultOrPartial(error -> TinkersRainbow.LOGGER.error("Bad vending shop {}: {}",
                            entry.getKey(), error))
                    .ifPresent(parsed -> {
                        buy.addAll(parsed.buy());
                        sell.addAll(parsed.sell());
                    });
        }
        shop = new VendingShop.JsonShop(buy, sell).toShop();
        TinkersRainbow.LOGGER.info("Loaded vending shop: {} buy / {} sell", shop.buyOffers().size(),
                shop.sellRules().size());
    }
}
