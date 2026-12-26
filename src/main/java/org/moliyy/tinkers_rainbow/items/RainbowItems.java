package org.moliyy.tinkers_rainbow.items;

import java.util.function.Consumer;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.blocks.RainbowBlocks;
import org.moliyy.tinkers_rainbow.effects.RainbowEffects;
import org.moliyy.tinkers_rainbow.entity.RainbowEntityTypes;

public class RainbowItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(TinkersRainbow.MODID);

    public static final DeferredItem<BlockItem> SNACK_VENDING_MACHINE_ITEM =
            ITEMS.registerSimpleBlockItem(RainbowBlocks.SNACK_VENDING_MACHINE);

    public static final DeferredItem<Item> CREDIT = ITEMS.registerSimpleItem("credit");

    public static final DeferredItem<Item> LIFE_ORB = ITEMS.registerSimpleItem("life_orb");

    public static final DeferredItem<Item> HEART_ORB = ITEMS.registerSimpleItem("heart_orb");

    public static final java.util.Map<String, DeferredItem<Item>> SNACK_FOODS = new java.util.LinkedHashMap<>();

    public static final DeferredItem<Item> AGED_SYNTH_CHEESE = snack("aged_synth_cheese", 4, 1.0f);

    public static final DeferredItem<Item> BW_SANDWICH = snack("bw_sandwich", 5, 1.2f);

    public static final DeferredItem<Item> CHEF32 = snack("chef32", 6, 1.5f);

    public static final DeferredItem<Item> FUN_COOKIE = snack("fun_cookie", 2, 0.6f);

    public static final DeferredItem<Item> GOLD_MONKEY_CANDY = snack("gold_monkey_candy", 3, 0.8f);

    public static final DeferredItem<Item> KAKA_SEEDS = snack("kaka_seeds", 2, 0.4f);

    public static final DeferredItem<Item> KONJAC_JELLY = snack("konjac_jelly", 3, 0.5f);

    public static final DeferredItem<Item> PROTEIN_CRACKER = snack("protein_cracker", 4, 0.9f);

    public static final DeferredItem<Item> RACCOON_NOODLE = snack("raccoon_noodle", 6, 1.4f);

    public static final DeferredItem<Item> RAINBOW_BITS = snack("rainbow_bits", 3, 0.7f);

    public static final DeferredItem<Item> SILKY_MILK_CHOC = snack("silky_milk_choc", 5, 1.1f);

    public static final DeferredItem<Item> TIGER_PAW_CLAW = snack("tiger_paw_claw", 6, 1.6f);

    public static final DeferredItem<Item> WHITE_RABBIT_CANDY = snack("white_rabbit_candy", 2, 0.5f);

    public static final DeferredItem<Item> BOILED_EGG = snack("boiled_egg", 3, 1.5f);

    public static final DeferredItem<Item> MACADAMIA_NUT = snack("macadamia_nut", 2, 0.5f);

    private static final String BEER_COUNT_TAG = "tinkers_rainbow_beer_count";

    public static final DeferredItem<Item> BOTTLED_MILK = drink("bottled_milk", 3, 1.0f);

    public static final DeferredItem<Item> COCONUT_JUICE = drink("coconut_juice", 4, 1.5f);

    public static final DeferredItem<Item> STRAWBERRY_JAM = snack("strawberry_jam", 6, 3.0f);

    public static final DeferredItem<Item> PEACH_SODA = drink("peach_soda", 2, 0.5f);

    public static final DeferredItem<Item> ORANGE_SODA = drink("orange_soda", 2, 0.5f);

    public static final DeferredItem<Item> LIME_SODA = drink("lime_soda", 2, 0.5f);

    public static final DeferredItem<Item> SEA_SALT_BUBBLE_WATER = drink("sea_salt_bubble_water", 2, 0.5f);

    public static final DeferredItem<Item> GRAPE_JUICE = drink("grape_juice", 2, 0.5f);

    public static final DeferredItem<Item> COFFEE = drink("coffee", 5, 3.5f,
            entity -> entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 1)));

    public static final DeferredItem<Item> COLA = drink("cola", 2, 0.5f,
            entity -> entity.addEffect(new MobEffectInstance(RainbowEffects.HAPPINESS, 1200, 0)));

    public static final DeferredItem<Item> BEER = drink("beer", 2, 0.5f, entity -> {
        if (entity instanceof Player player) {
            int drinks = (player.getPersistentData().getInt(BEER_COUNT_TAG) + 1) % 3;
            player.getPersistentData().putInt(BEER_COUNT_TAG, drinks);
            if (drinks == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
            }
        }
    });

    public static final DeferredItem<Item> GREEN_TEA = drink("green_tea", 2, 0.5f,
            entity -> entity.addEffect(new MobEffectInstance(RainbowEffects.FRESH, 1200, 0)));

    public static final DeferredItem<Item> LEMON_SODA = drink("lemon_soda", 2, 0.5f);

    public static final DeferredItem<Item> CHILI_SAUCE = drink("chili_sauce", 2, 0.5f, entity -> {
        entity.addEffect(new MobEffectInstance(RainbowEffects.ANGER, 600, 0));
        entity.igniteForSeconds(2.0F);
        entity.hurt(entity.damageSources().magic(), 2.0F);
    });

    public static final DeferredItem<Item> BLUEBERRY_JAM = snack("blueberry_jam", 5, 3.5f);

    private static DeferredItem<Item> snack(String id, int nutrition, float saturation) {
        DeferredItem<Item> item = ITEMS.register(id,
                () -> new Item(new Item.Properties()
                        .food(new FoodProperties.Builder()
                                .nutrition(nutrition)
                                .saturationModifier(saturation)
                                .build())));
        SNACK_FOODS.put(id, item);
        return item;
    }

    private static DeferredItem<Item> drink(String id, int nutrition, float saturation) {
        return drink(id, nutrition, saturation, entity -> {
        });
    }

    private static DeferredItem<Item> drink(String id, int nutrition, float saturation,
                                            Consumer<LivingEntity> consumedAction) {
        DeferredItem<Item> item = ITEMS.register(id,
                () -> new DrinkItem(new Item.Properties()
                        .food(new FoodProperties.Builder()
                                .nutrition(nutrition)
                                .saturationModifier(saturation)
                                .alwaysEdible()
                                .usingConvertsTo(Items.GLASS_BOTTLE)
                                .build()), consumedAction));
        SNACK_FOODS.put(id, item);
        return item;
    }

    public static final DeferredItem<Item> BLUE_STEEL_INGOT =
            ITEMS.registerSimpleItem("blue_steel");

    public static final DeferredItem<Item> BLUE_STEEL_NUGGET =
            ITEMS.registerSimpleItem("blue_steel_nugget");

    public static final DeferredItem<Item> RAW_BLUE_STEEL =
            ITEMS.registerSimpleItem("raw_blue_steel");

    public static final DeferredItem<Item> AURORA_CRYSTAL =
            ITEMS.registerSimpleItem("aurora_crystal");

    public static final DeferredItem<Item> GENE_METAL =
            ITEMS.registerSimpleItem("gene_metal");

    public static final DeferredItem<Item> GENE_METAL_NUGGET =
            ITEMS.registerSimpleItem("gene_metal_nugget");

    public static final DeferredItem<Item> STARCORE_INGOT =
            ITEMS.registerSimpleItem("starcore_ingot");

    public static final DeferredItem<Item> PYROXENES =
            ITEMS.registerSimpleItem("pyroxenes");

    public static final DeferredItem<Item> ELIGMA =
            ITEMS.registerSimpleItem("eligma");

    public static final DeferredItem<Item> ORANGE_GEM =
            ITEMS.registerSimpleItem("orange_gem");

    public static final DeferredItem<Item> CHROMATIC_NODE =
            ITEMS.registerSimpleItem("chromatic_node");

    public static final DeferredItem<Item> MARINE_ORB =
            ITEMS.registerSimpleItem("marine_orb");

    public static final DeferredItem<Item> WAKAMO_INGOT =
            ITEMS.registerSimpleItem("wakamo_ingot");

    public static final DeferredItem<Item> HIMARI_INGOT =
            ITEMS.registerSimpleItem("himari_ingot");

    public static final DeferredItem<Item> RIO_INGOT =
            ITEMS.registerSimpleItem("rio_ingot");

    public static final DeferredItem<Item> NODOKA_INGOT =
            ITEMS.registerSimpleItem("nodoka_ingot");

    public static final DeferredItem<Item> SUMIRE_INGOT =
            ITEMS.registerSimpleItem("sumire_ingot");

    public static final DeferredItem<Item> AOBA_INGOT =
            ITEMS.registerSimpleItem("aoba_ingot");

    public static final DeferredItem<Item> HIYORI_INGOT =
            ITEMS.registerSimpleItem("hiyori_ingot");

    public static final DeferredItem<Item> IZUMI_INGOT =
            ITEMS.registerSimpleItem("izumi_ingot");

    public static final DeferredItem<Item> KISAKI_INGOT =
            ITEMS.registerSimpleItem("kisaki_ingot");

    public static final DeferredItem<Item> MINE_INGOT =
            ITEMS.registerSimpleItem("mine_ingot");

    public static final DeferredItem<Item> AIRI_INGOT =
            ITEMS.registerSimpleItem("airi_ingot");

    public static final DeferredItem<Item> KURUMI_INGOT =
            ITEMS.registerSimpleItem("kurumi_ingot");

    public static final DeferredItem<Item> TSUKUYO_INGOT =
            ITEMS.registerSimpleItem("tsukuyo_ingot");

    public static final DeferredItem<Item> JURI_INGOT =
            ITEMS.registerSimpleItem("juri_ingot");

    public static final DeferredItem<Item> MARCOOT_INGOT =
            ITEMS.registerSimpleItem("marcoot_ingot");

    public static final DeferredItem<Item> APPLE_INGOT =
            ITEMS.register("apple_ingot",
                    () -> new Item(new Item.Properties()
                            .food(new FoodProperties.Builder()
                                    .nutrition(8)
                                    .saturationModifier(6.5f)
                                    .build())));

     public static final DeferredItem<Item> ORANGE =
             ITEMS.register("orange",
                     () -> new Item(new Item.Properties()
                             .food(new FoodProperties.Builder()
                                     .nutrition(2)
                                     .saturationModifier(0.5f)
                                     .build())));

    public static final DeferredItem<Item> ORANGE_SEGMENTS =
            ITEMS.register("orange_segments",
                    () -> new Item(new Item.Properties()
                            .food(new FoodProperties.Builder()
                                    .nutrition(1)
                                    .saturationModifier(0.2f)
                                    .build())));

    public static final DeferredItem<Item> APPLE_SLICES =
            ITEMS.register("apple_slices",
                    () -> new Item(new Item.Properties()
                            .food(new FoodProperties.Builder()
                                    .nutrition(1)
                                    .saturationModifier(0.5f)
                                    .build())));


    public static final DeferredItem<BlockItem> BLUE_STEEL_ORE_ITEM =
            ITEMS.registerSimpleBlockItem("blue_steel_ore", RainbowBlocks.BLUE_STEEL_ORE);

    public static final DeferredItem<BlockItem> BLUE_STEEL_DEEPSLATE_ORE_ITEM =
            ITEMS.registerSimpleBlockItem("blue_steel_deepslate_ore", RainbowBlocks.BLUE_STEEL_DEEPSLATE_ORE);

    public static final DeferredItem<BlockItem> BLUE_STEEL_BLOCK_ITEM =
            ITEMS.registerSimpleBlockItem("blue_steel_block", RainbowBlocks.BLUE_STEEL_BLOCK);

    public static final DeferredItem<BlockItem> ELIGMA_ORE_ITEM =
            ITEMS.registerSimpleBlockItem("eligma_ore", RainbowBlocks.ELIGMA_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_ELIGMA_ORE_ITEM =
            ITEMS.registerSimpleBlockItem("deepslate_eligma_ore", RainbowBlocks.DEEPSLATE_ELIGMA_ORE);
    public static final DeferredItem<BlockItem> PYROXENES_ORE_ITEM =
            ITEMS.registerSimpleBlockItem("pyroxenes_ore", RainbowBlocks.PYROXENES_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_PYROXENES_ORE_ITEM =
            ITEMS.registerSimpleBlockItem("deepslate_pyroxenes_ore", RainbowBlocks.DEEPSLATE_PYROXENES_ORE);
    public static final DeferredItem<BlockItem> ORANGE_GEM_ORE_ITEM =
            ITEMS.registerSimpleBlockItem("orange_gem_ore", RainbowBlocks.ORANGE_GEM_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_ORANGE_GEM_ORE_ITEM =
            ITEMS.registerSimpleBlockItem("deepslate_orange_gem_ore", RainbowBlocks.DEEPSLATE_ORANGE_GEM_ORE);
    public static final DeferredItem<BlockItem> CHROMATIC_NODE_ORE_ITEM =
            ITEMS.registerSimpleBlockItem("chromatic_node_ore", RainbowBlocks.CHROMATIC_NODE_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_CHROMATIC_NODE_ORE_ITEM =
            ITEMS.registerSimpleBlockItem("deepslate_chromatic_node_ore", RainbowBlocks.DEEPSLATE_CHROMATIC_NODE_ORE);
    public static final DeferredItem<BlockItem> MARINE_ORB_ORE_ITEM =
            ITEMS.registerSimpleBlockItem("marine_orb_ore", RainbowBlocks.MARINE_ORB_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_MARINE_ORB_ORE_ITEM =
            ITEMS.registerSimpleBlockItem("deepslate_marine_orb_ore", RainbowBlocks.DEEPSLATE_MARINE_ORB_ORE);

    public static final DeferredItem<SpawnEggItem> MUFFIN_SPAWN_EGG =
            ITEMS.register("muffin_spawn_egg",
                    () -> new DeferredSpawnEggItem(
                            RainbowEntityTypes.MUFFIN,
                            0x8A2BE2,
                            0x32CD32,
                            new Item.Properties())
            );
}
