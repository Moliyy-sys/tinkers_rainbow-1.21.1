package org.moliyy.tinkers_rainbow.charm;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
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
    /** Curios 护符栏位的标识，与 Curios 自带的 data/curios/curios/slots/charm.json 对应 */
    public static final String CHARM_SLOT = "charm";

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
    private static Method getStacks;
    private static Method getSlots;
    private static Method getStackInSlot;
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
                getStacks = stacksHandler.getMethod("getStacks");
                getSlots = dynamicStacks.getMethod("getSlots");
                getStackInSlot = dynamicStacks.getMethod("getStackInSlot", int.class);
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

    /** 把百锻护符注册成 Curios 的护符。没装 Curios 时什么都不做。 */
    public static void register(Item charm) {
        if (!LOADED) {
            LOGGER.info("Curios is not installed: the hundred forged charm cannot be worn, every other feature works as usual");
            return;
        }
        try {
            Class<?> curioItem = Class.forName(CURIO_ITEM);
            Object curio = Proxy.newProxyInstance(curioItem.getClassLoader(), new Class<?>[]{curioItem}, new CharmCurio());
            registerCurio.invoke(null, charm, curio);
            LOGGER.info("Registered the hundred forged charm as a Curios charm");
        } catch (Throwable error) {
            LOGGER.warn("Failed to register the hundred forged charm as a Curios item", error);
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
            Object handler = unwrap(getStacksHandler.invoke(inventory, CHARM_SLOT));
            if (handler == null) {
                return null;
            }
            Object stacks = getStacks.invoke(handler);
            int slots = (Integer) getSlots.invoke(stacks);
            for (int i = 0; i < slots; i++) {
                ItemStack stack = (ItemStack) getStackInSlot.invoke(stacks, i);
                if (stack == null || !(stack.getItem() instanceof HundredForgedCharmItem)) {
                    continue;
                }
                if (Boolean.FALSE.equals(isSlotActive.invoke(inventory, CHARM_SLOT, i))) {
                    continue;
                }
                return stack;
            }
        } catch (Throwable error) {
            if (!warned) {
                warned = true;
                LOGGER.warn("Failed to read the Curios charm slots", error);
            }
        }
        return null;
    }

    @Nullable
    private static Object unwrap(Object optional) {
        return optional instanceof Optional<?> result ? result.orElse(null) : null;
    }

    /**
     * 反射代理出来的 {@code ICurioItem}：只接受护符栏位，允许右键佩戴，
     * 其余行为交给 Curios 自己的默认实现（装备音效、掉落规则等）。
     */
    private static final class CharmCurio implements InvocationHandler {
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            switch (method.getName()) {
                case "canEquip":
                    return isCharmSlot(args);
                case "canUnequip":
                case "canEquipFromUse":
                case "hasCurioCapability":
                    return true;
                case "toString":
                    return "HundredForgedCharmCurio";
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

        /** 只允许放进护符（charm）栏位。 */
        private static boolean isCharmSlot(Object[] args) {
            if (args == null || args.length == 0 || args[0] == null) {
                return false;
            }
            try {
                Object identifier = args[0].getClass().getMethod("identifier").invoke(args[0]);
                return CHARM_SLOT.equals(identifier);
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
