package org.moliyy.tinkers_rainbow.upgrade;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;

import org.jetbrains.annotations.Nullable;

/** 冷却平衡模式下的升级插件类型。数值在 {@code Config} 的 {@code [cooling_balance]} 段配置。 */
public enum UpgradeType {

    /** 基础速度：+20% 冷却速度。 */
    BASIC_SPEED("basic_speed"),
    /** 高级速度：+40% 冷却速度。 */
    ADVANCED_SPEED("advanced_speed"),
    /** 终极速度：瞬间输出。 */
    ULTIMATE_SPEED("ultimate_speed"),
    /** 基础并行：一次 4 个。 */
    BASIC_PARALLEL("basic_parallel"),
    /** 高级并行：一次 10 个。 */
    ADVANCED_PARALLEL("advanced_parallel"),
    /** 终极并行：瞬间输出可配置数量。 */
    ULTIMATE_PARALLEL("ultimate_parallel"),
    /** AE2 加速卡（焦黑接口 2 型专用）。 */
    AE_ACCELERATION("ae_acceleration");

    /** AE2 版本差异：1.21 的「加速卡」物品 id 为 {@code ae2:speed_card}，旧版为 {@code ae2:acceleration_card}。 */
    public static final ResourceLocation AE_ACCELERATION_CARD =
            ResourceLocation.fromNamespaceAndPath("ae2", "speed_card");
    public static final ResourceLocation AE_ACCELERATION_CARD_LEGACY =
            ResourceLocation.fromNamespaceAndPath("ae2", "acceleration_card");

    private final String id;

    UpgradeType(String id) {
        this.id = id;
    }

    public String id() {
        return this.id;
    }

    public ResourceLocation itemId() {
        return ResourceLocation.fromNamespaceAndPath("tinkers_rainbow", "upgrade_" + this.id);
    }

    /** 从物品堆识别升级类型；不是升级插件则返回 null。 */
    @Nullable
    public static UpgradeType fromStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (UpgradeType type : values()) {
            if (type != AE_ACCELERATION && type.itemId().equals(id)) {
                return type;
            }
        }
        if (AE_ACCELERATION_CARD.equals(id) || AE_ACCELERATION_CARD_LEGACY.equals(id)) {
            return AE_ACCELERATION;
        }
        return null;
    }

    public boolean isSpeed() {
        return this == BASIC_SPEED || this == ADVANCED_SPEED || this == ULTIMATE_SPEED;
    }

    public boolean isParallel() {
        return this == BASIC_PARALLEL || this == ADVANCED_PARALLEL || this == ULTIMATE_PARALLEL;
    }
}
