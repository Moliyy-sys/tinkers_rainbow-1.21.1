package org.moliyy.tinkers_rainbow.mixin.curios;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import org.moliyy.tinkers_rainbow.charm.CharmEffects;
import org.moliyy.tinkers_rainbow.modifiers.ThousandForgedModifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.ISlotType;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.common.capability.CurioInventoryCapability;

/**
 * Adds read-only virtual results for curios fused into an equipped
 * Hundred-Forged Charm. Real Curios slots always win and stay untouched.
 */
@Mixin(CurioInventoryCapability.class)
@Pseudo
public abstract class CurioInventoryCapabilityMixin {
    private static final int VIRTUAL_INDEX_BASE = 1000;

    @Shadow
    @Final
    private LivingEntity livingEntity;

    @Inject(method = "findFirstCurio(Ljava/util/function/Predicate;ZLjava/lang/String;)Ljava/util/Optional;",
            at = @At("RETURN"), cancellable = true)
    private void tinkersRainbow$findFirstFusedCurio(Predicate<ItemStack> filter, boolean includeInactive,
                                                    String cacheKey,
                                                    CallbackInfoReturnable<Optional<SlotResult>> cir) {
        if (cir.getReturnValue().isPresent()) {
            return;
        }
        String slotFilter = tinkersRainbow$slotFilter(cacheKey);
        for (FusedSlot entry : tinkersRainbow$fusedSlots()) {
            if (entry.matchesSlot(slotFilter) && filter.test(entry.stack())) {
                cir.setReturnValue(Optional.of(entry.toResult()));
                return;
            }
        }
    }

    @Inject(method = "findCurios(Ljava/util/function/Predicate;ZLjava/lang/String;)Ljava/util/List;",
            at = @At("RETURN"), cancellable = true)
    private void tinkersRainbow$findFusedCurios(Predicate<ItemStack> filter, boolean includeInactive,
                                                String cacheKey,
                                                CallbackInfoReturnable<List<SlotResult>> cir) {
        String slotFilter = tinkersRainbow$slotFilter(cacheKey);
        List<SlotResult> fused = tinkersRainbow$matchingResults(filter,
                slotFilter == null ? null : Set.of(slotFilter));
        if (fused.isEmpty()) {
            return;
        }
        List<SlotResult> results = new ArrayList<>(cir.getReturnValue());
        results.addAll(fused);
        cir.setReturnValue(results);
    }

    @Inject(method = "findCurios(Z[Ljava/lang/String;)Ljava/util/List;",
            at = @At("RETURN"), cancellable = true)
    private void tinkersRainbow$findFusedCuriosBySlot(boolean includeInactive, String[] identifiers,
                                                      CallbackInfoReturnable<List<SlotResult>> cir) {
        Set<String> wanted = new LinkedHashSet<>();
        if (identifiers != null) {
            for (String identifier : identifiers) {
                String normalized = tinkersRainbow$normalizeSlot(identifier);
                if (normalized != null) {
                    wanted.add(normalized);
                }
            }
        }
        if (wanted.isEmpty()) {
            return;
        }
        List<SlotResult> fused = tinkersRainbow$matchingResults(stack -> true, wanted);
        if (fused.isEmpty()) {
            return;
        }
        List<SlotResult> results = new ArrayList<>(cir.getReturnValue());
        results.addAll(fused);
        cir.setReturnValue(results);
    }

    @Inject(method = "findCurio(Ljava/lang/String;IZ)Ljava/util/Optional;",
            at = @At("RETURN"), cancellable = true)
    private void tinkersRainbow$findFusedCurioAt(String identifier, int index, boolean includeInactive,
                                                 CallbackInfoReturnable<Optional<SlotResult>> cir) {
        if (cir.getReturnValue().isPresent()) {
            return;
        }
        String normalized = tinkersRainbow$normalizeSlot(identifier);
        if (normalized == null) {
            return;
        }
        for (FusedSlot entry : tinkersRainbow$fusedSlots()) {
            if (entry.matchesIndex(normalized, index)) {
                cir.setReturnValue(Optional.of(entry.toResult()));
                return;
            }
        }
    }

    @Inject(method = "getFortuneLevel(Lnet/minecraft/world/level/storage/loot/LootContext;)I",
            at = @At("RETURN"), cancellable = true)
    private void tinkersRainbow$addFusedFortune(LootContext context,
                                                CallbackInfoReturnable<Integer> cir) {
        int extra = tinkersRainbow$fusedLevel(context, true);
        if (extra != 0) {
            cir.setReturnValue(cir.getReturnValue() + extra);
        }
    }

    @Inject(method = "getLootingLevel(Lnet/minecraft/world/level/storage/loot/LootContext;)I",
            at = @At("RETURN"), cancellable = true)
    private void tinkersRainbow$addFusedLooting(LootContext context,
                                                CallbackInfoReturnable<Integer> cir) {
        int extra = tinkersRainbow$fusedLevel(context, false);
        if (extra != 0) {
            cir.setReturnValue(cir.getReturnValue() + extra);
        }
    }

    private List<SlotResult> tinkersRainbow$matchingResults(Predicate<ItemStack> filter,
                                                            @Nullable Set<String> wantedSlots) {
        List<SlotResult> results = new ArrayList<>();
        for (FusedSlot entry : tinkersRainbow$fusedSlots()) {
            if ((wantedSlots == null || entry.matchesAny(wantedSlots)) && filter.test(entry.stack())) {
                results.add(entry.toResult());
            }
        }
        return results;
    }

    private int tinkersRainbow$fusedLevel(LootContext context, boolean fortune) {
        int total = 0;
        for (FusedSlot entry : tinkersRainbow$fusedSlots()) {
            ICurio curio = CuriosApi.getCurio(entry.stack()).orElse(null);
            if (curio != null) {
                total += fortune
                        ? curio.getFortuneLevel(entry.toContext(), context)
                        : curio.getLootingLevel(entry.toContext(), context);
            }
        }
        return total;
    }

    private List<FusedSlot> tinkersRainbow$fusedSlots() {
        LivingEntity wearer = this.livingEntity;
        if (wearer == null) {
            return List.of();
        }
        CharmEffects.EquippedCharm charm = CharmEffects.find(wearer);
        if (charm == null || !ThousandForgedModifier.has(charm.tool())) {
            return List.of();
        }
        List<ItemStack> stacks = ThousandForgedModifier.getFusedCurios(charm.tool(), wearer.level().registryAccess());
        if (stacks.isEmpty()) {
            return List.of();
        }
        List<FusedSlot> result = new ArrayList<>(stacks.size());
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            if (stack != null && !stack.isEmpty()) {
                result.add(FusedSlot.of(wearer, stack, i));
            }
        }
        return result;
    }

    @Nullable
    private String tinkersRainbow$slotFilter(@Nullable String cacheKey) {
        String normalized = tinkersRainbow$normalizeSlot(cacheKey);
        if (normalized == null || livingEntity == null) {
            return null;
        }
        return CuriosApi.getEntitySlots(livingEntity).containsKey(normalized) ? normalized : null;
    }

    @Nullable
    private static String tinkersRainbow$normalizeSlot(@Nullable String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || trimmed.contains(" ") || trimmed.startsWith("#")) {
            return null;
        }
        return trimmed;
    }

    private record FusedSlot(LivingEntity wearer, ItemStack stack, int globalIndex, List<String> slots) {
        static FusedSlot of(LivingEntity wearer, ItemStack stack, int globalIndex) {
            Map<String, ISlotType> resolved = CuriosApi.getItemStackSlots(stack, wearer);
            List<String> slots = new ArrayList<>();
            for (String identifier : resolved.keySet()) {
                String normalized = tinkersRainbow$normalizeSlot(identifier);
                if (normalized != null && !slots.contains(normalized)) {
                    slots.add(normalized);
                }
            }
            if (slots.isEmpty()) {
                slots.add("charm");
            }
            return new FusedSlot(wearer, stack.copy(), VIRTUAL_INDEX_BASE + globalIndex, List.copyOf(slots));
        }

        boolean matchesAny(Set<String> wanted) {
            for (String slot : slots) {
                if (wanted.contains(slot)) {
                    return true;
                }
            }
            return false;
        }

        boolean matchesSlot(@Nullable String wanted) {
            return wanted == null || slots.contains(wanted);
        }

        boolean matchesIndex(String identifier, int index) {
            return globalIndex == index && slots.contains(identifier);
        }

        SlotContext toContext() {
            return new SlotContext(slots.get(0), wearer, globalIndex, false, true);
        }

        SlotResult toResult() {
            return new SlotResult(toContext(), stack);
        }
    }
}
