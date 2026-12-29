package dev.nebula.visuals.compat;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.config.ConfigCodec;
import dev.nebula.visuals.presets.PresetStore;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class Paths {
    private Paths() {}
    public static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("nebulavisuals");
    public static final Path OVERLAYS = ROOT.resolve("overlays");
    private static final Path CONFIG = ROOT.resolve("config.json");
    public static final PresetStore PRESETS = new PresetStore(ROOT.resolve("presets"));

    public static void loadConfig() {
        try {
            Files.createDirectories(OVERLAYS);
            for (String name : new String[]{"sample.gif", "nebula.png"}) {
                Path target = OVERLAYS.resolve(name);
                if (Files.exists(target)) continue;
                try (InputStream in = Paths.class.getResourceAsStream("/assets/nebulavisuals/sample/" + name)) {
                    if (in != null) Files.copy(in, target);
                }
            }
            if (Files.exists(CONFIG)) ConfigCodec.decode(PresetStore.read(CONFIG));
        } catch (IOException | ConfigCodec.InvalidConfig e) {
            NebulaClient.LOG.error("Could not load config; using defaults", e);
            try {
                // keep the unreadable file so the next save does not destroy it
                if (Files.exists(CONFIG)) Files.copy(CONFIG, ROOT.resolve("config.broken.json"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                NebulaClient.LOG.warn("Could not back up the broken config");
            }
        }
    }

    public static void saveConfig() {
        try {
            PresetStore.writeAtomically(CONFIG, ConfigCodec.encode());
        } catch (IOException e) {
            NebulaClient.LOG.error("Could not save config", e);
        }
    }

    /** A bare file name means a file in the overlays folder; anything else is used as a path. */
    public static Path resolve(String file) { return OVERLAYS.resolve(file); }
}
