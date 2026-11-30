package org.moliyy.tinkers_rainbow.smeltery;

/**
 * Shared indices of the {@link net.minecraft.world.inventory.ContainerData} slots used by both the AE
 * interface menu and the high speed cooler menu.
 */
public final class SearedMenuData {

    public static final int OUTPUT_MODE = 0;
    public static final int ONLINE = 1;
    public static final int FORMED = 2;
    public static final int OUTPUT_LIMIT = 3;
    public static final int TRANSFER_MODE = 4;
    /** 当前允许的最大返回数量（冷却平衡模式下受并行升级限制）。 */
    public static final int MAX_LIMIT = 5;
    /** 冷却进度 0..1000（1000 = 就绪）。 */
    public static final int COOLDOWN = 6;
    public static final int COUNT = 7;

    private SearedMenuData() {
    }
}
