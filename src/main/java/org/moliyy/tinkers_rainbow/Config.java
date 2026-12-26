package org.moliyy.tinkers_rainbow;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.List;

public class Config {

    public static final ModConfigSpec SPEC;

    public static final Common COMMON;

    static {
        Pair<Common, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(Common::new);

        COMMON = pair.getLeft();

        SPEC = pair.getRight();
    }

    public static class Common {

        /** Client side GUI theme: true = dark textures, false = light textures. */
        public final ModConfigSpec.BooleanValue useDarkGui;

        public final ModConfigSpec.IntValue cooldownBarX;

        public final ModConfigSpec.IntValue cooldownBarY;

        public final ModConfigSpec.IntValue shieldBarX;

        public final ModConfigSpec.IntValue shieldBarY;


        public final ModConfigSpec.BooleanValue logDirtBlock;

        public final ModConfigSpec.IntValue magicNumber;

        public final ModConfigSpec.ConfigValue<String> magicNumberIntroduction;

        public final ModConfigSpec.ConfigValue<List<? extends String>> itemStrings;

        public final ModConfigSpec.DoubleValue showStrengthBonus;


        public final ModConfigSpec.IntValue repairCartCooldown;
        public final ModConfigSpec.IntValue honorAndFaithCooldown;
        public final ModConfigSpec.IntValue supportSoundWaveCooldown;
        public final ModConfigSpec.DoubleValue repairCartDamageMultiplier;
        public final ModConfigSpec.DoubleValue honorAndFaithDamageMultiplier;
        public final ModConfigSpec.DoubleValue supportSoundWaveDamageMultiplier;
        public final ModConfigSpec.DoubleValue edictAttackMultiplier;
        public final ModConfigSpec.IntValue cheesyBurgerGenCooldown;
        public final ModConfigSpec.IntValue cheesyBurgerEatCooldown;
        public final ModConfigSpec.IntValue cheesyBurgerHealPercentage;
        public final ModConfigSpec.IntValue dashShootCooldown;
        public final ModConfigSpec.DoubleValue dashShootDamageMultiplier;
        public final ModConfigSpec.IntValue onsenCooldown;
        public final ModConfigSpec.IntValue moonVeilDuration;
        public final ModConfigSpec.IntValue moonVeilCooldown;
        public final ModConfigSpec.DoubleValue moonVeilHealPercentage;
        public final ModConfigSpec.DoubleValue shieldHealthMultiplier;
        public final ModConfigSpec.IntValue shieldCooldown;
        public final ModConfigSpec.DoubleValue tacticalDamageReduction;
        public final ModConfigSpec.DoubleValue tacticalReflectPercentage;

        public final ModConfigSpec.DoubleValue charmLifeBonusHealth;
        public final ModConfigSpec.DoubleValue charmLifeBonusPercent;
        public final ModConfigSpec.IntValue charmLifeMaxLevel;
        public final ModConfigSpec.DoubleValue charmBondAttackBonus;
        public final ModConfigSpec.DoubleValue charmBondDamageTransfer;
        public final ModConfigSpec.IntValue thousandForgedAbilitySlots;

        /** 燃液发电仓：发电公式（变量 X = 消耗 mB，Y = 燃料温度），默认 X*Y/2。 */
        public final ModConfigSpec.ConfigValue<String> fuelGeneratorFormula;
        /** 燃液发电仓每 tick 消耗的燃料 mB。 */
        public final ModConfigSpec.IntValue fuelGeneratorMbPerTick;
        public final ModConfigSpec.IntValue fuelGeneratorBasicSpeedPercent;
        public final ModConfigSpec.IntValue fuelGeneratorAdvancedSpeedPercent;
        public final ModConfigSpec.IntValue fuelGeneratorBasicParallelPercent;
        public final ModConfigSpec.IntValue fuelGeneratorAdvancedParallelPercent;

        /** 水果滞销：伤害公式，变量 X=饱食度 Y=饱和度 S=弹射伤害 L=等级。 */
        public final ModConfigSpec.ConfigValue<String> fruitGlutDamageFormula;

        /** 冷却平衡模式：开启后冷却器/接口改走冷却时间 + 升级插件逻辑。 */
        public final ModConfigSpec.BooleanValue coolingBalanceEnabled;
        public final ModConfigSpec.IntValue upgradeBasicSpeedPercent;
        public final ModConfigSpec.IntValue upgradeAdvancedSpeedPercent;
        public final ModConfigSpec.IntValue upgradeBasicParallel;
        public final ModConfigSpec.IntValue upgradeAdvancedParallel;
        public final ModConfigSpec.IntValue aeAccelerationSpeedPercent;
        public final ModConfigSpec.IntValue aeAccelerationInstantCards;
                public final ModConfigSpec.IntValue fluidCoolingTicks;

        /** 高级时运额外掉落白名单：物品 id 或标签 id，列表非空时只有名单内的条目会掉落。 */
        public final ModConfigSpec.ConfigValue<List<? extends String>> advanceFortuneWhitelist;
        /** 高级时运额外掉落黑名单：优先级高于白名单。 */
        public final ModConfigSpec.ConfigValue<List<? extends String>> advanceFortuneBlacklist;

        /** 充能器内部 FE 缓存上限。 */
        public final ModConfigSpec.IntValue chargerCapacity;
        /** 充能器每 tick 向物品充入的 FE。 */
        public final ModConfigSpec.IntValue chargerFePerTick;

        /** 默认只保留原版的额外掉落：粗铁 / 粗金 / 粗铜与原版矿物。 */
        public static final List<String> DEFAULT_FORTUNE_WHITELIST = List.of(
                "c:raw_materials/iron",
                "c:raw_materials/gold",
                "c:raw_materials/copper",
                "minecraft:coal",
                "minecraft:redstone",
                "minecraft:amethyst_shard",
                "minecraft:diamond",
                "minecraft:emerald",
                "minecraft:netherite_scrap");

        /** 默认把其它模组的粗矿放进黑名单，避免掉落超级稀有的矿石破坏平衡。 */
        public static final List<String> DEFAULT_FORTUNE_BLACKLIST = List.of(
                "c:raw_materials/platinum",
                "c:raw_materials/osmium",
                "c:raw_materials/iridium",
                "c:raw_materials/silver",
                "c:raw_materials/lead",
                "c:raw_materials/nickel",
                "c:raw_materials/zinc",
                "c:raw_materials/tin");
        Common(ModConfigSpec.Builder builder) {

            useDarkGui = builder.comment("Use dark GUI textures instead of light ones")
                                        .define("useDarkGui", true);

                        logDirtBlock = builder.comment("Whether to log the dirt block on common setup").define("logDirtBlock", true);
                        magicNumber = builder.comment("A magic number").defineInRange("magicNumber", 42, 0, Integer.MAX_VALUE);
                        magicNumberIntroduction = builder.comment("What you want the introduction message to be for the magic number").define("magicNumberIntroduction", "The magic number is... ");
                        itemStrings = builder.comment("A list of items to log on common setup.").defineListAllowEmpty("items", List.of("minecraft:iron_ingot"), () -> "", Common::validateItemName);
                        showStrengthBonus = builder.comment("Attack bonus multiplier for 'Show My Strength' (1.05 = +5%)").defineInRange("show_strength_bonus", 1.05, 1.0, 10.0);


                        builder.comment("Tinkers Rainbow Modifier Settings").push("modifiers");

                        builder.push("cheesy_burger");
                        cheesyBurgerGenCooldown = builder.comment("Cooldown for generating food in ticks (100 = 5s)").defineInRange("gen_cooldown", 100, 0, 72000);
                        cheesyBurgerEatCooldown = builder.comment("Cooldown for auto-eating food in ticks (100 = 5s)").defineInRange("eat_cooldown", 100, 0, 72000);
            cheesyBurgerHealPercentage = builder.comment("Heal percentage when eating (20 = 20% of max health)").defineInRange("heal_percentage", 20, 0, 100);
                        builder.pop();

                        builder.push("repair_cart");
                        repairCartCooldown = builder.comment("Cooldown in ticks (100 = 5s)").defineInRange("cooldown", 100, 0, 72000);
            repairCartDamageMultiplier = builder.comment("Damage multiplier based on player attack damage").defineInRange("damage_multiplier", 3.0, 0.0, 100.0);
                        builder.pop();

                        builder.push("honor_and_faith");
                        honorAndFaithCooldown = builder.comment("Cooldown in ticks (160 = 8s)").defineInRange("cooldown", 160, 0, 72000);
            honorAndFaithDamageMultiplier = builder.comment("Damage multiplier based on player attack damage").defineInRange("damage_multiplier", 4.0, 0.0, 100.0);
                        builder.pop();

                        builder.push("support_sound_wave");
                        supportSoundWaveCooldown = builder.comment("Cooldown in ticks (200 = 10s)").defineInRange("cooldown", 200, 0, 72000);
            supportSoundWaveDamageMultiplier = builder.comment("Damage multiplier based on player attack damage").defineInRange("damage_multiplier", 1.5, 0.0, 100.0);
                        builder.pop();

                        builder.push("edict_of_investigation");
            edictAttackMultiplier = builder.comment("Attack damage multiplier (1.5 = +50%)").defineInRange("attack_multiplier", 1.5, 1.0, 10.0);
                        builder.pop();

                        builder.push("dash_shoot");
                        dashShootCooldown = builder.comment("Cooldown in ticks (200 = 10s)").defineInRange("cooldown", 200, 0, 72000);
            dashShootDamageMultiplier = builder.comment("Damage multiplier based on player attack damage").defineInRange("damage_multiplier", 3.0, 0.0, 100.0);
                        builder.pop();

                        builder.push("onsen");
            onsenCooldown = builder.comment("Cooldown in ticks (40 = 2s)").defineInRange("cooldown", 40, 0, 72000);
                        builder.pop();

                        builder.push("moon_veil");
                        moonVeilDuration = builder.comment("Duration of the invincibility and healing state in ticks (200 = 10s)").defineInRange("duration", 200, 0, 72000);
                        moonVeilCooldown = builder.comment("Cooldown in ticks (600 = 30s)").defineInRange("cooldown", 600, 0, 72000);
            moonVeilHealPercentage = builder.comment("Percentage of incoming damage converted to healing (0.2 = 20%)").defineInRange("heal_percentage", 0.2, 0.0, 10.0);
                        builder.pop();

                        builder.push("tactical_shield");
                        shieldHealthMultiplier = builder.comment("Max shield = Max Health * this multiplier (4.3 = 430%)").defineInRange("health_multiplier", 4.3, 1.0, 100.0);
                        shieldCooldown = builder.comment("Cooldown after shield breaks in ticks (2400 = 120s)").defineInRange("cooldown", 2400, 0, 72000);
                        tacticalDamageReduction = builder.comment("Damage reduction while shield is active (0.4 = 40% reduction)").defineInRange("damage_reduction", 0.4, 0.0, 1.0);
            tacticalReflectPercentage = builder.comment("Reflect damage percentage based on max shield (0.1 = 10%)").defineInRange("reflect_percentage", 0.1, 0.0, 10.0);
            builder.pop();

            builder.push("charm_life_boost");
            charmLifeBonusHealth = builder.comment("Flat max health per Life Boost level")
                    .defineInRange("health_per_level", 2.0, 0.0, 100.0);
            charmLifeBonusPercent = builder.comment("Max health percent per Life Boost level (0.01 = +1%)")
                    .defineInRange("percent_per_level", 0.01, 0.0, 10.0);
            charmLifeMaxLevel = builder.comment("Maximum Life Boost levels")
                    .defineInRange("max_level", 5, 1, 100);
            builder.pop();

            builder.push("charm_bond");
            charmBondAttackBonus = builder.comment("Attack damage bonus while wearing a bonded charm (0.20 = +20%)")
                    .defineInRange("attack_bonus", 0.20, 0.0, 10.0);
            charmBondDamageTransfer = builder.comment("Fraction of pet damage transferred to the owner (1.0 = 100%)")
                    .defineInRange("damage_transfer", 1.0, 0.0, 1.0);
            builder.pop();

            builder.push("thousand_forged");
            thousandForgedAbilitySlots = builder.comment("Ability slots consumed by each Thousand Forged Fusion")
                    .defineInRange("ability_slots", 1, 1, 100);
            builder.pop();

                        builder.pop();


                        builder.comment("Cooldown Bar Settings").push("cooldown_bar");
                        cooldownBarX = builder.comment("The X position of the cooldown bar on screen").defineInRange("cooldownBarX", -1, -1, 10000);
            cooldownBarY = builder.comment("The Y position of the cooldown bar on screen").defineInRange("cooldownBarY", -1, -1, 10000);
                        builder.pop();

                        builder.comment("Shield Bar Settings").push("shield_bar");
                        shieldBarX = builder.comment("The X position of the shield bar on screen").defineInRange("shieldBarX", -1, -1, 10000);
            shieldBarY = builder.comment("The Y position of the shield bar on screen").defineInRange("shieldBarY", -1, -1, 10000);
                        builder.pop();

                        builder.push("fuel_generator");
            fuelGeneratorFormula = builder.comment(
                            "Generation formula. X = fuel mB consumed per tick, Y = fuel temperature. ",
                            "Supports + - * / % ^ and parentheses. Default: X*Y/2")
                                        .define("generation_formula", "X*Y/2");
            fuelGeneratorMbPerTick = builder.comment("Fuel mB consumed per tick")
                                        .defineInRange("mb_per_tick", 1, 1, 100000);
            fuelGeneratorBasicSpeedPercent = builder.comment(
                            "Basic speed upgrade: +% fuel per tick and +% generation (same efficiency)")
                                        .defineInRange("basic_speed_percent", 20, 0, 1000);
            fuelGeneratorAdvancedSpeedPercent = builder.comment(
                            "Advanced speed upgrade: +% fuel per tick and +% generation (same efficiency)")
                                        .defineInRange("advanced_speed_percent", 40, 0, 1000);
            fuelGeneratorBasicParallelPercent = builder.comment(
                            "Basic parallel upgrade: +% generation only (fuel efficiency)")
                                        .defineInRange("basic_parallel_percent", 10, 0, 1000);
            fuelGeneratorAdvancedParallelPercent = builder.comment(
                            "Advanced parallel upgrade: +% generation only (fuel efficiency)")
                    .defineInRange("advanced_parallel_percent", 20, 0, 1000);
                        builder.pop();

                        builder.push("fruit_glut");
            fruitGlutDamageFormula = builder.comment(
                            "Damage formula for the Fruit Glut (水果滞销) trait.",
                            "Variables: X = food nutrition (饱食度), Y = food saturation (饱和度),",
                            "S = tool projectile damage stat, L = modifier level.",
                            "Supports + - * / % ^ and parentheses. Default: X + Y")
                    .define("damage_formula", "X + Y");
            builder.pop();

            builder.push("cooling_balance");
            coolingBalanceEnabled = builder.comment(
                            "Enable the cooling balance mode: cooler and seared interface wait for the",
                            "vanilla casting cooldown and support 4 upgrade slots.")
                                        .define("enabled", false);
            upgradeBasicSpeedPercent = builder.comment("Basic speed upgrade: +% cooling speed per card")
                                        .defineInRange("basic_speed_percent", 20, 0, 1000);
            upgradeAdvancedSpeedPercent = builder.comment("Advanced speed upgrade: +% cooling speed per card")
                                        .defineInRange("advanced_speed_percent", 40, 0, 1000);
            upgradeBasicParallel = builder.comment("Basic parallel upgrade: items per batch per card")
                                        .defineInRange("basic_parallel", 4, 1, 1000);
            upgradeAdvancedParallel = builder.comment("Advanced parallel upgrade: items per batch per card")
                                        .defineInRange("advanced_parallel", 10, 1, 1000);
            aeAccelerationSpeedPercent = builder.comment(
                            "AE2 acceleration card: +% cooling speed per card (interface only)")
                                        .defineInRange("ae_acceleration_speed_percent", 100, 0, 1000);
            aeAccelerationInstantCards = builder.comment(
                            "With at least this many AE2 acceleration cards the interface output is instant")
                                        .defineInRange("ae_acceleration_instant_cards", 3, 1, 8);
            fluidCoolingTicks = builder.comment("Cooling ticks used when outputting pure fluid")
                    .defineInRange("fluid_cooling_ticks", 40, 1, 72000);
            builder.pop();

            builder.comment("Advance Fortune (高级时运) extra drop filter").push("advance_fortune");
            advanceFortuneWhitelist = builder.comment(
                            "高级时运额外掉落的允许列表，支持物品 id（minecraft:diamond）和标签 id（c:raw_materials/iron）。",
                            "列表非空时只有名单内的条目会掉落；留空表示不按白名单限制。",
                            "默认只保留原版：粗铁/粗金/粗铜，以及煤炭、红石、紫水晶、钻石、绿宝石、下界合金碎片。")
                    .defineListAllowEmpty("whitelist", DEFAULT_FORTUNE_WHITELIST, () -> "",
                            Config.Common::validateResourceLocation);
            advanceFortuneBlacklist = builder.comment(
                            "高级时运额外掉落的禁用列表，优先级高于白名单。",
                            "默认把其它模组的粗矿（铂、锇、铱、银、铅、镍、锌、锡）放进黑名单，",
                            "避免掉落超级稀有的矿石破坏平衡；需要时可以自行删除或补充。")
                    .defineListAllowEmpty("blacklist", DEFAULT_FORTUNE_BLACKLIST, () -> "",
                            Config.Common::validateResourceLocation);
            builder.pop();

            builder.comment("Charger (充能器) Settings").push("charger");
            chargerCapacity = builder.comment("充能器内部 FE 缓存上限")
                    .defineInRange("capacity", Integer.MAX_VALUE, 1, Integer.MAX_VALUE);
            chargerFePerTick = builder.comment("充能器每 tick 向物品充入的 FE")
                    .defineInRange("fe_per_tick", 1_000_000, 1, Integer.MAX_VALUE);
            builder.pop();
        }

        /** 配置项允许物品 id 或标签 id，只要是合法的资源位置即可。 */
        private static boolean validateResourceLocation(final Object obj) {
            return obj instanceof String entry && ResourceLocation.tryParse(entry) != null;
        }

        private static boolean validateItemName(final Object obj) {
            return obj instanceof String itemName && BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(itemName));
        }
    }
}
