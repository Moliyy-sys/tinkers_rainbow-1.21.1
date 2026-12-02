package org.moliyy.tinkers_rainbow.crate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.world.item.ItemStack;

/** 普通蓝钢板条箱的整理/排序：先合并可叠加物品，再按所选规则排序。 */
public final class CrateSorting {

    private CrateSorting() {
    }

    public static void sort(BlueSteelCrateBlockEntity crate, int mode) {
        int slotCount = BlueSteelCrateBlockEntity.SLOT_COUNT;
        int limit = crate.getMaxStackSize();
        List<ItemStack> merged = new ArrayList<>();

        for (int i = 0; i < slotCount; i++) {
            ItemStack stack = crate.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack remaining = stack.copy();
            for (ItemStack existing : merged) {
                if (!remaining.isEmpty() && ItemStack.isSameItemSameComponents(existing, remaining)
                        && existing.getCount() < limit) {
                    int move = Math.min(limit - existing.getCount(), remaining.getCount());
                    existing.grow(move);
                    remaining.shrink(move);
                }
            }
            while (!remaining.isEmpty()) {
                int take = Math.min(limit, remaining.getCount());
                ItemStack part = remaining.copyWithCount(take);
                merged.add(part);
                remaining.shrink(take);
            }
        }

        Comparator<ItemStack> comparator = switch (mode) {
            case CrateSortPayload.MODE_QUANTITY -> Comparator.comparingInt(ItemStack::getCount).reversed()
                    .thenComparing(CrateSorting::nameKey);
            case CrateSortPayload.MODE_TAG -> Comparator.comparing(CrateSorting::tagKey)
                    .thenComparing(CrateSorting::nameKey);
            case CrateSortPayload.MODE_COMPACT -> null;
            default -> Comparator.comparing(CrateSorting::nameKey);
        };
        if (comparator != null) {
            merged.sort(comparator);
        }

        for (int i = 0; i < slotCount; i++) {
            crate.setItem(i, i < merged.size() ? merged.get(i) : ItemStack.EMPTY);
        }
        crate.setChanged();
    }

    private static String nameKey(ItemStack stack) {
        return stack.getHoverName().getString().toLowerCase();
    }

    private static String tagKey(ItemStack stack) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
