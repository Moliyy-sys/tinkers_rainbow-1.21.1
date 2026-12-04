package org.moliyy.tinkers_rainbow.crate;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;

/**
 * 允许单格数量超过 99 的物品栏。
 *
 * <p>原版 {@code ItemStack} 的 NBT 编解码把 {@code count} 限制在 [1, 99]
 * （1.21 起 count 范围写死在 codec 里），所以把 12288 个物品直接塞进一个
 * ItemStack 后存盘会抛
 * {@code IllegalStateException: Value must be within range [1;99]: 128}，
 * 方块实体整份数据都写不进去。这里把真实数量单独存成 {@code Count} 字段，
 * 栈内 {@code count} 固定为 1，读写都绕开那个范围检查。</p>
 */
public class CrateItemStackHandler extends ItemStackHandler {

    private static final String TAG_COUNT = "Count";

    public CrateItemStackHandler(int size) {
        super(size);
    }

    @Override
    public @NotNull CompoundTag serializeNBT(HolderLookup.@NotNull Provider provider) {
        ListTag items = new ListTag();
        for (int i = 0; i < this.stacks.size(); i++) {
            ItemStack stack = this.stacks.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putInt("Slot", i);
            entry.put("Item", stack.copyWithCount(1).save(provider));
            entry.putInt(TAG_COUNT, stack.getCount());
            items.add(entry);
        }
        CompoundTag tag = new CompoundTag();
        tag.putInt("Size", this.stacks.size());
        tag.put("Items", items);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.@NotNull Provider provider, CompoundTag nbt) {
        if (nbt.contains("Size", Tag.TAG_INT)) {
            int size = nbt.getInt("Size");
            if (size != this.stacks.size()) {
                this.stacks = NonNullList.withSize(size, ItemStack.EMPTY);
            }
        }
        ListTag items = nbt.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag entry = items.getCompound(i);
            int slot = entry.getInt("Slot");
            if (slot < 0 || slot >= this.stacks.size()) {
                continue;
            }
            ItemStack stack = ItemStack.parseOptional(provider, entry.getCompound("Item"));
            if (stack.isEmpty()) {
                continue;
            }
            // 兼容旧格式（没有 Count 字段时就是普通 ItemStack 数量）
            if (entry.contains(TAG_COUNT, Tag.TAG_INT)) {
                stack.setCount(Math.max(1, entry.getInt(TAG_COUNT)));
            }
            this.stacks.set(slot, stack);
        }
        this.onLoad();
    }
}
