package org.moliyy.tinkers_rainbow.flux;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;


public final class FluxEnergy {
    /** 通量注入后工具的默认储量上限（被更高档电容强化时会被替换） */
    public static final int MAX_ENERGY = 1_000_000;
    /** 1 点耐久相当于多少 FE */
    public static final int FE_PER_DURABILITY = 100;

    private static final String TAG_ENERGY = "Energy";
    /** 工具持久化数据里存 FE 的键 */
    public static final ResourceLocation TOOL_KEY =
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "flux_energy");
    /** 工具持久化数据里存 FE 上限的键（由强化时使用的电容档位决定） */
    public static final ResourceLocation TOOL_CAPACITY_KEY =
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "flux_capacity");

    private FluxEnergy() {
    }

    public static int clamp(int energy) {
        if (energy < 0) {
            return 0;
        }
        return Math.min(energy, MAX_ENERGY);
    }

    private static int clampTo(int capacity, int energy) {
        if (energy < 0) {
            return 0;
        }
        return Math.min(energy, Math.max(1, capacity));
    }

    /** 物品的储电上限：电容按等级，其它（工具）为通量注入上限。 */
    public static int getCapacity(ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() instanceof BlueSteelCapacitorItem capacitor) {
            return capacitor.getTier().capacity();
        }
        return MAX_ENERGY;
    }

    public static boolean isCapacitor(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof BlueSteelCapacitorItem;
    }


    public static int getStored(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        int stored = data == null ? 0 : data.copyTag().getInt(TAG_ENERGY);
        return clampTo(getCapacity(stack), stored);
    }

    public static void setStored(ItemStack stack, int energy) {
        if (stack.isEmpty()) {
            return;
        }
        int clamped = clampTo(getCapacity(stack), energy);
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt(TAG_ENERGY, clamped);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }


    /** 工具的储电上限：由强化时消耗的电容档位决定，默认 1,000,000 FE。 */
    public static int getToolCapacity(IToolStackView tool) {
        int capacity = tool.getPersistentData().getInt(TOOL_CAPACITY_KEY);
        return capacity > 0 ? capacity : MAX_ENERGY;
    }

    public static void setToolCapacity(IToolStackView tool, int capacity) {
        tool.getPersistentData().putInt(TOOL_CAPACITY_KEY, Math.max(1, capacity));
    }

    public static int getToolEnergy(IToolStackView tool) {
        return clampTo(getToolCapacity(tool), tool.getPersistentData().getInt(TOOL_KEY));
    }

    public static void setToolEnergy(IToolStackView tool, int energy) {
        tool.getPersistentData().putInt(TOOL_KEY, clampTo(getToolCapacity(tool), energy));
    }

    /** 该物品是否带 FE 存储（电容或通了通量注入的工具）。 */
    public static boolean hasEnergyStorage(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        IEnergyStorage storage = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        return storage != null && storage.getMaxEnergyStored() > 0;
    }


    /**
     * 方块上所有可用的 FE 存储：无面 + 六个面各一份（去重）。
     * 有些模组（如 Mekanism 的能量立方）按面返回不同的能力实例，逐面尝试才能抽到电。
     */
    public static java.util.List<IEnergyStorage> findBlockEnergies(Level level, BlockPos pos) {
        java.util.List<IEnergyStorage> found = new java.util.ArrayList<>();
        if (level == null || pos == null) {
            return found;
        }
        IEnergyStorage nullSide = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, null);
        if (nullSide != null) {
            found.add(nullSide);
        }
        for (Direction direction : Direction.values()) {
            IEnergyStorage storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, direction);
            if (storage == null) {
                continue;
            }
            boolean duplicate = false;
            for (IEnergyStorage existing : found) {
                if (existing == storage) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                found.add(storage);
            }
        }
        return found;
    }

    @Nullable
    public static IEnergyStorage findBlockEnergy(Level level, BlockPos pos) {
        if (level == null || pos == null) {
            return null;
        }
        IEnergyStorage storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, null);
        if (storage != null) {
            return storage;
        }
        for (Direction direction : Direction.values()) {
            storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, direction);
            if (storage != null) {
                return storage;
            }
        }
        return null;
    }
}
