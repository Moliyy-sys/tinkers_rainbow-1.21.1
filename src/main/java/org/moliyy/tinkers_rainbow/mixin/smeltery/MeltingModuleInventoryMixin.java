package org.moliyy.tinkers_rainbow.mixin.smeltery;

import net.minecraft.world.item.ItemStack;
import org.moliyy.tinkers_rainbow.smeltery.SmelteryUpgrades;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import slimeknights.mantle.block.entity.MantleBlockEntity;
import slimeknights.tconstruct.smeltery.block.entity.module.MeltingModuleInventory;

/**
 * 冶炼速度：把 {@code heatItems(slot, heat)} 的 heat 按扩展升级倍率放大，
 * 这样冶炼炉 / 熔铸炉每 tick 的熔化进度直接翻倍（同档加算、异档乘算）。
 */
@Mixin(MeltingModuleInventory.class)
public abstract class MeltingModuleInventoryMixin {
    @Shadow
    @Final
    private MantleBlockEntity parent;

    @ModifyVariable(method = "heatItems", at = @At("HEAD"), argsOnly = true, index = 2)
    private int tinkersRainbow$boostHeat(int heat) {
        int multiplier = SmelteryUpgrades.multiplier(this.parent);
        if (multiplier <= 1) {
            return heat;
        }
        long boosted = (long) heat * multiplier;
        return (int) Math.min(Integer.MAX_VALUE, boosted);
    }
}
