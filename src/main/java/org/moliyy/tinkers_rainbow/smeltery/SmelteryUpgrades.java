package org.moliyy.tinkers_rainbow.smeltery;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.moliyy.tinkers_rainbow.TinkersRainbow;

/** 冶炼炉扩展升级的 attachment 注册与访问。 */
public final class SmelteryUpgrades {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, TinkersRainbow.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SmelteryUpgradeData>> DATA =
            ATTACHMENTS.register("smeltery_upgrades",
                    () -> AttachmentType.serializable(SmelteryUpgradeData::new).build());

    private SmelteryUpgrades() {
    }

    public static SmelteryUpgradeData get(BlockEntity blockEntity) {
        return blockEntity.getData(DATA.get());
    }

    /** 方块实体的速度倍率（没有升级返回 1）。 */
    public static int multiplier(BlockEntity blockEntity) {
        if (blockEntity == null || blockEntity.isRemoved()) {
            return 1;
        }
        try {
            return get(blockEntity).speedMultiplier();
        } catch (Throwable ignored) {
            return 1;
        }
    }
}
