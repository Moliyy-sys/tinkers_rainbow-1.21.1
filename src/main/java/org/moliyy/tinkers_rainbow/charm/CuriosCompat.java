package org.moliyy.tinkers_rainbow.charm;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import com.google.common.collect.Multimap;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.moliyy.tinkers_rainbow.TinkersRainbow;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

/**
 * Curios 的反射式软依赖。
 * <p>
 * 模组不直接引用任何 Curios 类型：没装 Curios 时整个模组照常加载，只是百锻护符无法佩戴
 * （物品与配方都还在，提示里会写明需要 Curios）；装了 Curios 时用反射注册一个
 * {@code ICurioItem} 代理，把护符限制在 charm 栏位，并允许右键直接佩戴。
 */
public final class CuriosCompat {
    /** 百锻护符专用的自定义栏位（与 data/tinkers_rainbow/curios/slots/hundred_forged_charm.json 对应） */
    public static final String CHARM_SLOT = "hundred_forged_charm";
    /** 蓝钢电容专用的自定义栏位 */
    public static final String CAPACITOR_SLOT = "capacitor";

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MOD_ID = "curios";
    private static final String API = "top.theillusivec4.curios.api.CuriosApi";
    private static final String CURIO_ITEM = "top.theillusivec4.curios.api.type.capability.ICurioItem";
    private static final String ITEM_HANDLER = "top.theillusivec4.curios.api.type.capability.ICuriosItemHandler";
    private static final String STACKS_HANDLER = "top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler";
    private static final String DYNAMIC_STACKS = "top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler";

    private static final boolean LOADED;
    private static Method getCuriosInventory;
    private static Method registerCurio;
    private static Method getStacksHandler;
    private static Method isSlotActive;
    private static Method getCurios;
    private static Method getStacks;
    private static Method getSlots;
    private static Method getStackInSlot;
    private static Method setStackInSlot;
    private static Method getCurio;
    private static Method getCurioAttributeModifiers;
    private static Method getItemStackSlots;
    private static Method curioTick;
    private static Method curioOnEquip;
    private static Method curioOnUnequip;
    private static Method curioFortune;
    private static Method curioLooting;
    private static Method curioPiglinNeutral;
    private static Method curioWalkPowderSnow;
    private static Method curioEnderMask;
    /** 读取饰品栏失败时只报一次，避免每个伤害事件都刷屏 */
    private static boolean warned;

    static {
        boolean loaded = ModList.get().isLoaded(MOD_ID);
        if (loaded) {
            try {
                Class<?> api = Class.forName(API);
                Class<?> itemHandler = Class.forName(ITEM_HANDLER);
                Class<?> stacksHandler = Class.forName(STACKS_HANDLER);
                Class<?> dynamicStacks = Class.forName(DYNAMIC_STACKS);
                getCuriosInventory = api.getMethod("getCuriosInventory", LivingEntity.class);
                registerCurio = api.getMethod("registerCurio", Item.class, Class.forName(CURIO_ITEM));
                getStacksHandler = itemHandler.getMethod("getStacksHandler", String.class);
                isSlotActive = itemHandler.getMethod("isSlotActive", String.class, int.class);
                getCurios = itemHandler.getMethod("getCurios");
                getStacks = stacksHandler.getMethod("getStacks");
                getSlots = dynamicStacks.getMethod("getSlots");
                getStackInSlot = dynamicStacks.getMethod("getStackInSlot", int.class);
                setStackInSlot = dynamicStacks.getMethod("setStackInSlot", int.class, ItemStack.class);
                getCurio = api.getMethod("getCurio", ItemStack.class);
                getItemStackSlots = api.getMethod("getItemStackSlots", ItemStack.class, LivingEntity.class);
                Class<?> curio = Class.forName("top.theillusivec4.curios.api.type.capability.ICurio");
                Class<?> slotContext = Class.forName("top.theillusivec4.curios.api.SlotContext");
                curioTick = curio.getMethod("curioTick", slotContext);
                curioOnEquip = curio.getMethod("onEquip", slotContext, ItemStack.class);
                curioOnUnequip = curio.getMethod("onUnequip", slotContext, ItemStack.class);
                curioFortune = curio.getMethod("getFortuneLevel", slotContext, net.minecraft.world.level.storage.loot.LootContext.class);
                curioLooting = curio.getMethod("getLootingLevel", slotContext, net.minecraft.world.level.storage.loot.LootContext.class);
                curioPiglinNeutral = curio.getMethod("makesPiglinsNeutral", slotContext);
                curioWalkPowderSnow = curio.getMethod("canWalkOnPowderedSnow", slotContext);
                curioEnderMask = curio.getMethod("isEnderMask", slotContext, net.minecraft.world.entity.monster.EnderMan.class);
                getCurioAttributeModifiers = curio.getMethod("getAttributeModifiers",
                        Class.forName("top.theillusivec4.curios.api.SlotContext"),
                        net.minecraft.resources.ResourceLocation.class);
            } catch (Throwable error) {
                loaded = false;
                LOGGER.warn("Curios is installed but its API could not be resolved, the hundred forged charm will not be equippable", error);
            }
        }
        LOADED = loaded;
    }

    private CuriosCompat() {
    }

    /** Curios 是否可用；为 false 时护符只是个不能佩戴的普通匠魂工具。 */
    public static boolean isLoaded() {
        return LOADED;
    }

    /** 把物品注册成 Curios 饰品，只允许放进指定栏位。没装 Curios 时什么都不做。 */
    public static void register(Item item, String slot) {
        if (!LOADED) {
            LOGGER.info("Curios is not installed: {} cannot be worn, every other feature works as usual", item);
            return;
        }
        try {
            Class<?> curioItem = Class.forName(CURIO_ITEM);
            Object curio = Proxy.newProxyInstance(curioItem.getClassLoader(), new Class<?>[]{curioItem},
                    new SlotCurio(slot));
            registerCurio.invoke(null, item, curio);
            LOGGER.info("Registered {} as a Curios item for the {} slot", item, slot);
        } catch (Throwable error) {
            LOGGER.warn("Failed to register {} as a Curios item", item, error);
        }
    }

    /** 护符栏位里第一枚百锻护符；没有佩戴、护符已损坏或 Curios 不可用时返回 null。 */
    @Nullable
    public static ItemStack findEquippedCharm(LivingEntity entity) {
        if (!LOADED || entity == null || entity.level().isClientSide()) {
            return null;
        }
        try {
            Object inventory = unwrap(getCuriosInventory.invoke(null, entity));
            if (inventory == null) {
                return null;
            }
            for (String slot : charmSlotCandidates(entity)) {
                Object handler = unwrap(getStacksHandler.invoke(inventory, slot));
                if (handler == null) {
                    continue;
                }
                Object stacks = getStacks.invoke(handler);
                int slots = (Integer) getSlots.invoke(stacks);
                for (int i = 0; i < slots; i++) {
                    ItemStack stack = (ItemStack) getStackInSlot.invoke(stacks, i);
                    if (stack == null || !(stack.getItem() instanceof HundredForgedCharmItem)) {
                        continue;
                    }
                    if (Boolean.FALSE.equals(isSlotActive.invoke(inventory, slot, i))) {
                        continue;
                    }
                    return stack;
                }
            }
        } catch (Throwable error) {
            if (!warned) {
                warned = true;
                LOGGER.warn("Failed to read the Curios charm slots", error);
            }
        }
        return null;
    }

    private static List<String> charmSlotCandidates(LivingEntity entity) {
        List<String> slots = new ArrayList<>();
        if (entity.getType().toString().contains("touhou_little_maid:maid")) {
            slots.add("charm");
        }
        slots.add(CHARM_SLOT);
        if (!slots.contains("charm")) {
            slots.add("charm");
        }
        return slots;
    }

    @Nullable
    private static Object unwrap(Object optional) {
        return optional instanceof Optional<?> result ? result.orElse(null) : null;
    }

    /**
     * 实体身上所有饰品栏物品（含所有槽位），用于电容给玩家身上的 FE 物品充电。
     * 没装 Curios 时返回空列表。
     */
    public static java.util.List<ItemStack> getEquippedStacks(LivingEntity entity) {
        java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
        for (CurioSlot slot : getEquippedSlots(entity)) {
            stacks.add(slot.stack());
        }
        return stacks;
    }

    /** 女仆等自定义实体是否可穿戴百锻护符。 */
    public static boolean canWearHundredForgedCharm(LivingEntity entity) {
        return entity != null;
    }

    public static boolean isCurioItem(ItemStack stack) {
        if (!LOADED || stack == null || stack.isEmpty()) {
            return false;
        }
        try {
            Object curio = unwrap(getCurio.invoke(null, stack));
            return curio != null;
        } catch (Throwable error) {
            if (!warned) {
                warned = true;
                LOGGER.warn("Failed to query Curios item data", error);
            }
            return false;
        }
    }

    /** Executes a fused Curio's lifecycle and tick hooks without making the charm a real Curio in the same slot. */
    public static void curioTick(ItemStack stack, LivingEntity wearer, String slot, int index) {
        invokeCurio(stack, wearer, slot, index, curioTick);
    }

    public static void curioOnEquip(ItemStack stack, LivingEntity wearer, String slot, int index) {
        invokeCurio(stack, wearer, slot, index, curioOnEquip);
    }

    public static void curioOnUnequip(ItemStack stack, LivingEntity wearer, String slot, int index) {
        invokeCurio(stack, wearer, slot, index, curioOnUnequip);
    }

    public static int curioFortune(ItemStack stack, LivingEntity wearer, String slot, int index, Object lootContext) {
        return invokeIntCurio(stack, wearer, slot, index, curioFortune, lootContext);
    }

    public static int curioLooting(ItemStack stack, LivingEntity wearer, String slot, int index, Object lootContext) {
        return invokeIntCurio(stack, wearer, slot, index, curioLooting, lootContext);
    }

    public static boolean curioMakesPiglinsNeutral(ItemStack stack, LivingEntity wearer, String slot, int index) {
        return invokeBooleanCurio(stack, wearer, slot, index, curioPiglinNeutral);
    }

    public static boolean curioCanWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer, String slot, int index) {
        return invokeBooleanCurio(stack, wearer, slot, index, curioWalkPowderSnow);
    }

    public static boolean curioIsEnderMask(ItemStack stack, LivingEntity wearer, String slot, int index, Object enderman) {
        if (!LOADED || stack == null || stack.isEmpty() || wearer == null || curioEnderMask == null) {
            return false;
        }
        try {
            Object curio = unwrap(getCurio.invoke(null, stack));
            if (curio == null) {
                return false;
            }
            return Boolean.TRUE.equals(curioEnderMask.invoke(curio, slotContext(wearer, stack, slot, index), enderman));
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Object slotContext(LivingEntity wearer, ItemStack stack, String slot, int index) {
        String resolvedSlot = slot;
        try {
            Object slots = getItemStackSlots.invoke(null, stack, wearer);
            if (slots instanceof Map<?, ?> map && !map.isEmpty()) {
                resolvedSlot = String.valueOf(map.keySet().iterator().next());
            }
        } catch (Throwable ignored) {
            // Fall back to the supplied slot when Curios cannot resolve slot types.
        }
        try {
            Class<?> slotContextClass = Class.forName("top.theillusivec4.curios.api.SlotContext");
            return slotContextClass.getConstructor(String.class, LivingEntity.class, int.class, boolean.class, boolean.class)
                    .newInstance(resolvedSlot, wearer, index, false, true);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void invokeCurio(ItemStack stack, LivingEntity wearer, String slot, int index, Method method) {
        if (!LOADED || method == null || stack == null || stack.isEmpty() || wearer == null) {
            return;
        }
        try {
            Object curio = unwrap(getCurio.invoke(null, stack));
            if (curio == null) {
                return;
            }
            Object context = slotContext(wearer, stack, slot, index);
            if (context == null) {
                return;
            }
            if (method.getParameterCount() == 1) {
                method.invoke(curio, context);
            } else {
                method.invoke(curio, context, stack);
            }
        } catch (Throwable ignored) {
            // Never let one optional Curio break the charm tick.
        }
    }

    private static int invokeIntCurio(ItemStack stack, LivingEntity wearer, String slot, int index, Method method,
                                      Object extra) {
        if (!LOADED || method == null || stack == null || stack.isEmpty() || wearer == null || extra == null) {
            return 0;
        }
        try {
            Object curio = unwrap(getCurio.invoke(null, stack));
            if (curio == null) {
                return 0;
            }
            Object context = slotContext(wearer, stack, slot, index);
            if (context == null) {
                return 0;
            }
            Object result = method.invoke(curio, context, extra);
            return result instanceof Number number ? number.intValue() : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static boolean invokeBooleanCurio(ItemStack stack, LivingEntity wearer, String slot, int index,
                                              Method method) {
        if (!LOADED || method == null || stack == null || stack.isEmpty() || wearer == null) {
            return false;
        }
        try {
            Object curio = unwrap(getCurio.invoke(null, stack));
            if (curio == null) {
                return false;
            }
            Object context = slotContext(wearer, stack, slot, index);
            if (context == null) {
                return false;
            }
            return Boolean.TRUE.equals(method.invoke(curio, context));
        } catch (Throwable ignored) {
            return false;
        }
    }
    /**
     * Reads the attribute modifiers a Curios item would grant while equipped.
     * This is used by Thousand Forged Fusion to mirror a curio's simple
     * attribute effects on the charm itself.
     */
    public static Multimap<Holder<Attribute>, AttributeModifier> getCurioAttributeModifiers(
            ItemStack stack, LivingEntity wearer, String slot, int index) {
        if (!LOADED || stack == null || stack.isEmpty() || wearer == null) {
            return com.google.common.collect.LinkedHashMultimap.create();
        }
        try {
            Object curio = unwrap(getCurio.invoke(null, stack));
            if (curio == null) {
                return com.google.common.collect.LinkedHashMultimap.create();
            }
            String resolvedSlot = slot;
            try {
                Object slots = getItemStackSlots.invoke(null, stack, wearer);
                if (slots instanceof Map<?, ?> map && !map.isEmpty()) {
                    resolvedSlot = String.valueOf(map.keySet().iterator().next());
                }
            } catch (Throwable ignored) {
                // Fall back to the supplied slot when Curios cannot resolve slot types.
            }
            Class<?> slotContextClass = Class.forName("top.theillusivec4.curios.api.SlotContext");
            Object slotContext = slotContextClass.getConstructor(String.class, LivingEntity.class,
                            int.class, boolean.class, boolean.class)
                    .newInstance(resolvedSlot, wearer, index, false, true);
            Object result = getCurioAttributeModifiers.invoke(curio, slotContext,
                    ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID, "thousand_forged_mirror"));
            if (result instanceof Multimap<?, ?> multimap) {
                @SuppressWarnings("unchecked")
                Multimap<Holder<Attribute>, AttributeModifier> modifiers =
                        (Multimap<Holder<Attribute>, AttributeModifier>) multimap;
                return modifiers;
            }
        } catch (Throwable error) {
            if (!warned) {
                warned = true;
                LOGGER.warn("Failed to read Curios attribute modifiers", error);
            }
        }
        return com.google.common.collect.LinkedHashMultimap.create();
    }

    /**
     * 实体身上所有饰品槽位（含回写操作）。
     * <p>
     * 直接改 {@code ItemStack} 的 NBT 不会触发 Curios 的同步包，客户端会一直显示旧电量；
     * 所以充完电要调用 {@link CurioSlot#sync()} 把堆叠写回槽位，让 Curios 通知客户端。
     */
    public static java.util.List<CurioSlot> getEquippedSlots(LivingEntity entity) {
        if (!LOADED || entity == null || entity.level().isClientSide()) {
            return java.util.List.of();
        }
        try {
            Object inventory = unwrap(getCuriosInventory.invoke(null, entity));
            if (inventory == null) {
                return java.util.List.of();
            }
            java.util.Map<?, ?> curios = (java.util.Map<?, ?>) getCurios.invoke(inventory);
            java.util.List<CurioSlot> slots = new java.util.ArrayList<>();
            for (java.util.Map.Entry<?, ?> entry : curios.entrySet()) {
                Object handler = entry.getValue();
                if (handler == null) {
                    continue;
                }
                Object slotStacks = getStacks.invoke(handler);
                int size = (Integer) getSlots.invoke(slotStacks);
                for (int i = 0; i < size; i++) {
                    ItemStack stack = (ItemStack) getStackInSlot.invoke(slotStacks, i);
                    if (stack != null && !stack.isEmpty()) {
                        slots.add(new CurioSlot(String.valueOf(entry.getKey()), i, stack, slotStacks));
                    }
                }
            }
            return slots;
        } catch (Throwable error) {
            if (!warned) {
                warned = true;
                LOGGER.warn("Failed to read the Curios slots", error);
            }
            return java.util.List.of();
        }
    }

    /** 一个已佩戴的饰品槽位；{@link #sync()} 会把当前堆叠写回，触发 Curios 同步。 */
    public record CurioSlot(String identifier, int index, ItemStack stack, Object handler) {
        public void sync() {
            try {
                if (setStackInSlot != null) {
                    setStackInSlot.invoke(handler, index, stack);
                }
            } catch (Throwable ignored) {
                // 同步失败不影响服务端数据
            }
        }
    }

    /**
     * 反射代理出来的 {@code ICurioItem}：只接受指定栏位，允许右键佩戴，
     * 其余行为交给 Curios 自己的默认实现（装备音效、掉落规则等）。
     */
    private static final class SlotCurio implements InvocationHandler {
        private final String slot;

        private SlotCurio(String slot) {
            this.slot = slot;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            switch (method.getName()) {
                case "canEquip":
                    return matchesSlot(args);
                case "canUnequip":
                case "canEquipFromUse":
                case "hasCurioCapability":
                    return true;
                case "toString":
                    return "TinkersRainbowCurio[" + slot + "]";
                case "hashCode":
                    return System.identityHashCode(proxy);
                case "equals":
                    return args != null && args.length == 1 && proxy == args[0];
                default:
                    if (method.isDefault()) {
                        return InvocationHandler.invokeDefault(proxy, method, args);
                    }
                    return defaultValue(method.getReturnType());
            }
        }

        /** 只允许放进自己的栏位。 */
        private boolean matchesSlot(Object[] args) {
            if (args == null || args.length == 0 || args[0] == null) {
                return false;
            }
            try {
                Object identifier = args[0].getClass().getMethod("identifier").invoke(args[0]);
                String id = String.valueOf(identifier);
                if (slot.equals(id)) {
                    return true;
                }
                return "charm".equals(id) || CHARM_SLOT.equals(id);
            } catch (Throwable error) {
                return false;
            }
        }

        private static Object defaultValue(Class<?> type) {
            if (!type.isPrimitive()) {
                return null;
            }
            if (type == boolean.class) {
                return false;
            }
            if (type == int.class) {
                return 0;
            }
            if (type == long.class) {
                return 0L;
            }
            if (type == float.class) {
                return 0F;
            }
            if (type == double.class) {
                return 0D;
            }
            if (type == short.class) {
                return (short) 0;
            }
            if (type == byte.class) {
                return (byte) 0;
            }
            if (type == char.class) {
                return (char) 0;
            }
            return null;
        }
    }
}
