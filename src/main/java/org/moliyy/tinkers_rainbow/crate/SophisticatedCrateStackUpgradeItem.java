package org.moliyy.tinkers_rainbow.crate;

import net.minecraft.resources.ResourceLocation;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeCountLimitConfig;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeGroup;
import net.p3pp3rf1y.sophisticatedcore.upgrades.stack.StackUpgradeItem;
import org.jetbrains.annotations.NotNull;

public class SophisticatedCrateStackUpgradeItem extends StackUpgradeItem implements StackUpgradeLike {

    private final int multiplier;

    public SophisticatedCrateStackUpgradeItem(int multiplier) {
        super(multiplier, new IUpgradeCountLimitConfig() {
            @Override
            public int getMaxUpgradesPerStorage(@NotNull String storageType, ResourceLocation upgradeId) {
                return 5;
            }

            @Override
            public int getMaxUpgradesInGroupPerStorage(@NotNull String storageType,
                                                       @NotNull UpgradeGroup group) {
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
