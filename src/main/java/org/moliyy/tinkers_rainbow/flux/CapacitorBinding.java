package org.moliyy.tinkers_rainbow.flux;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;


public final class CapacitorBinding {
    private static final String TAG_DIMENSION = "BoundDimension";
    private static final String TAG_POS = "BoundPos";
    private static final String TAG_OWNER = "BoundOwner";

    private CapacitorBinding() {
    }


    public record Bound(ResourceKey<Level> dimension, BlockPos pos) {
        public String describe() {
            return dimension.location() + " [" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + "]";
        }
    }

    @Nullable
    public static Bound get(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        CompoundTag tag = data.copyTag();
        if (!tag.contains(TAG_DIMENSION) || !tag.contains(TAG_POS)) {
            return null;
        }
        ResourceLocation location = ResourceLocation.tryParse(tag.getString(TAG_DIMENSION));
        if (location == null) {
            return null;
        }
        return new Bound(ResourceKey.create(Registries.DIMENSION, location), BlockPos.of(tag.getLong(TAG_POS)));
    }

    public static void set(ItemStack stack, ResourceKey<Level> dimension, BlockPos pos) {
        if (stack.isEmpty()) {
            return;
        }
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putString(TAG_DIMENSION, dimension.location().toString());
        tag.putLong(TAG_POS, pos.asLong());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static void clear(ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return;
        }
        CompoundTag tag = data.copyTag();
        tag.remove(TAG_DIMENSION);
        tag.remove(TAG_POS);
        tag.remove(TAG_OWNER);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
}
