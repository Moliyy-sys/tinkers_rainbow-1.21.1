package org.moliyy.tinkers_rainbow.charm;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;
import slimeknights.tconstruct.library.tools.part.PartCastItem;
import slimeknights.tconstruct.library.tools.part.ToolPartItem;

/**
 * 百锻护符的物品注册：护符本体与它的两个部件（百锻宝石、百锻护符链），
 * 外加部件对应的金质 / 沙子 / 红沙铸模，和匠魂原版部件一样可以浇铸。
 */
public final class CharmRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TinkersRainbow.MODID);

    /** 工具定义：数据文件在 data/tinkers_rainbow/tinkering/tool_definitions/hundred_forged_charm.json */
    public static final ToolDefinition CHARM_DEFINITION = ToolDefinition.create(id("hundred_forged_charm"));

    /** 百锻宝石：护符的核心，提供基础耐久。任何匠魂材料都能制作（见 {@link CharmPartItem}） */
    public static final DeferredItem<CharmPartItem> HUNDRED_FORGED_GEM = ITEMS.register("hundred_forged_gem",
            () -> new CharmPartItem(new Item.Properties(), CharmGemStats.ID));
    /** 百锻护符链：挂在护符栏上的链子，按百分比提高护符耐久 */
    public static final DeferredItem<CharmPartItem> HUNDRED_FORGED_CHAIN = ITEMS.register("hundred_forged_chain",
            () -> new CharmPartItem(new Item.Properties(), CharmChainStats.ID));

    /** durability(0) 让物品可损坏，和匠魂的发射器一样由 ToolStack 管理耐久 */
    public static final DeferredItem<HundredForgedCharmItem> HUNDRED_FORGED_CHARM = ITEMS.register("hundred_forged_charm",
            () -> new HundredForgedCharmItem(new Item.Properties().stacksTo(1).durability(0), CHARM_DEFINITION));

    public static final List<DeferredItem<PartCastItem>> GEM_CASTS = casts(HUNDRED_FORGED_GEM);
    public static final List<DeferredItem<PartCastItem>> CHAIN_CASTS = casts(HUNDRED_FORGED_CHAIN);

    private CharmRegistry() {
    }

    private static List<DeferredItem<PartCastItem>> casts(DeferredItem<CharmPartItem> part) {
        String name = part.getId().getPath();
        return Stream.of("_cast", "_sand_cast", "_red_sand_cast")
                .map(suffix -> ITEMS.register(name + suffix, () -> new PartCastItem(new Item.Properties(), part)))
                .toList();
    }

    public static void init(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        modEventBus.addListener(CharmRegistry::commonSetup);
        CharmEvents.register();
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // 材料属性必须在数据包加载前注册
            MaterialRegistry.getInstance().registerStatType(CharmGemStats.TYPE);
            MaterialRegistry.getInstance().registerStatType(CharmChainStats.TYPE);
            // Curios 是软依赖：装了才把护符注册成饰品，没装时护符仍可制造、只是戴不上
            CuriosCompat.register(HUNDRED_FORGED_CHARM.get(), CuriosCompat.CHARM_SLOT);
        });
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, path);
    }
}
