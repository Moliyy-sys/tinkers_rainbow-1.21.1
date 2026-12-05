package org.moliyy.tinkers_rainbow.flux;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.moliyy.tinkers_rainbow.charm.CuriosCompat;


public final class CapacitorChargeHandler {
    /** 处理间隔（tick） */
    private static final int INTERVAL_TICKS = 10;
    /** 每次处理从绑定方块最多取多少 RF */
    private static final int PULL_PER_CYCLE = 50_000;
    /** 每次处理每个物品最多充多少 RF */
    private static final int PUSH_PER_ITEM = 5_000;
    /** 每次处理单枚电容最多放出多少 RF */
    private static final int PUSH_PER_CYCLE = 50_000;

    private CapacitorChargeHandler() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(CapacitorChargeHandler::onPlayerTick);
    }


    private record Entry(ItemStack stack, @Nullable Runnable sync) {
        private void writeBack() {
            if (sync != null) {
                sync.run();
            }
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % INTERVAL_TICKS != 0) {
            return;
        }
        List<Entry> entries = gatherStacks(player);
        List<Entry> capacitors = new ArrayList<>();
        for (Entry entry : entries) {
            if (BlueSteelCapacitorItem.isCapacitor(entry.stack())) {
                capacitors.add(entry);
            }
        }
        if (capacitors.isEmpty()) {
            return;
        }
        for (Entry capacitor : capacitors) {
            pullFromBinding(player, capacitor);
        }
        for (Entry capacitor : capacitors) {
            pushToOtherItems(capacitor, entries);
        }
    }

    /** 玩家身上所有可能带 RF 的物品：背包、盔甲、副手、饰品栏。 */
    private static List<Entry> gatherStacks(ServerPlayer player) {
        List<Entry> entries = new ArrayList<>();
        Inventory inventory = player.getInventory();
        for (ItemStack stack : inventory.items) {
            if (!stack.isEmpty()) {
                entries.add(new Entry(stack, null));
            }
        }
        for (ItemStack stack : inventory.armor) {
            if (!stack.isEmpty()) {
                entries.add(new Entry(stack, null));
            }
        }
        for (ItemStack stack : inventory.offhand) {
            if (!stack.isEmpty()) {
                entries.add(new Entry(stack, null));
            }
        }

        for (CuriosCompat.CurioSlot slot : CuriosCompat.getEquippedSlots(player)) {
            entries.add(new Entry(slot.stack(), slot::sync));
        }
        return entries;
    }

    /** 终极电容：从绑定的方块远程抽电，并确保区块保持加载。 */
    private static void pullFromBinding(ServerPlayer player, Entry capacitor) {
        if (!(capacitor.stack().getItem() instanceof BlueSteelCapacitorItem item) || !item.canBind()) {
            return;
        }
        CapacitorBinding.Bound bound = CapacitorBinding.get(capacitor.stack());
        if (bound == null) {
            return;
        }
        ServerLevel target = player.server.getLevel(bound.dimension());
        if (target == null) {
            return;
        }

        FluxChunks.keepLoaded(target, player.getUUID(), bound.pos());
        IEnergyStorage sink = capacitor.stack().getCapability(Capabilities.EnergyStorage.ITEM);
        if (sink == null) {
            return;
        }
        int want = Math.min(PULL_PER_CYCLE, sink.getMaxEnergyStored() - sink.getEnergyStored());
        if (want <= 0) {
            return;
        }
        // 逐个能力实例尝试：不看 canExtract、不依赖 simulate，
        // 只要 extractEnergy 真给出电量就说明可以取（Mekanism 等模组的处理器不一定如实报告）。
        for (IEnergyStorage source : FluxEnergy.findBlockEnergies(target, bound.pos())) {
            int drained = source.extractEnergy(want, false);
            if (drained <= 0) {
                continue;
            }
            int accepted = sink.receiveEnergy(drained, false);
            if (accepted < drained) {
                source.receiveEnergy(drained - accepted, false);
            }
            if (accepted > 0) {
                capacitor.writeBack();
                return;
            }
        }
    }

    /** 把电容里的电充给玩家身上其它带 RF 的物品。 */
    private static void pushToOtherItems(Entry capacitor, List<Entry> entries) {
        IEnergyStorage source = capacitor.stack().getCapability(Capabilities.EnergyStorage.ITEM);
        if (source == null || source.getEnergyStored() <= 0) {
            return;
        }
        int budget = PUSH_PER_CYCLE;
        boolean changedSource = false;
        for (Entry entry : entries) {
            if (budget <= 0) {
                break;
            }
            ItemStack target = entry.stack();
            if (target == capacitor.stack() || BlueSteelCapacitorItem.isCapacitor(target)) {
                continue;
            }
            IEnergyStorage sink = target.getCapability(Capabilities.EnergyStorage.ITEM);
            if (sink == null) {
                continue;
            }
            int need = sink.getMaxEnergyStored() - sink.getEnergyStored();
            if (need <= 0) {
                continue;
            }
            int give = Math.min(Math.min(need, PUSH_PER_ITEM), budget);
            int extracted = source.extractEnergy(give, true);
            if (extracted <= 0) {
                continue;
            }
            int accepted = sink.receiveEnergy(extracted, false);
            if (accepted > 0) {
                source.extractEnergy(accepted, false);
                changedSource = true;
                budget -= accepted;
                entry.writeBack();
            }
        }
        if (changedSource) {
            capacitor.writeBack();
        }
    }
}
