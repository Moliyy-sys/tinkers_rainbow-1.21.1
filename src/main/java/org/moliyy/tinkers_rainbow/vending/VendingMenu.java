package org.moliyy.tinkers_rainbow.vending;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.moliyy.tinkers_rainbow.blocks.RainbowBlocks;

public class VendingMenu extends AbstractContainerMenu {
    private final BlockPos pos;

    public VendingMenu(int id, Inventory playerInventory, BlockPos pos) {
        super(VendingRegistry.VENDING_MENU.get(), id);
        this.pos = pos;

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(playerInventory, column + row * 9 + 9, 8 + column * 18, 143 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            this.addSlot(new Slot(playerInventory, column, 8 + column * 18, 200));
        }
    }

    public static VendingMenu fromNetwork(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        return new VendingMenu(id, inventory, buffer.readBlockPos());
    }

    public BlockPos pos() {
        return pos;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockState(pos).getBlock() == RainbowBlocks.SNACK_VENDING_MACHINE.get()
                && player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public void buy(ServerPlayer player, int index) {
        var shop = VendingShopData.get(player.getServer()).toShop();
        if (index < 0 || index >= shop.buyOffers().size()) {
            return;
        }
        VendingShop.BuyOffer offer = shop.buyOffers().get(index);
        int price = offer.price();
        int credits = countCredits(player);
        if (credits < price) {
            player.displayClientMessage(Component.translatable(
                    "message.tinkers_rainbow.vending.no_credits", price, credits), true);
            return;
        }
        ItemStack result = offer.result().copy();
        if (!player.getInventory().add(result)) {
            player.drop(result, false);
        }
        consumeCredits(player, price);
        player.displayClientMessage(Component.translatable(
                "message.tinkers_rainbow.vending.bought", offer.result().getHoverName(), price), true);
        this.broadcastChanges();
    }



    public void sellOne(ServerPlayer player, int ruleIndex) {
        var shop = VendingShopData.get(player.getServer()).toShop();
        if (ruleIndex < 0 || ruleIndex >= shop.sellRules().size()) {
            return;
        }
        VendingShop.SellRule rule = shop.sellRules().get(ruleIndex);
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty() || !rule.ingredient().test(stack)) {
                continue;
            }
            stack.shrink(1);
            int price = rule.price();
            int remaining = price;
            while (remaining > 0) {
                int size = Math.min(64, remaining);
                ItemStack credits = new ItemStack(org.moliyy.tinkers_rainbow.items.RainbowItems.CREDIT.get(), size);
                if (!player.getInventory().add(credits)) {
                    player.drop(credits, false);
                }
                remaining -= size;
            }
            player.displayClientMessage(Component.translatable(
                    "message.tinkers_rainbow.vending.sold", price), true);
            this.broadcastChanges();
            return;
        }
        player.displayClientMessage(Component.translatable(
                "message.tinkers_rainbow.vending.nothing_to_sell"), true);
    }

    public void sell(ServerPlayer player) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            int price = VendingShopData.get(player.getServer()).toShop().sellPrice(stack);
            if (price <= 0) {
                continue;
            }
            total += price * stack.getCount();
            stack.setCount(0);
        }
        if (total <= 0) {
            player.displayClientMessage(Component.translatable(
                    "message.tinkers_rainbow.vending.nothing_to_sell"), true);
            return;
        }
        int remaining = total;
        while (remaining > 0) {
            int stackSize = Math.min(64, remaining);
            ItemStack credits = new ItemStack(org.moliyy.tinkers_rainbow.items.RainbowItems.CREDIT.get(), stackSize);
            if (!player.getInventory().add(credits)) {
                player.drop(credits, false);
            }
            remaining -= stackSize;
        }
        player.displayClientMessage(Component.translatable(
                "message.tinkers_rainbow.vending.sold", total), true);
        this.broadcastChanges();
    }

    public static int countCredits(Player player) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(org.moliyy.tinkers_rainbow.items.RainbowItems.CREDIT.get())) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void consumeCredits(Player player, int amount) {
        int left = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(org.moliyy.tinkers_rainbow.items.RainbowItems.CREDIT.get())) {
                int take = Math.min(left, stack.getCount());
                stack.shrink(take);
                left -= take;
            }
        }
    }
}
