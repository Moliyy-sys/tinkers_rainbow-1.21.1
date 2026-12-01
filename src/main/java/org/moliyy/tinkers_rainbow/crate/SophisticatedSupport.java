package org.moliyy.tinkers_rainbow.crate;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** 精妙存储（Sophisticated Storage）联动的软兼容层：只用物品 id 判断，避免未安装时加载其类。 */
public final class SophisticatedSupport {

    private static final String PACKING_TAPE = "packing_tape";

    private SophisticatedSupport() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded("sophisticatedstorage");
    }

    private static ResourceLocation id(ItemStack stack) {
        return stack.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    private static boolean isSophisticated(ResourceLocation id) {
        return id != null && id.getNamespace().startsWith("sophisticated");
    }

    /** 是否是精妙存储/精妙核心的升级插件。 */
    public static boolean isUpgradeItem(ItemStack stack) {
        if (!isLoaded()) {
            return false;
        }
        ResourceLocation id = id(stack);
        return isSophisticated(id) && id.getPath().contains("upgrade");
    }

    /** 是否是包装带。 */
    public static boolean isPackingTape(ItemStack stack) {
        ResourceLocation id = id(stack);
        return isSophisticated(id) && id.getPath().equals(PACKING_TAPE);
    }

    /** 是否是把普通容器升级为精妙存储容器的基础升级。 */
    public static boolean isBasicTierUpgrade(ItemStack stack) {
        ResourceLocation id = id(stack);
        return isSophisticated(id) && id.getPath().equals("basic_tier_upgrade");
    }

    /** 是否是磁铁升级。 */
    public static boolean isMagnetUpgrade(ItemStack stack) {
        ResourceLocation id = id(stack);
        return isSophisticated(id) && id.getPath().contains("magnet");
    }

    /** 是否是堆叠升级；返回堆叠倍率（无升级返回 1）。 */
    public static double stackMultiplier(ItemStack stack) {
        ResourceLocation id = id(stack);
        if (!isSophisticated(id) || !id.getPath().contains("stack_upgrade")) {
            return 1.0D;
        }
        String path = id.getPath();
        int tier = 1;
        int index = path.lastIndexOf("tier_");
        if (index >= 0) {
            try {
                tier = Integer.parseInt(path.substring(index + 5));
            } catch (NumberFormatException ignored) {
                tier = 1;
            }
        }
        return Math.pow(2.0D, tier);
    }
}
