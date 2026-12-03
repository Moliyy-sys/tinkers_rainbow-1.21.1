package org.moliyy.tinkers_rainbow.crate;

import net.p3pp3rf1y.sophisticatedcore.upgrades.stack.StackUpgradeItem;

public class SophisticatedCrateStackUpgradeItem extends StackUpgradeItem implements StackUpgradeLike {

    private final int multiplier;

    public SophisticatedCrateStackUpgradeItem(int multiplier) {
        super(multiplier, new net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeCountLimitConfig() {
            @Override
            public int getMaxUpgradesPerStorage(String storageType, net.minecraft.resources.ResourceLocation upgradeId) {
                return 5;
            }

            @Override
            public int getMaxUpgradesInGroupPerStorage(String storageType,
                                                       net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeGroup group) {
                return 5;
            }
        });
        this.multiplier = multiplier;
    }

    @Override
    public int getMultiplier() {
        return this.multiplier;
    }
}
