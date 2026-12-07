package org.moliyy.tinkers_rainbow.smeltery;

import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.moliyy.tinkers_rainbow.TinkersRainbow;

/**
 * 冶炼炉 / 熔铸炉上的 4 个扩展升级槽（作为方块实体的 attachment 自动存盘）。
 * <p>
 * 只接受速度升级：基础 ×2、高级 ×4、终极 ×8；<b>同档加算、异档乘算</b>。
 */
public class SmelteryUpgradeData implements INBTSerializable<CompoundTag> {
    public static final int SLOTS = 4;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

    public NonNullList<ItemStack> items() {
        return items;
    }

    public ItemStack getStack(int slot) {
        return slot >= 0 && slot < SLOTS ? items.get(slot) : ItemStack.EMPTY;
    }

    public void setStack(int slot, ItemStack stack) {
        if (slot >= 0 && slot < SLOTS) {
            items.set(slot, stack);
        }
    }

    /** 速度倍率：没有升级返回 1。 */
    public int speedMultiplier() {
        int basic = 0;
        int advanced = 0;
        int ultimate = 0;
        for (ItemStack stack : items) {
            int tier = tierOf(stack);
            if (tier == 1) {
                basic++;
            } else if (tier == 2) {
                advanced++;
            } else if (tier == 3) {
                ultimate++;
            }
        }
        int result = 1;
        if (basic > 0) {
            result *= 1 + basic * (2 - 1);
        }
        if (advanced > 0) {
            result *= 1 + advanced * (4 - 1);
        }
        if (ultimate > 0) {
            result *= 1 + ultimate * (8 - 1);
        }
        return result;
    }

    public static boolean isSpeedUpgrade(ItemStack stack) {
        return tierOf(stack) > 0;
    }

    /** 1 基础 / 2 高级 / 3 终极；不是速度升级返回 0。 */
    public static int tierOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null || !TinkersRainbow.MODID.equals(id.getNamespace())) {
            return 0;
        }
        String path = id.getPath();
        if (!path.endsWith("_speed")) {
            return 0;
        }
        if (path.contains("ultimate")) {
            return 3;
        }
        if (path.contains("advanced")) {
            return 2;
        }
        if (path.contains("basic")) {
            return 1;
        }
        return 0;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, items, provider);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        for (int i = 0; i < SLOTS; i++) {
            items.set(i, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, items, provider);
    }
}
