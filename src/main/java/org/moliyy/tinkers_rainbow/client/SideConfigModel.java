package org.moliyy.tinkers_rainbow.client;

/**
 * 侧向配置界面的数据模型：由各机器界面提供读值与写操作（发对应网络包），
 * 这样"六面配置 + 主动输入/输出"就能统一放进一个独立界面。
 */
public interface SideConfigModel {

    /** 每面 2 bit 打包的模式值。 */
    int packedSides();

    boolean autoPush();

    boolean autoPull();

    void cycleSide(int face);

    void togglePush();

    void togglePull();

    /** 标题翻译键（如 gui.tinkers_rainbow.charger.config.title）。 */
    String titleKey();

    /** 单个面提示的翻译键，参数为面名与模式名。 */
    String sideTooltipKey();

    /** 主动输出按钮的翻译键。 */
    String pushKey();

    /** 主动输入按钮的翻译键。 */
    String pullKey();

    /** 某个面的名称翻译键。 */
    String faceKey(int face);

    /** 某个模式（0 无 / 1 输入 / 2 输出 / 3 双向）的名称翻译键。 */
    String modeKey(int mode);

    static String faceName(int face) {
        return switch (face) {
            case 0 -> "down";
            case 1 -> "up";
            case 2 -> "north";
            case 3 -> "south";
            case 4 -> "west";
            default -> "east";
        };
    }

    static String modeName(int mode) {
        return switch (mode) {
            case 1 -> "input";
            case 2 -> "output";
            case 3 -> "both";
            default -> "none";
        };
    }
}
