package org.moliyy.tinkers_rainbow.charm;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;
import slimeknights.tconstruct.library.tools.item.ModifiableItem;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/**
 * 百锻护符：放在 Curios 的护符（charm）栏位中生效的匠魂工具。
 * <p>
 * 护符本身不是武器也不是盔甲，它把自己的词条转嫁给佩戴者：
 * 武器词条（锋利、抢夺等）加成主手的匠魂工具，盔甲词条（保护等）减少受到的伤害，
 * 挖掘类词条（高级时运等）在主手使用匠魂工具挖掘时触发。
 * 耐久度为 0 时与盔甲一样不再生效任何词条。
 * <p>
 * Curios 是软依赖：模组不直接引用 Curios 类型，佩戴功能由 {@link CuriosCompat} 反射注册。
 */
public class HundredForgedCharmItem extends ModifiableItem {
    public HundredForgedCharmItem(Item.Properties properties, ToolDefinition definition) {
        super(properties, definition);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("item.tinkers_rainbow.hundred_forged_charm.description")
                .withStyle(ChatFormatting.GRAY));
        // 佩戴栏位由 Curios 自己的 tooltip 提示，这里只在没装 Curios 时说明
        if (!CuriosCompat.isLoaded()) {
            tooltip.add(Component.translatable("item.tinkers_rainbow.hundred_forged_charm.no_curios")
                    .withStyle(ChatFormatting.RED));
        }
        // 部分材料词条在护符上被禁用（防止破坏平衡/崩溃）
        tooltip.add(Component.translatable("item.tinkers_rainbow.hundred_forged_charm.filtered_traits",
                CharmTraitFilter.blockedCount()).withStyle(ChatFormatting.DARK_GRAY));
        if (ToolStack.isInitialized(stack) && !CharmEffects.isActive(ToolStack.from(stack))) {
            tooltip.add(Component.translatable("item.tinkers_rainbow.hundred_forged_charm.broken")
                    .withStyle(ChatFormatting.RED));
        }
    }
}
