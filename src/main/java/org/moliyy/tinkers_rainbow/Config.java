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
        }

        private static boolean validateItemName(final Object obj) {
            return obj instanceof String itemName && BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(itemName));
        }
    }
}