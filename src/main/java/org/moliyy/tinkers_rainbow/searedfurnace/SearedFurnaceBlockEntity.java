package org.moliyy.tinkers_rainbow.searedfurnace;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.moliyy.tinkers_rainbow.smeltery.SmelteryUpgrades;

/**
 * 焦黑熔炉：3×3 ~ 11×11、高 ≥3 的焦黑多方块。
 * <p>
 * 槽位 = 9 + 内部空间 × 3，每格最多 16 个物品；燃料来自结构内的焦黑储罐（排空岩浆等流体换算成燃烧时间）。
 * 烧炼速度 ∝ 燃料温度，且与槽内物品数量成反比；没有时运/双倍矿物效果。
 */
public class SearedFurnaceBlockEntity extends BlockEntity implements MenuProvider {
    public static final int BASE_SLOTS = 9;
    public static final int SLOTS_PER_INNER = 3;
    public static final int MAX_SLOT_SIZE = 16;
    public static final int MAX_SIZE = 11;
    public static final int MIN_SIZE = 3;
    public static final int MIN_HEIGHT = 3;
    public static final int MAX_HEIGHT = 21;

    public static final int DATA_BURN = 0;
    public static final int DATA_BURN_TOTAL = 1;
    public static final int DATA_TEMPERATURE = 2;
    public static final int DATA_SLOTS = 3;
    public static final int DATA_PAGE = 4;
    public static final int DATA_PROGRESS = 5;
    public static final int VISIBLE_PROGRESS = 18;
    public static final int DATA_COUNT = DATA_PROGRESS + VISIBLE_PROGRESS;

    private static final String TAG_ITEMS = "Items";
    private static final String TAG_PROGRESS = "Progress";
    private static final String TAG_BURN = "Burn";
    private static final String TAG_BURN_TOTAL = "BurnTotal";
    private static final String TAG_TEMPERATURE = "Temperature";

    private ItemStackHandler items = new ItemStackHandler(BASE_SLOTS) {
        @Override
        public int getSlotLimit(int slot) {
            return MAX_SLOT_SIZE;
        }

        @Override
        protected void onContentsChanged(int slot) {
            SearedFurnaceBlockEntity.this.setChanged();
        }
    };
    /** 单独的燃料槽（原版 1.21 没有独立的焦黑储罐方块，改用普通燃料更实际） */
    private final ItemStackHandler fuelSlot = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            SearedFurnaceBlockEntity.this.setChanged();
        }
    };
    private final int[] progress = new int[512];
    private int burnTime;
    private int burnTotal;
    private int temperature;

    private boolean formed;
    private int innerSpaces;
    private final List<BlockPos> tanks = new ArrayList<>();
    private final int[] synced = new int[DATA_COUNT];
    private int page;
    private List<BlockPos> frame = List.of();

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (level != null && level.isClientSide) {
                return index >= 0 && index < DATA_COUNT ? synced[index] : 0;
            }
            if (index >= DATA_PROGRESS) {
                int slot = page * 3 + (index - DATA_PROGRESS);
                if (slot < 0 || slot >= items.getSlots()) {
                    return 0;
                }
                return progressPermille(slot);
            }
            return switch (index) {
                case DATA_BURN -> burnTime;
                case DATA_BURN_TOTAL -> Math.max(1, burnTotal);
                case DATA_TEMPERATURE -> temperature;
                case DATA_SLOTS -> items.getSlots();
                case DATA_PAGE -> page;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index >= 0 && index < DATA_COUNT) {
                synced[index] = value;
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public SearedFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(SearedFurnaceRegistry.SEARED_FURNACE_BLOCK_ENTITY.get(), pos, state);
    }

    // ------------------------------------------------------------------
    // 多方块检测
    // ------------------------------------------------------------------

    public boolean isFormed() {
        return formed;
    }

    public int getInnerSpaces() {
        return innerSpaces;
    }

    private static boolean isSeared(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id != null && "tconstruct".equals(id.getNamespace()) && id.getPath().contains("seared");
    }

    private static boolean isTank(ResourceLocation id) {
        if (id == null) {
            return false;
        }
        // 本模组自带的焦黑燃料罐
        if ("tinkers_rainbow".equals(id.getNamespace()) && id.getPath().contains("seared_fuel_tank")) {
            return true;
        }
        return "tconstruct".equals(id.getNamespace())
                && (id.getPath().contains("seared_tank") || id.getPath().contains("seared_fluid"));
    }

    /**
     * 多方块检测：从控制器出发，找它相邻的空气口袋（内部），
     * 用口袋的包围盒反推整个立方体，再校验外壳必须是焦黑方块/焦黑储罐。
     * 这样控制器放在墙/地板的任意位置都能识别（1.12 的检测也是允许任意位置的）。
     */
    private void detectStructure() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean wasFormed = formed;
        formed = false;
        innerSpaces = 0;
        tanks.clear();
        frame = List.of();

        // 1) 找到与控制器相邻的内部空气口袋
        List<BlockPos> pocket = findInteriorPocket(serverLevel);
        if (pocket.isEmpty()) {
            shrinkToBase();
            return;
        }

        // 2) 口袋必须是完整长方体
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : pocket) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }
        int sizeX = maxX - minX + 1;
        int sizeZ = maxZ - minZ + 1;
        int innerHeight = maxY - minY + 1;
        if (sizeX != sizeZ || sizeX < 1 || sizeX > MAX_SIZE - 2 || innerHeight < 1
                || innerHeight > MAX_HEIGHT - 2) {
            shrinkToBase();
            return;
        }
        if (pocket.size() != sizeX * sizeZ * innerHeight) {
            // 口袋不是实心长方体
            shrinkToBase();
            return;
        }

        // 3) 校验外壳：整个立方体外壳必须是焦黑方块或焦黑储罐
        BlockPos boxMin = new BlockPos(minX - 1, minY - 1, minZ - 1);
        BlockPos boxMax = new BlockPos(maxX + 1, maxY + 1, maxZ + 1);
        List<BlockPos> shell = new ArrayList<>();
        for (int x = boxMin.getX(); x <= boxMax.getX(); x++) {
            for (int y = boxMin.getY(); y <= boxMax.getY(); y++) {
                for (int z = boxMin.getZ(); z <= boxMax.getZ(); z++) {
                    boolean isShell = x == boxMin.getX() || x == boxMax.getX()
                            || y == boxMin.getY() || y == boxMax.getY()
                            || z == boxMin.getZ() || z == boxMax.getZ();
                    if (!isShell) {
                        continue;
                    }
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = serverLevel.getBlockState(pos);
                    ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                    if (pos.equals(worldPosition)) {
                        shell.add(pos);
                        continue;
                    }
                    if (isTank(id)) {
                        tanks.add(pos);
                        shell.add(pos);
                        continue;
                    }
                    // 高速冷却器 / 焦黑接口等本模组输出方块允许嵌在框架里
                    if (serverLevel.getBlockEntity(pos)
                            instanceof org.moliyy.tinkers_rainbow.smeltery.AbstractSearedOutputBlockEntity
                            || serverLevel.getBlockEntity(pos) instanceof SearedFurnaceInputBlockEntity) {
                        shell.add(pos);
                        continue;
                    }
                    if (!isSeared(state)) {
                        shrinkToBase();
                        return;
                    }
                    shell.add(pos);
                }
            }
        }

        // 4) 控制器必须在外壳上
        if (!shell.contains(worldPosition)) {
            shrinkToBase();
            return;
        }

        formed = true;
        frame = shell;
        innerSpaces = pocket.size();
        int wanted = Math.min(512, BASE_SLOTS + innerSpaces * SLOTS_PER_INNER);
        if (items.getSlots() != wanted) {
            items.setSize(wanted);
            setChanged();
        }
        if (!wasFormed) {
            // 刚成型：把方块状态切成 active，并给客户端同步
            if (!getBlockState().getValue(SearedFurnaceBlock.ACTIVE)) {
                level.setBlockAndUpdate(worldPosition,
                        getBlockState().setValue(SearedFurnaceBlock.ACTIVE, Boolean.TRUE));
            }
        }
    }

    private void shrinkToBase() {
        if (items.getSlots() > BASE_SLOTS) {
            items.setSize(BASE_SLOTS);
        }
    }

    /** 在控制器相邻的空气格上做一次有界洪泛，返回最大的内部空气口袋。 */
    private List<BlockPos> findInteriorPocket(ServerLevel level) {
        List<BlockPos> best = List.of();
        for (Direction direction : Direction.values()) {
            BlockPos start = worldPosition.relative(direction);
            if (!level.getBlockState(start).isAir()) {
                continue;
            }
            List<BlockPos> pocket = floodAir(level, start);
            if (pocket.size() > best.size()) {
                best = pocket;
            }
            if (best.size() > MAX_SIZE * MAX_SIZE * MAX_HEIGHT) {
                return List.of();
            }
        }
        return best;
    }

    private List<BlockPos> floodAir(ServerLevel level, BlockPos start) {
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        queue.add(start);
        seen.add(start);
        int limit = MAX_SIZE * MAX_SIZE * MAX_HEIGHT;
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            if (seen.size() > limit) {
                return List.of();
            }
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (seen.contains(next)) {
                    continue;
                }
                if (next.distManhattan(worldPosition) > MAX_SIZE + MAX_HEIGHT + 2) {
                    continue;
                }
                if (!level.getBlockState(next).isAir()) {
                    continue;
                }
                // 内部空气不能超出最大立方体范围
                if (Math.abs(next.getX() - worldPosition.getX()) > MAX_SIZE
                        || Math.abs(next.getZ() - worldPosition.getZ()) > MAX_SIZE
                        || Math.abs(next.getY() - worldPosition.getY()) > MAX_HEIGHT) {
                    continue;
                }
                seen.add(next);
                queue.add(next);
            }
        }
        return new ArrayList<>(seen);
    }

    // ------------------------------------------------------------------
    // 燃料
    // ------------------------------------------------------------------

    /** 从结构内的储罐抽 1000mB 流体作为燃料，返回可燃烧 tick。 */
    private int consumeTankFuel() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return 0;
        }
        for (BlockPos tankPos : tanks) {
            BlockEntity blockEntity = serverLevel.getBlockEntity(tankPos);
            if (blockEntity == null) {
                continue;
            }
            IFluidHandler handler = serverLevel.getCapability(Capabilities.FluidHandler.BLOCK, tankPos, null);
            if (handler == null) {
                continue;
            }
            for (int tank = 0; tank < handler.getTanks(); tank++) {
                FluidStack stack = handler.getFluidInTank(tank);
                if (stack.isEmpty()) {
                    continue;
                }
                int temp = stack.getFluidType().getTemperature();
                if (temp < 300) {
                    continue;
                }
                FluidStack drained = handler.drain(1000, IFluidHandler.FluidAction.EXECUTE);
                if (drained.isEmpty()) {
                    continue;
                }
                temperature = temp;
                // 每 1000mB 提供 温度×3 tick（岩浆约 3900 tick），温度越高越耐用
                return Math.max(200, temp * 3);
            }
        }
        temperature = 0;
        return 0;
    }


    /** 该物品作为燃料能烧多少 tick（NeoForge 的 furnace_fuels 数据地图）。 */
    public static int burnTimeOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        var fuel = stack.getItemHolder().getData(
                net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps.FURNACE_FUELS);
        return fuel == null ? 0 : fuel.burnTime();
    }

    /** 从燃料槽烧一个原版燃料，返回可燃烧 tick。 */
    private int consumeItemFuel(ServerLevel serverLevel) {
        ItemStack stack = fuelSlot.getStackInSlot(0);
        if (stack.isEmpty()) {
            return 0;
        }
        int duration = burnTimeOf(stack);
        if (duration <= 0) {
            return 0;
        }
        ItemStack remainder = stack.getItem().getCraftingRemainingItem(stack);
        stack.shrink(1);
        if (stack.isEmpty() && !remainder.isEmpty()) {
            fuelSlot.setStackInSlot(0, remainder);
        }
        fuelSlot.setStackInSlot(0, stack);
        setChanged();
        temperature = 1200;
        return duration;
    }

    public ItemStackHandler fuelSlot() {
        return fuelSlot;
    }

    // ------------------------------------------------------------------
    // 每 tick
    // ------------------------------------------------------------------

    public void serverTick() {
        if (!(level instanceof ServerLevel serverLevel) || level.isClientSide) {
            return;
        }
        if (level.getGameTime() % 40L == 0L) {
            detectStructure();
            if (!formed && getBlockState().getValue(SearedFurnaceBlock.ACTIVE)) {
                level.setBlockAndUpdate(worldPosition, getBlockState().setValue(SearedFurnaceBlock.ACTIVE, Boolean.FALSE));
            }
        }
        if (!formed) {
            return;
        }
        // 没有可烧的物品时完全不消耗燃料（与原版熔炉不同）
        if (!hasSmeltableWork(serverLevel)) {
            if (getBlockState().getValue(SearedFurnaceBlock.ACTIVE)) {
                level.setBlockAndUpdate(worldPosition,
                        getBlockState().setValue(SearedFurnaceBlock.ACTIVE, Boolean.FALSE));
            }
            if (level.getGameTime() % 10L == 0L) {
                pushToOutputs(serverLevel);
            }
            setChanged();
            return;
        }
        if (burnTime <= 0) {
            burnTime = consumeTankFuel();
            if (burnTime <= 0) {
                burnTime = consumeItemFuel(serverLevel);
            }
            burnTotal = Math.max(1, burnTime);
        }
        boolean active = false;
        if (burnTime > 0) {
            active = smeltTick(serverLevel);
            if (active) {
                // 只有真正推进了烧炼才扣燃料
                burnTime--;
            }
        }
        if (active != getBlockState().getValue(SearedFurnaceBlock.ACTIVE)) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(SearedFurnaceBlock.ACTIVE, active));
        }
        if (level.getGameTime() % 10L == 0L) {
            pushToOutputs(serverLevel);
        }
        setChanged();
    }

    /**
     * 1.12.2 的烧炼逻辑：每格物品整格一起烧。
     * 需要的总热量 = 200 × 数量 / 4（食物 ×0.8），每 tick 升温 = 燃料温度系数 × 速度升级倍率。
     * 烧好后整个格子的物品变成产物（数量 = 产物数量 × 输入数量）。
     */

    /** 是否存在"能烧且还没烧完"的格子。 */
    private boolean hasSmeltableWork(ServerLevel serverLevel) {
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack input = items.getStackInSlot(slot);
            if (input.isEmpty()) {
                continue;
            }
            SingleRecipeInput query = new SingleRecipeInput(input);
            if (serverLevel.getRecipeManager()
                    .getRecipeFor(RecipeType.SMELTING, query, serverLevel).isPresent()) {
                return true;
            }
        }
        return false;
    }

    private boolean smeltTick(ServerLevel serverLevel) {
        boolean any = false;
        int temperatureFactor = Math.max(1, temperature / 1000);
        int speedMultiplier = Math.max(1, SmelteryUpgrades.multiplier(this));
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack input = items.getStackInSlot(slot);
            if (input.isEmpty()) {
                continue;
            }
            SingleRecipeInput query = new SingleRecipeInput(input);
            RecipeHolder<? extends AbstractCookingRecipe> holder =
                    serverLevel.getRecipeManager().getRecipeFor(RecipeType.SMELTING, query, serverLevel).orElse(null);
            if (holder == null) {
                progress[slot] = 0;
                continue;
            }
            ItemStack result = holder.value().getResultItem(serverLevel.registryAccess());
            if (result.isEmpty()) {
                progress[slot] = 0;
                continue;
            }
            int required = requiredHeat(holder.value(), input, result);
            progress[slot] += Math.max(1, temperatureFactor * speedMultiplier);
            any = true;
            if (progress[slot] >= required) {
                progress[slot] = 0;
                ItemStack output = result.copyWithCount(result.getCount() * input.getCount());
                items.setStackInSlot(slot, output);
                setChanged();
            }
        }
        return any;
    }

    /** 1.12 的 getHeatForStack：食物快一点。 */

    /**
     * 把烧好的产物主动推给结构内/相邻的高速冷却器、焦黑接口（它们都实现 OutputSink）。
     * 只推"不是可烧炼原料"的物品，避免把还没烧的原矿推走。
     */
    private void pushToOutputs(ServerLevel serverLevel) {
        java.util.List<org.moliyy.tinkers_rainbow.smeltery.OutputSink> sinks = new java.util.ArrayList<>();
        for (BlockPos pos : frame) {
            if (serverLevel.getBlockEntity(pos)
                    instanceof org.moliyy.tinkers_rainbow.smeltery.AbstractSearedOutputBlockEntity output) {
                var sink = output.outputSink();
                if (sink != null) {
                    sinks.add(sink);
                }
            }
        }
        for (Direction direction : Direction.values()) {
            BlockPos pos = worldPosition.relative(direction);
            if (serverLevel.getBlockEntity(pos)
                    instanceof org.moliyy.tinkers_rainbow.smeltery.AbstractSearedOutputBlockEntity output) {
                var sink = output.outputSink();
                if (sink != null && !sinks.contains(sink)) {
                    sinks.add(sink);
                }
            }
        }
        if (sinks.isEmpty()) {
            return;
        }
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            SingleRecipeInput query = new SingleRecipeInput(stack);
            if (serverLevel.getRecipeManager()
                    .getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, query, serverLevel)
                    .isPresent()) {
                continue;
            }
            for (org.moliyy.tinkers_rainbow.smeltery.OutputSink sink : sinks) {
                int accepted = sink.insertItem(stack.copy());
                if (accepted > 0) {
                    stack.shrink(accepted);
                    if (stack.isEmpty()) {
                        items.setStackInSlot(slot, ItemStack.EMPTY);
                    }
                    setChanged();
                    break;
                }
            }
        }
    }

    private static int requiredHeat(AbstractCookingRecipe recipe, ItemStack input, ItemStack result) {
        int base = Math.max(1, recipe.getCookingTime() > 0 ? recipe.getCookingTime() : 200);
        float heat = base * input.getCount() / 4f;
        if (result.has(net.minecraft.core.component.DataComponents.FOOD)) {
            heat *= 0.8f;
        }
        return Math.max(1, (int) heat);
    }

    /** 某格烧炼进度（0..1000），供容器数据同步给界面。 */
    public int progressPermille(int slot) {
        if (level == null || level.isClientSide) {
            return 0;
        }
        ItemStack input = items.getStackInSlot(slot);
        if (input.isEmpty()) {
            return 0;
        }
        SingleRecipeInput query = new SingleRecipeInput(input);
        var holder = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, query, level).orElse(null);
        if (holder == null) {
            return 0;
        }
        ItemStack result = holder.value().getResultItem(level.registryAccess());
        int required = requiredHeat(holder.value(), input, result);
        if (required <= 0) {
            return 0;
        }
        return Math.min(1000, progress[slot] * 1000 / required);
    }

    /** 某格的烧炼进度（0..1），供热力条显示。 */
    public float heatingProgress(int slot) {
        ItemStack input = items.getStackInSlot(slot);
        if (input.isEmpty() || level == null || level.isClientSide) {
            return 0f;
        }
        SingleRecipeInput query = new SingleRecipeInput(input);
        var holder = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, query, level).orElse(null);
        if (holder == null) {
            return 0f;
        }
        ItemStack result = holder.value().getResultItem(level.registryAccess());
        int required = requiredHeat(holder.value(), input, result);
        if (required <= 0) {
            return 0f;
        }
        return Math.min(1f, progress[slot] / (float) required);
    }

    private boolean canAccept(ItemStack result) {
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (stack.isEmpty() || (ItemStack.isSameItemSameComponents(stack, result)
                    && stack.getCount() + result.getCount() <= MAX_SLOT_SIZE)) {
                return true;
            }
        }
        return false;
    }

    private void addResult(ItemStack result) {
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, result)
                    && stack.getCount() + result.getCount() <= MAX_SLOT_SIZE) {
                stack.grow(result.getCount());
                return;
            }
        }
        for (int slot = 0; slot < items.getSlots(); slot++) {
            if (items.getStackInSlot(slot).isEmpty()) {
                items.setStackInSlot(slot, result.copy());
                return;
            }
        }
    }

    // ------------------------------------------------------------------
    // 数据 / 交互
    // ------------------------------------------------------------------

    public ItemStackHandler items() {
        return items;
    }

    public ContainerData data() {
        return data;
    }

    public int page() {
        return page;
    }

    public void setPage(int page) {
        this.page = Math.max(0, page);
    }

    public void openMenu(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, p) -> new SearedFurnaceMenu(id, inventory, this),
                Component.translatable("block.tinkers_rainbow.seared_furnace")), worldPosition);
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Block.popResource(level, pos, stack);
            }
        }
    }

    /** 自动化：允许相邻漏斗/管道/冷却器/焦黑接口从熔炉<b>抽取</b>烧好的产物。 */
    public static void registerCapabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                SearedFurnaceRegistry.SEARED_FURNACE_BLOCK_ENTITY.get(),
                (blockEntity, side) -> new net.neoforged.neoforge.items.wrapper.RangedWrapper(
                        blockEntity.items, 0, blockEntity.items.getSlots()) {
                    @Override
                    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                        return stack;
                    }
                });
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.tinkers_rainbow.seared_furnace");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, @NotNull Inventory inventory, @NotNull Player player) {
        return new SearedFurnaceMenu(id, inventory, this);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(TAG_ITEMS, items.serializeNBT(registries));
        tag.put("FuelSlot", fuelSlot.serializeNBT(registries));
        tag.putInt(TAG_BURN, burnTime);
        tag.putInt(TAG_BURN_TOTAL, burnTotal);
        tag.putInt(TAG_TEMPERATURE, temperature);
        int[] saved = new int[items.getSlots()];
        for (int i = 0; i < saved.length; i++) {
            saved[i] = progress[i];
        }
        tag.putIntArray(TAG_PROGRESS, saved);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("FuelSlot", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            fuelSlot.deserializeNBT(registries, tag.getCompound("FuelSlot"));
        }
        if (tag.contains(TAG_ITEMS)) {
            CompoundTag itemsTag = tag.getCompound(TAG_ITEMS);
            // 先按存档里出现过的最大槽位扩容，避免 deserialize 时越界
            int needed = BASE_SLOTS;
            var list = itemsTag.getList("Items", net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                needed = Math.max(needed, list.getCompound(i).getInt("Slot") + 1);
            }
            if (items.getSlots() < needed) {
                items.setSize(needed);
            }
            items.deserializeNBT(registries, itemsTag);
        }
        burnTime = tag.getInt(TAG_BURN);
        burnTotal = Math.max(1, tag.getInt(TAG_BURN_TOTAL));
        temperature = tag.getInt(TAG_TEMPERATURE);
        int[] saved = tag.getIntArray(TAG_PROGRESS);
        for (int i = 0; i < Math.min(saved.length, progress.length); i++) {
            progress[i] = saved[i];
        }
    }
}
