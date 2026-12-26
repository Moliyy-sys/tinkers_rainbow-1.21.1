package org.moliyy.tinkers_rainbow.mixin.curios;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.tuple.ImmutableTriple;
import org.moliyy.tinkers_rainbow.charm.CharmEffects;
import org.moliyy.tinkers_rainbow.modifiers.ThousandForgedModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.ISlotType;
import top.theillusivec4.curios.common.CuriosHelper;

/** Adds fused Hundred-Forged curios to Curios' legacy equipped-curio helper. */
@Mixin(CuriosHelper.class)
@Pseudo
public abstract class CuriosHelperMixin {
    private static final int VIRTUAL_INDEX_BASE = 1000;

    @Inject(method = "findEquippedCurio(Ljava/util/function/Predicate;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/Optional;",
            at = @At("RETURN"), cancellable = true)
    private void tinkersRainbow$findFusedEquippedCurio(Predicate<ItemStack> filter, LivingEntity wearer,
                                                       CallbackInfoReturnable<Optional<ImmutableTriple<String, Integer, ItemStack>>> cir) {
        if (cir.getReturnValue().isPresent()) {
            return;
        }
        CharmEffects.EquippedCharm charm = CharmEffects.find(wearer);
        if (charm == null || !ThousandForgedModifier.has(charm.tool())) {
            return;
        }
        List<ItemStack> fused = ThousandForgedModifier.getFusedCurios(charm.tool(), wearer.level().registryAccess());
        for (int i = 0; i < fused.size(); i++) {
            ItemStack stack = fused.get(i);
            if (stack.isEmpty() || !filter.test(stack)) {
                continue;
            }
            List<String> slots = new ArrayList<>();
            Map<String, ISlotType> resolved = CuriosApi.getItemStackSlots(stack, wearer);
            for (String identifier : resolved.keySet()) {
                if (identifier != null && !identifier.isBlank() && !slots.contains(identifier)) {
                    slots.add(identifier);
                }
            }
            String slot = slots.isEmpty() ? "charm" : slots.get(0);
            cir.setReturnValue(Optional.of(ImmutableTriple.of(slot, VIRTUAL_INDEX_BASE + i, stack.copy())));
            return;
        }
    }
}
