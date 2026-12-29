package dev.nebula.visuals.compat;

import dev.nebula.visuals.NebulaClient;
import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;

/** Optional mods are detected at runtime; nothing here links against them. */
public final class Compat {
    private Compat() {}
    public static final boolean SODIUM = FabricLoader.getInstance().isModLoaded("sodium");
    public static final boolean IRIS = FabricLoader.getInstance().isModLoaded("iris");
    private static Object irisApi;
    private static Method inUse;
    private static boolean failed;

    /** True while an Iris shader pack is active; our custom sky steps aside then. */
    public static boolean shaderPackInUse() {
        if (!IRIS || failed) return false;
        try {
            if (inUse == null) {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApi = api.getMethod("getInstance").invoke(null);
                inUse = api.getMethod("isShaderPackInUse");
            }
            return (boolean) inUse.invoke(irisApi);
        } catch (ReflectiveOperationException e) {
            NebulaClient.LOG.warn("Iris API not available, assuming no shader pack", e);
            failed = true;
            return false;
        }
    }
}
