package dev.nebula.visuals.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nebula.visuals.hud.HudElementId;
import dev.nebula.visuals.hud.HudPos;
import dev.nebula.visuals.layers.Layer;
import dev.nebula.visuals.layers.LayerStack;
import java.util.ArrayList;
import java.util.List;

/**
 * JSON to and from the live config. Decoding is two-phase: everything is validated first and collected
 * as a list of changes, and only a fully valid document is applied.
 */
public final class ConfigCodec {
    private ConfigCodec() {}
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final int VERSION = 1;

    public static final class InvalidConfig extends Exception {
        private static final long serialVersionUID = 1L;
        public InvalidConfig(String message) { super(message); }
    }

    public static String encode() {
        JsonObject root = new JsonObject();
        root.addProperty("format", "nebula-visuals");
        root.addProperty("version", VERSION);
        JsonObject modules = new JsonObject();
        for (Module m : Modules.ALL) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.enabled);
            o.addProperty("favorite", m.favorite);
            JsonObject s = new JsonObject();
            for (Setting set : m.settings) {
                switch (set.type) {
                    case BOOL -> s.addProperty(set.id, set.on());
                    case NUMBER -> s.addProperty(set.id, set.num);
                    case COLOR -> s.addProperty(set.id, String.format("#%08X", set.argb()));
                    default -> s.addProperty(set.id, set.text);
                }
            }
            o.add("settings", s);
            modules.add(m.id, o);
        }
        root.add("modules", modules);
        JsonObject hud = new JsonObject();
        Config.hud.forEach((id, p) -> hud.add(id.name(), GSON.toJsonTree(p)));
        root.add("hud", hud);
        root.add("layers", GSON.toJsonTree(Config.layers.layers));
        return GSON.toJson(root);
    }

    public static String encodeLayout() {
        JsonObject root = new JsonObject();
        root.addProperty("format", "nebula-layout");
        root.add("layers", GSON.toJsonTree(Config.layers.layers));
        return GSON.toJson(root);
    }

    public static void decodeLayout(String json) throws InvalidConfig {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (!"nebula-layout".equals(root.get("format").getAsString())) throw new InvalidConfig("Not a layout file");
            Config.layers.replaceWith(parseLayers(root.getAsJsonArray("layers")));
        } catch (InvalidConfig e) {
            throw e;
        } catch (RuntimeException e) {
            throw new InvalidConfig("Layout file is corrupt");
        }
    }

    public static void decode(String json) throws InvalidConfig {
        List<Runnable> changes = new ArrayList<>();
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (!root.has("format") || !"nebula-visuals".equals(root.get("format").getAsString()))
                throw new InvalidConfig("Not a Nebula Visuals preset");
            if (root.get("version").getAsInt() > VERSION) throw new InvalidConfig("Preset is from a newer version");
            JsonObject modules = root.getAsJsonObject("modules");
            for (Module m : Modules.ALL) {
                if (!modules.has(m.id)) continue;
                JsonObject o = modules.getAsJsonObject(m.id);
                boolean enabled = bool(o.get("enabled")), favorite = bool(o.get("favorite"));
                changes.add(() -> { m.enabled = enabled; m.favorite = favorite; });
                JsonObject s = o.getAsJsonObject("settings");
                for (Setting set : m.settings) {
                    if (s.has(set.id)) changes.add(parse(set, s.get(set.id)));
                }
            }
            JsonObject hud = root.getAsJsonObject("hud");
            for (HudElementId id : HudElementId.values()) {
                if (!hud.has(id.name())) continue;
                JsonObject o = hud.getAsJsonObject(id.name());
                float x = o.get("x").getAsFloat(), y = o.get("y").getAsFloat();
                float scale = o.get("scale").getAsFloat(), opacity = o.get("opacity").getAsFloat();
                changes.add(() -> {
                    HudPos p = Config.hud.get(id);
                    p.x = x; p.y = y; p.scale = scale; p.opacity = opacity;
                    p.sanitize();
                });
            }
            List<Layer> layers = parseLayers(root.getAsJsonArray("layers"));
            changes.add(() -> Config.layers.replaceWith(layers));
        } catch (InvalidConfig e) {
            throw e;
        } catch (RuntimeException e) {
            throw new InvalidConfig("File is corrupt or has the wrong structure");
        }
        Config.resetAll();
        changes.forEach(Runnable::run);
    }

    private static List<Layer> parseLayers(JsonArray array) throws InvalidConfig {
        if (array.size() > LayerStack.MAX_LAYERS) throw new InvalidConfig("Too many layers");
        List<Layer> out = new ArrayList<>();
        for (JsonElement e : array) {
            Layer l = GSON.fromJson(e.getAsJsonObject(), Layer.class);
            if (l.file == null || l.file.isBlank()) throw new InvalidConfig("Layer without a file");
            l.sanitize();
            out.add(l);
        }
        return out;
    }

    private static boolean bool(JsonElement e) throws InvalidConfig {
        if (e == null || !e.isJsonPrimitive() || !e.getAsJsonPrimitive().isBoolean()) throw new InvalidConfig("Expected true or false");
        return e.getAsBoolean();
    }

    private static Runnable parse(Setting set, JsonElement e) throws InvalidConfig {
        switch (set.type) {
            case BOOL: {
                boolean b = bool(e);
                return () -> set.num = b ? 1 : 0;
            }
            case NUMBER: {
                double d = e.getAsDouble();
                if (!Double.isFinite(d)) throw new InvalidConfig("Bad number for " + set.id);
                return () -> set.set(d);
            }
            case COLOR: {
                String c = e.getAsString();
                if (!c.matches("#[0-9a-fA-F]{8}")) throw new InvalidConfig("Bad colour for " + set.id);
                long v = Long.parseLong(c.substring(1), 16);
                return () -> set.num = v;
            }
            default: {
                String t = e.getAsString();
                if (set.type == Setting.Type.CHOICE && !set.choices.contains(t)) throw new InvalidConfig("Unknown " + set.id + ": " + t);
                if (t.length() > 1024) throw new InvalidConfig("Text too long for " + set.id);
                return () -> set.text = t;
            }
        }
    }
}
