package org.moliyy.tinkers_rainbow.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;

import org.moliyy.tinkers_rainbow.TinkersRainbow;


public final class FunnelEntities {

    public static final DeferredHolder<EntityType<?>, EntityType<FunnelEntity>> FUNNEL =
            RainbowEntityTypes.ENTITY_TYPES.register("funnel", () -> EntityType.Builder
                    .of(FunnelEntity::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build(TinkersRainbow.MODID + ":funnel"));

    private FunnelEntities() {
    }

    public static void init() {
    }
}
