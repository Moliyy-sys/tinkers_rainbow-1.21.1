package org.moliyy.tinkers_rainbow.crate;

import net.minecraft.world.item.Item;


public class CrateStackUpgradeItem extends Item implements StackUpgradeLike {

    private final int multiplier;

    public CrateStackUpgradeItem(int multiplier, Properties properties) {
        super(properties);
        this.multiplier = multiplier;
    }

    @Override
    public int getMultiplier() {
        return this.multiplier;
    }
}
