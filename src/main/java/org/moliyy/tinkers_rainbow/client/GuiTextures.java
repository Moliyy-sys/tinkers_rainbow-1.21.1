package org.moliyy.tinkers_rainbow.client;

import net.minecraft.resources.ResourceLocation;

import org.moliyy.tinkers_rainbow.Config;
import org.moliyy.tinkers_rainbow.TinkersRainbow;



public final class GuiTextures {

    public static final String DARK = "dark";
    public static final String LIGHT = "light";

    private GuiTextures() {
    }


    public static boolean isDarkTheme() {
        try {
            return Config.COMMON.useDarkGui.get();
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static ResourceLocation getGuiTexture(String name) {
        String theme = isDarkTheme() ? DARK : LIGHT;
        return ResourceLocation.fromNamespaceAndPath(TinkersRainbow.MODID,
                "textures/gui/" + theme + "/" + name + ".png");
    }
}
