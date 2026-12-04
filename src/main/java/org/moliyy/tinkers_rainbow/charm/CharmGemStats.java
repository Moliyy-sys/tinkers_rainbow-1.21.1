package org.moliyy.tinkers_rainbow.charm;

import java.util.List;
import net.minecraft.network.chat.Component;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import slimeknights.mantle.data.loadable.primitive.IntLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.materials.stats.IRepairableMaterialStats;
import slimeknights.tconstruct.library.materials.stats.MaterialStatType;
import slimeknights.tconstruct.library.materials.stats.MaterialStatsId;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

/**
 * 百锻宝石：百锻护符的核心，决定护符的基础耐久度。
 * 宝石是护符唯一可修复的部件，损坏后用同种材料修复。
 */
public record CharmGemStats(int durability) implements IRepairableMaterialStats {
    public static final MaterialStatsId ID = new MaterialStatsId(TinkersRainbow.MODID, "charm_gem");
    /** 材料没有定义该项属性时使用的默认值，保证任何材料都能做出可用的护符 */
    public static final CharmGemStats DEFAULT = new CharmGemStats(400);
    public static final MaterialStatType<CharmGemStats> TYPE = new MaterialStatType<>(ID, DEFAULT, RecordLoadable.create(
            IntLoadable.FROM_ONE.requiredField("durability", CharmGemStats::durability),
            CharmGemStats::new));

    @Override
    public MaterialStatType<?> getType() {
        return TYPE;
    }

    @Override
    public List<Component> getLocalizedInfo() {
        return List.of(ToolStats.DURABILITY.formatValue((float) durability));
    }

    @Override
    public List<Component> getLocalizedDescriptions() {
        return List.of(ToolStats.DURABILITY.getDescription());
    }

    @Override
    public void apply(ModifierStatsBuilder builder, float scale) {
        ToolStats.DURABILITY.update(builder, durability * scale);
    }
}
