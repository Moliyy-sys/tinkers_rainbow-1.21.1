package org.moliyy.tinkers_rainbow.modifiers;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.moliyy.tinkers_rainbow.flux.FluxEnergy;
import slimeknights.mantle.client.TooltipKey;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.hook.display.TooltipModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

public class ThousandForgedModifier extends Modifier implements TooltipModifierHook {
    public static final ModifierId ID =
            new ModifierId(ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "thousand_forged"));
    /** Legacy id-only list, kept so old charms still resolve their items. */
    public static final ResourceLocation DATA_KEY =
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "thousand_forged_curios");
    /** Full stack copies, used by new charms so components/NBT survive the fusion. */
    public static final ResourceLocation SAVED_CURIOS_KEY =
            ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "thousand_forged_saved_curios");
    private static final int MAX_FUSED_CURIOS = 64;

    @Override
    protected void registerHooks(ModuleHookMap.Builder hookBuilder) {
        hookBuilder.addHook(this, ModifierHooks.TOOLTIP);
    }

    public static boolean has(IToolStackView tool) {
        if (tool == null) {
            return false;
        }
        ModifierEntry entry = tool.getModifier(ID);
        return entry != null && entry.getLevel() > 0 && ID.equals(entry.getId());
    }

    public static boolean hasFlux(IToolStackView tool) {
        return FluxInjectionModifier.hasModifier(tool);
    }

    /** Client-safe fused list: full saved stacks when a registry provider is available, else id-only. */
    public static List<ItemStack> getFusedCurios(IToolStackView tool) {
        return getFusedCurios(tool, null);
    }

    public static List<ItemStack> getFusedCurios(IToolStackView tool, @Nullable HolderLookup.Provider registries) {
        List<ItemStack> saved = getSavedCurios(tool, registries);
        if (!saved.isEmpty()) {
            return saved;
        }
        List<ItemStack> result = new ArrayList<>();
        if (tool == null) {
            return result;
        }
        ListTag list = tool.getPersistentData().getList(DATA_KEY, 8);
        int limit = Math.min(list.size(), MAX_FUSED_CURIOS);
        for (int i = 0; i < limit; i++) {
            ResourceLocation id = ResourceLocation.tryParse(list.getString(i));
            if (id == null) {
                continue;
            }
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item != null && item != net.minecraft.world.item.Items.AIR) {
                result.add(new ItemStack(item));
            }
        }
        return result;
    }

    public static List<ItemStack> getSavedCurios(IToolStackView tool, @Nullable HolderLookup.Provider registries) {
        List<ItemStack> result = new ArrayList<>();
        if (tool == null || registries == null || !tool.getPersistentData().contains(SAVED_CURIOS_KEY)) {
            return result;
        }
        ListTag list = tool.getPersistentData().getList(SAVED_CURIOS_KEY, 10);
        int limit = Math.min(list.size(), MAX_FUSED_CURIOS);
        for (int i = 0; i < limit; i++) {
            Tag tag = list.get(i);
            if (!(tag instanceof CompoundTag compound)) {
                continue;
            }
            ItemStack parsed = ItemStack.parseOptional(registries, compound);
            if (!parsed.isEmpty()) {
                result.add(parsed);
            }
        }
        return result;
    }

    public static void saveCurios(IToolStackView tool, HolderLookup.Provider registries, List<ItemStack> stacks) {
        if (tool == null || registries == null) {
            return;
        }
        ListTag list = new ListTag();
        for (int i = 0; i < Math.min(stacks.size(), MAX_FUSED_CURIOS); i++) {
            ItemStack stack = stacks.get(i);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            Tag saved = stack.save(registries);
            if (saved != null) {
                list.add(saved);
            }
        }
        tool.getPersistentData().put(SAVED_CURIOS_KEY, list);
    }

    @Override
    public void addTooltip(IToolStackView tool, ModifierEntry modifier, @Nullable Player player,
                           List<Component> tooltip, TooltipKey key, TooltipFlag flag) {
        if (!key.isShiftOrUnknown()) {
            tooltip.add(Component.translatable("tooltip.tinkers_rainbow.thousand_forged.hold_shift")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }

        List<ItemStack> curios = player != null
                ? getFusedCurios(tool, player.level().registryAccess())
                : getFusedCurios(tool);
        if (!curios.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.tinkers_rainbow.thousand_forged.list")
                    .withStyle(ChatFormatting.GOLD));
            for (ItemStack stack : curios) {
                tooltip.add(Component.literal("  - ")
                        .append(stack.getHoverName())
                        .withStyle(ChatFormatting.AQUA));
            }
        }
        if (FluxInjectionModifier.hasModifier(tool)) {
            tooltip.add(Component.translatable("tooltip.tinkers_rainbow.thousand_forged.flux",
                            FluxEnergy.getToolEnergy(tool), FluxEnergy.getToolCapacity(tool))
                    .withStyle(ChatFormatting.RED));
        }
        if (curios.isEmpty() && !FluxInjectionModifier.hasModifier(tool)) {
            tooltip.add(Component.translatable("tooltip.tinkers_rainbow.thousand_forged.empty")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static List<String> readFusedIds(IToolStackView tool) {
        List<String> result = new ArrayList<>();
        if (tool == null) {
            return result;
        }
        ListTag list = tool.getPersistentData().getList(DATA_KEY, 8);
        int limit = Math.min(list.size(), MAX_FUSED_CURIOS);
        for (int i = 0; i < limit; i++) {
            result.add(list.getString(i));
        }
        return result;
    }

    public static void writeFusedIds(IToolStackView tool, List<String> ids) {
        if (tool == null) {
            return;
        }
        ListTag list = new ListTag();
        for (String id : ids) {
            list.add(net.minecraft.nbt.StringTag.valueOf(id));
        }
        tool.getPersistentData().put(DATA_KEY, list);
    }
}
