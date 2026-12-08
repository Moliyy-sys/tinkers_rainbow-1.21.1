package org.moliyy.tinkers_rainbow.vending;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * 售卖机交易表的管理命令（需要 OP，权限等级 2）。
 * <pre>
 * /tinkers_rainbow vending list
 * /tinkers_rainbow vending add-buy &lt;物品id&gt; &lt;价格&gt;
 * /tinkers_rainbow vending add-sell &lt;物品id或#标签&gt; &lt;价格&gt;
 * /tinkers_rainbow vending remove-buy &lt;物品id&gt;
 * /tinkers_rainbow vending remove-sell &lt;物品id或#标签&gt;
 * /tinkers_rainbow vending reset
 * </pre>
 */
public final class VendingCommands {
    private VendingCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("tinkers_rainbow")
                .then(Commands.literal("vending")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("list").executes(context -> {
                            CommandSourceStack source = context.getSource();
                            VendingShopData data = VendingShopData.get(source.getServer()).ensureInitialized(
                                    source.getServer());
                            source.sendSuccess(() -> Component.literal("买入商品："), false);
                            for (int i = 0; i < data.buyEntries().size(); i++) {
                                int index = i;
                                source.sendSuccess(() -> Component.literal("  " + data.buyEntries().get(index)
                                        + " = " + data.buyPrices().get(index) + " 信用点"), false);
                            }
                            source.sendSuccess(() -> Component.literal("收购规则："), false);
                            for (int i = 0; i < data.sellEntries().size(); i++) {
                                int index = i;
                                source.sendSuccess(() -> Component.literal("  "
                                        + (data.sellIsTag().get(index) ? "#" : "") + data.sellEntries().get(index)
                                        + " = " + data.sellPrices().get(index) + " 信用点/个"), false);
                            }
                            return 1;
                        }))
                        .then(Commands.literal("add-buy")
                                .then(Commands.argument("item", StringArgumentType.string())
                                        .then(Commands.argument("price", IntegerArgumentType.integer(1))
                                                .executes(context -> {
                                                    String item = StringArgumentType.getString(context, "item");
                                                    int price = IntegerArgumentType.getInteger(context, "price");
                                                    VendingShopData data = VendingShopData.get(
                                                            context.getSource().getServer());
                                                    data.addBuy(item, price);
                                                    context.getSource().sendSuccess(() -> Component.literal(
                                                            "已添加买入商品 " + item + "，价格 " + price), true);
                                                    return 1;
                                                }))))
                        .then(Commands.literal("add-sell")
                                .then(Commands.argument("entry", StringArgumentType.string())
                                        .then(Commands.argument("price", IntegerArgumentType.integer(1))
                                                .executes(context -> {
                                                    String entry = StringArgumentType.getString(context, "entry");
                                                    int price = IntegerArgumentType.getInteger(context, "price");
                                                    boolean tag = entry.startsWith("#");
                                                    String value = tag ? entry.substring(1) : entry;
                                                    VendingShopData data = VendingShopData.get(
                                                            context.getSource().getServer());
                                                    data.addSell(value, price, tag);
                                                    context.getSource().sendSuccess(() -> Component.literal(
                                                            "已添加收购规则 " + entry + "，单价 " + price), true);
                                                    return 1;
                                                }))))
                        .then(Commands.literal("remove-buy")
                                .then(Commands.argument("item", StringArgumentType.string())
                                        .executes(context -> {
                                            String item = StringArgumentType.getString(context, "item");
                                            boolean removed = VendingShopData.get(context.getSource().getServer())
                                                    .removeBuy(item);
                                            context.getSource().sendSuccess(() -> Component.literal(
                                                    removed ? "已删除 " + item : "没有这个买入商品"), false);
                                            return removed ? 1 : 0;
                                        })))
                        .then(Commands.literal("remove-sell")
                                .then(Commands.argument("entry", StringArgumentType.string())
                                        .executes(context -> {
                                            String entry = StringArgumentType.getString(context, "entry");
                                            String value = entry.startsWith("#") ? entry.substring(1) : entry;
                                            boolean removed = VendingShopData.get(context.getSource().getServer())
                                                    .removeSell(value);
                                            context.getSource().sendSuccess(() -> Component.literal(
                                                    removed ? "已删除 " + entry : "没有这个收购规则"), false);
                                            return removed ? 1 : 0;
                                        })))
                        .then(Commands.literal("reset").executes(context -> {
                            VendingShopData data = VendingShopData.get(context.getSource().getServer());
                            data.fillFrom(VendingShopLoader.shop());
                            context.getSource().sendSuccess(() -> Component.literal(
                                    "已重置为 datapack 默认交易表"), true);
                            return 1;
                        }))));
    }
}
