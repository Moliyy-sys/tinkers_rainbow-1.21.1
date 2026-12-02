package org.moliyy.tinkers_rainbow.crate;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.world.item.ItemStack;

import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeCountLimitConfig;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeGroup;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

/** 本模组自己的堆叠升级：同类加算、不同类乘算。 */
public class CrateStackUpgradeItem extends UpgradeItemBase<CrateStackUpgradeItem.Wrapper> {

    private static final IUpgradeCountLimitConfig LIMIT_CONFIG = new IUpgradeCountLimitConfig() {
        @Override
        public int getMaxUpgradesPerStorage(String storageType, net.minecraft.resources.ResourceLocation upgradeId) {
            return 5;
        }

        @Override
        public int getMaxUpgradesInGroupPerStorage(String storageType, UpgradeGroup group) {
            return 5;
        }
    };

    public static final UpgradeType<Wrapper> TYPE = new UpgradeType<>(
            (storageWrapper, stack, changed) -> new Wrapper(storageWrapper, stack, changed));

    private final int multiplier;

    public CrateStackUpgradeItem(int multiplier, Properties properties) {
        super(LIMIT_CONFIG);
        this.multiplier = multiplier;
    }

    public int getMultiplier() {
        return this.multiplier;
    }

    @Override
    public UpgradeType<Wrapper> getType() {
        return TYPE;
    }

    @Override
    public List<IUpgradeItem.UpgradeConflictDefinition> getUpgradeConflicts() {
        return List.of();
    }

    /**
     * 精妙存储的包装器上限（含其自己的堆叠升级）再乘以本模组堆叠升级的倍率。
     * 这样精妙钻石堆叠升级(1024) + 基础堆叠升级(×2) = 2048，而不是互相覆盖。
     */
    public static void applyCombinedLimit(net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper wrapper) {
        if (wrapper == null || wrapper.getInventoryHandler() == null) {
            return;
        }
        int ssLimit = net.p3pp3rf1y.sophisticatedcore.upgrades.stack.StackUpgradeItem
                .getInventorySlotLimit(wrapper);
        int multiplier = CrateStackUpgrades.computeMultiplier(wrapper.getUpgradeHandler());
        wrapper.getInventoryHandler().setBaseSlotLimit(ssLimit * multiplier);
    }

    /** 取下前检查：物品堆叠数超过取下后的上限时不允许移除。 */
    @Override
    public net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeSlotChangeResult canRemoveUpgradeFrom(
            net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper wrapper, boolean simulate,
            net.minecraft.world.entity.player.Player player) {
        int remaining = CrateStackUpgrades.computeMultiplierAfterRemoval(wrapper.getUpgradeHandler(), this.multiplier);
        int ssLimit = net.p3pp3rf1y.sophisticatedcore.upgrades.stack.StackUpgradeItem
                .getInventorySlotLimit(wrapper);
        int newLimit = ssLimit * remaining;
        java.util.Set<Integer> errorSlots = new java.util.HashSet<>();
        var inventory = wrapper.getInventoryHandler();
        for (int i = 0; i < inventory.getSlots(); i++) {
            if (inventory.getStackInSlot(i).getCount() > newLimit) {
                errorSlots.add(i);
            }
        }
        if (!errorSlots.isEmpty()) {
            return net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeSlotChangeResult.fail(
                    net.minecraft.network.chat.Component.translatable(
                            "gui.tinkers_rainbow.stack_upgrade.too_many_items", newLimit),
                    java.util.Set.of(), errorSlots, java.util.Set.of());
        }
        return net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeSlotChangeResult.success();
    }

    /** 精妙存储升级包装器，只保存开关状态。 */
    public static class Wrapper implements IUpgradeWrapper {

        private final net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper storageWrapper;
        private final ItemStack upgradeStack;
        private final Consumer<ItemStack> upgradeStackChangedListener;
        private boolean enabled = true;

        public Wrapper(net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper storageWrapper,
                       ItemStack upgradeStack, Consumer<ItemStack> upgradeStackChangedListener) {
            this.storageWrapper = storageWrapper;
            this.upgradeStack = upgradeStack;
            this.upgradeStackChangedListener = upgradeStackChangedListener;
        }

        @Override
        public boolean isEnabled() {
            return this.enabled;
        }

        @Override
        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        @Override
        public boolean canBeDisabled() {
            return false;
        }

        @Override
        public ItemStack getUpgradeStack() {
            return this.upgradeStack;
        }

        @Override
        public void onBeforeRemoved() {
            CrateStackUpgradeItem.applyCombinedLimit(this.storageWrapper);
        }

        @Override
        public void onAdded() {
            CrateStackUpgradeItem.applyCombinedLimit(this.storageWrapper);
        }
    }
}
