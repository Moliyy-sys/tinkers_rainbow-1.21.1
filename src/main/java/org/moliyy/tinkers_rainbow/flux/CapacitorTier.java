package org.moliyy.tinkers_rainbow.flux;


public enum CapacitorTier {
    /** 蓝钢电容：1,000,000 RF */
    BASE("blue_steel_capacitor", 1_000_000),
    /** 基础蓝钢电容：5,000,000 RF */
    BASIC("basic_blue_steel_capacitor", 5_000_000),
    /** 高级蓝钢电容：100,000,000 RF */
    ADVANCED("advanced_blue_steel_capacitor", 100_000_000),
    /** 终极蓝钢电容：2,147,483,647 RF（int 上限），可远程绑定方块充电 */
    ULTIMATE("ultimate_blue_steel_capacitor", Integer.MAX_VALUE);

    private final String itemName;
    private final int capacity;

    CapacitorTier(String itemName, int capacity) {
        this.itemName = itemName;
        this.capacity = capacity;
    }

    public String itemName() {
        return itemName;
    }

    public int capacity() {
        return capacity;
    }

    /** 只有终极电容能绑定方块远程充电。 */
    public boolean canBind() {
        return this == ULTIMATE;
    }
}
