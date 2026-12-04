package org.moliyy.tinkers_rainbow.charm;

import java.util.List;
import net.minecraft.network.chat.Component;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import slimeknights.mantle.data.loadable.primitive.FloatLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.materials.stats.IMaterialStats;
import slimeknights.tconstruct.library.materials.stats.MaterialStatType;
import slimeknights.tconstruct.library.materials.stats.MaterialStatsId;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

/**
 * 百锻护符链：把护符挂在护符栏上的链子，按百分比放大护符的耐久度（0.2 = +20%）。
 * 与匠魂手柄的作用类似，材料决定护符的耐久上限。
 */
public record CharmChainStats(float durability) implements IMaterialStats {
    public static final MaterialStatsId ID = new MaterialStatsId(TinkersRainbow.MODID, "charm_chain");
    /** 材料没有定义该项属性时使用的默认值 */
    public static final CharmChainStats DEFAULT = new CharmChainStats(0.15f);
    public static final MaterialStatType<CharmChainStats> TYPE = new MaterialStatType<>(ID, DEFAULT, RecordLoadable.create(
            FloatLoadable.FROM_ZERO.requiredField("durability", CharmChainStats::durability),
            CharmChainStats::new));

    @Override
    public MaterialStatType<?> getType() {
        return TYPE;
    }

    @Override
    public List<Component> getLocalizedInfo() {
        return List.of(slimeknights.tconstruct.tools.stats.HandleMaterialStats.formatDurability(durability));
    }

    @Override
    public List<Component> getLocalizedDescriptions() {
        return List.of(ToolStats.DURABILITY.getDescription());
    }

    @Override
    public void apply(ModifierStatsBuilder builder, float scale) {
        ToolStats.DURABILITY.percent(builder, durability * scale);
    }
}
