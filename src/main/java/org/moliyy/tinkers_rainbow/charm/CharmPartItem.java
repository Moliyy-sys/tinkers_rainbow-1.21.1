package org.moliyy.tinkers_rainbow.charm;

import net.minecraft.world.item.Item;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.stats.MaterialStatsId;
import slimeknights.tconstruct.library.tools.part.ToolPartItem;

/**
 * 百锻护符的部件。
 * <p>
 * 匠魂默认只允许「拥有该部件材料属性」的材料制作部件（{@code IToolPart.canUseMaterial}），
 * 这样会把绝大多数材料挡在护符之外。护符部件放开这个限制：任何匠魂材料都能做出宝石或链子，
 * 没有定义 {@code charm_gem} / {@code charm_chain} 属性的材料使用默认属性，
 * 因此所有材料都能正常组装百锻护符，材料特性（default 词条）也照常生效。
 */
public class CharmPartItem extends ToolPartItem {
    public CharmPartItem(Item.Properties properties, MaterialStatsId statType) {
        super(properties, statType);
    }

    /** 任何材料都可以用来制作护符部件。 */
    @Override
    public boolean canUseMaterial(MaterialId material) {
        return true;
    }
}
