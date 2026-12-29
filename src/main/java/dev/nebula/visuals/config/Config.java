package dev.nebula.visuals.config;

import dev.nebula.visuals.hud.HudElementId;
import dev.nebula.visuals.hud.HudPos;
import dev.nebula.visuals.layers.LayerStack;
import java.util.EnumMap;
import java.util.Map;

/** Live state outside the module registry. */
public final class Config {
    private Config() {}
    public static final LayerStack layers = new LayerStack();
    public static final Map<HudElementId, HudPos> hud = new EnumMap<>(HudElementId.class);
    static {
        for (HudElementId id : HudElementId.values()) hud.put(id, new HudPos(id));
    }

    public static void resetAll() {
        Modules.ALL.forEach(m -> { m.reset(); m.favorite = false; });
        hud.forEach((id, p) -> p.reset(id));
        layers.layers.clear();
    }
}
