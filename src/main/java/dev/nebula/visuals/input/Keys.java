package dev.nebula.visuals.input;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.compat.Paths;
import dev.nebula.visuals.config.Modules;
import dev.nebula.visuals.layers.LayerEditorScreen;
import dev.nebula.visuals.render.ClickGuiScreen;
import dev.nebula.visuals.render.Toast;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

/** All rebindable under Options > Controls. */
public final class Keys {
    private Keys() {}
    public static KeyBinding gui, editor, toggleOverlays, panic, limo, limoMode;

    public static void register() {
        KeyBinding.Category category = KeyBinding.Category.create(NebulaClient.id("keys"));
        gui = add("gui", GLFW.GLFW_KEY_RIGHT_SHIFT, category);
        editor = add("editor", GLFW.GLFW_KEY_F12, category);
        toggleOverlays = add("overlays", GLFW.GLFW_KEY_F10, category);
        panic = add("panic", GLFW.GLFW_KEY_F8, category);
        limo = add("limo", GLFW.GLFW_KEY_K, category);
        limoMode = add("limo_mode", GLFW.GLFW_KEY_J, category);
    }

    private static KeyBinding add(String name, int key, KeyBinding.Category category) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.nebulavisuals." + name, key, category));
    }

    public static void tick(MinecraftClient client) {
        while (gui.wasPressed()) if (client.currentScreen == null) client.setScreen(new ClickGuiScreen(null));
        while (editor.wasPressed()) if (client.currentScreen == null) client.setScreen(new LayerEditorScreen());
        while (toggleOverlays.wasPressed()) toggleOverlays();
        while (panic.wasPressed()) togglePanic();
        while (limo.wasPressed()) {
            Modules.car.enabled = !Modules.car.enabled;
            Toast.show(Modules.car.enabled ? "Limo on (F5 to see it)" : "Limo off");
        }
        while (limoMode.wasPressed()) {
            Modules.carMode.cycle();
            Toast.show("Limo: " + Modules.carMode.text);
        }
    }

    public static void toggleOverlays() {
        NebulaClient.overlaysHidden = !NebulaClient.overlaysHidden;
        Toast.show(NebulaClient.overlaysHidden ? "Overlays hidden" : "Overlays shown");
    }

    public static void togglePanic() {
        NebulaClient.panic = !NebulaClient.panic;
        if (NebulaClient.panic) Paths.saveConfig();
    }
}
