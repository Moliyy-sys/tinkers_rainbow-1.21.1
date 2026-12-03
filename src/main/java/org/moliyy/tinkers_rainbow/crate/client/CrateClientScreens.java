package org.moliyy.tinkers_rainbow.crate.client;

import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** 精妙版界面注册门面：不引用精妙存储类型，未安装时不加载。 */
public final class CrateClientScreens {

    public interface Holder {
        void register(RegisterMenuScreensEvent event);
    }

    private static Holder holder;
    private static boolean resolved;

    private CrateClientScreens() {
    }

    private static Holder holder() {
        if (!resolved) {
            resolved = true;
            if (org.moliyy.tinkers_rainbow.crate.SophisticatedSupport.isLoaded()) {
                try {
                    Class<?> type = Class.forName(
                            "org.moliyy.tinkers_rainbow.crate.client.SophisticatedClientScreens");
                    holder = (Holder) type.getDeclaredConstructor().newInstance();
                } catch (Throwable ignored) {
                    holder = null;
                }
            }
        }
        return holder;
    }

    public static void register(RegisterMenuScreensEvent event) {
        Holder current = holder();
        if (current != null) {
            current.register(event);
        }
    }
}
