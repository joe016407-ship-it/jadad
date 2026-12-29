package dev.nebula.visuals.layers;

import dev.nebula.visuals.compat.Paths;
import dev.nebula.visuals.config.Config;
import dev.nebula.visuals.config.ConfigCodec;
import dev.nebula.visuals.hud.HudRenderer;
import dev.nebula.visuals.input.FileDialogs;
import dev.nebula.visuals.input.Keys;
import dev.nebula.visuals.overlay.OverlayManager;
import dev.nebula.visuals.presets.PresetStore;
import dev.nebula.visuals.render.ColorMath;
import dev.nebula.visuals.render.Toast;
import dev.nebula.visuals.render.Ui;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** F12: the overlay editor with its layer panel. The top layer is listed first. */
public final class LayerEditorScreen extends Screen {
    private static final int PANEL_W = 140, ROW = 16;
    private static final String[] LEGEND = {
            "A add file", "Del remove", "PgUp/PgDn reorder", "Tab next layer", "[ ] opacity", "+ - size",
            "Arrows move", "L lock", "H disable", "Space play/pause", "Ctrl+S save", "Ctrl+O load", "Esc close"};
    private int selected = -1;
    private boolean dragging;
    private double lastX, lastY;

    public LayerEditorScreen() { super(Text.literal("Overlay editor")); }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {}
    @Override
    public boolean shouldPause() { return false; }

    private List<Layer> layers() { return Config.layers.layers; }
    private Layer current() { return selected >= 0 && selected < layers().size() ? layers().get(selected) : null; }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        Ui.alpha = 1;
        Ui.dim(c, this, 0.35f);
        long now = System.currentTimeMillis();
        OverlayManager.beginFrame();
        // the HUD pass already draws overlays in a world; on the title screen draw them here
        if (client.world == null) for (Layer l : layers()) if (!l.disabled) HudRenderer.overlay(c, l, width, height, now);
        Layer cur = current();
        if (cur != null) {
            int[] b = bounds(cur);
            int col = ColorMath.withAlpha(Ui.accent(), 1);
            c.fill(b[0] - 1, b[1] - 1, b[0] + b[2] + 1, b[1], col);
            c.fill(b[0] - 1, b[1] + b[3], b[0] + b[2] + 1, b[1] + b[3] + 1, col);
            c.fill(b[0] - 1, b[1], b[0], b[1] + b[3], col);
            c.fill(b[0] + b[2], b[1], b[0] + b[2] + 1, b[1] + b[3], col);
        }
        panel(c, mouseX, mouseY);
        int ly = height - 8 - LEGEND.length * 10;
        Ui.round(c, 4, ly - 4, 100, LEGEND.length * 10 + 8, Ui.PANEL);
        for (int i = 0; i < LEGEND.length; i++) Ui.text(c, LEGEND[i], 10, ly + i * 10, Ui.MUTED);
        Toast.render(c, width, height);
    }

    private void panel(DrawContext c, int mouseX, int mouseY) {
        int x = width - PANEL_W - 4;
        Ui.round(c, x, 4, PANEL_W, height - 8, Ui.PANEL);
        Ui.text(c, "Layers (" + layers().size() + ")", x + 8, 10, Ui.TEXT);
        Ui.round(c, x + PANEL_W - 44, 8, 38, 12, 3, Ui.accent());
        Ui.text(c, "+ Add", x + PANEL_W - 38, 10, Ui.TEXT);
        int y = 26;
        for (int i = layers().size() - 1; i >= 0 && y + ROW < height - 36; i--, y += ROW) {
            Layer l = layers().get(i);
            boolean hover = Ui.inside(mouseX, mouseY, x + 4, y, PANEL_W - 8, ROW - 2);
            Ui.round(c, x + 4, y, PANEL_W - 8, ROW - 2, 3, i == selected ? ColorMath.withAlpha(Ui.accent(), 0.45f) : hover ? Ui.CARD_HOVER : Ui.CARD);
            String flags = (l.locked ? "L " : "") + (l.disabled ? "off " : "") + (l.paused ? "II " : "")
                    + (OverlayManager.get(l).failed() ? "! " : "");
            String name = Path.of(l.file).getFileName().toString();
            Ui.text(c, Ui.fit(name, PANEL_W - 20 - Ui.width(flags)), x + 8, y + 3, l.disabled ? Ui.MUTED : Ui.TEXT);
            Ui.text(c, flags, x + PANEL_W - 8 - Ui.width(flags), y + 3, Ui.MUTED);
        }
        Layer cur = current();
        if (cur != null) Ui.text(c, "opacity " + Math.round(cur.opacity * 100) + "%  size " + Math.round(cur.size * 100) + "%", x + 8, height - 22, Ui.MUTED);
    }

    private int[] bounds(Layer l) {
        var loaded = OverlayManager.get(l);
        int h = Math.max(8, Math.round(l.size * height));
        int w = Math.max(8, Math.round(h * loaded.width / (float) loaded.height));
        return new int[]{Math.round(l.x * width - w / 2f), Math.round(l.y * height - h / 2f), w, h};
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x = width - PANEL_W - 4;
        if (mx >= x) {
            if (Ui.inside(mx, my, x + PANEL_W - 44, 8, 38, 12)) add();
            else if (my >= 26) {
                int i = layers().size() - 1 - (int) (my - 26) / ROW;
                if (i >= 0) selected = i;
            }
            return true;
        }
        dragging = false;
        for (int i = layers().size() - 1; i >= 0; i--) {
            Layer l = layers().get(i);
            int[] b = bounds(l);
            if (!l.disabled && Ui.inside(mx, my, b[0], b[1], b[2], b[3])) {
                selected = i;
                dragging = true;
                lastX = mx;
                lastY = my;
                return true;
            }
        }
        selected = -1;
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        Layer l = current();
        if (!dragging || l == null) return false;
        l.move((float) ((click.x() - lastX) / width), (float) ((click.y() - lastY) / height));
        lastX = click.x();
        lastY = click.y();
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        Layer l = current();
        if (l != null && vertical != 0) l.resize(vertical > 0 ? 1.08f : 1 / 1.08f);
        return true;
    }

    private void add() {
        FileDialogs.open("Add overlay", path -> {
            if (layers().size() >= LayerStack.MAX_LAYERS) {
                Toast.show("Layer limit reached");
                return;
            }
            Path abs = path.toAbsolutePath();
            String stored = abs.startsWith(Paths.OVERLAYS.toAbsolutePath()) ? abs.getFileName().toString() : abs.toString();
            layers().add(new Layer(stored));
            selected = layers().size() - 1;
        }, "*.png", "*.jpg", "*.jpeg", "*.gif", "*.mp4", "*.webm");
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.getKeycode();
        Layer l = current();
        if (Keys.editor.matchesKey(input)) close();
        else if (Keys.toggleOverlays.matchesKey(input)) Keys.toggleOverlays();
        else if (Keys.panic.matchesKey(input)) Keys.togglePanic();
        else if (input.hasCtrlOrCmd() && key == GLFW.GLFW_KEY_S) saveLayout();
        else if (input.hasCtrlOrCmd() && key == GLFW.GLFW_KEY_O) loadLayout();
        else if (key == GLFW.GLFW_KEY_A) add();
        else if (key == GLFW.GLFW_KEY_TAB && !layers().isEmpty()) selected = (selected + 1) % layers().size();
        else if (l == null) return super.keyPressed(input);
        else switch (key) {
            case GLFW.GLFW_KEY_DELETE, GLFW.GLFW_KEY_BACKSPACE -> {
                if (!l.locked) {
                    layers().remove(selected);
                    selected = Math.min(selected, layers().size() - 1);
                }
            }
            case GLFW.GLFW_KEY_PAGE_UP -> selected = Config.layers.reorder(selected, 1);
            case GLFW.GLFW_KEY_PAGE_DOWN -> selected = Config.layers.reorder(selected, -1);
            case GLFW.GLFW_KEY_LEFT_BRACKET -> l.fade(-0.05f);
            case GLFW.GLFW_KEY_RIGHT_BRACKET -> l.fade(0.05f);
            case GLFW.GLFW_KEY_EQUAL, GLFW.GLFW_KEY_KP_ADD -> l.resize(1.08f);
            case GLFW.GLFW_KEY_MINUS, GLFW.GLFW_KEY_KP_SUBTRACT -> l.resize(1 / 1.08f);
            case GLFW.GLFW_KEY_LEFT -> l.move(-1f / width, 0);
            case GLFW.GLFW_KEY_RIGHT -> l.move(1f / width, 0);
            case GLFW.GLFW_KEY_UP -> l.move(0, -1f / height);
            case GLFW.GLFW_KEY_DOWN -> l.move(0, 1f / height);
            case GLFW.GLFW_KEY_L -> l.locked = !l.locked;
            case GLFW.GLFW_KEY_H -> l.disabled = !l.disabled;
            case GLFW.GLFW_KEY_SPACE -> l.paused = !l.paused;
            default -> {
                return super.keyPressed(input);
            }
        }
        return true;
    }

    private void saveLayout() {
        FileDialogs.save("Save layout", "layout.json", path -> {
            try {
                PresetStore.writeAtomically(path, ConfigCodec.encodeLayout());
                Toast.show("Layout saved");
            } catch (IOException e) {
                Toast.show("Could not save layout");
            }
        });
    }

    private void loadLayout() {
        FileDialogs.open("Load layout", path -> {
            try {
                ConfigCodec.decodeLayout(PresetStore.read(path));
                selected = -1;
                Toast.show("Layout loaded");
            } catch (IOException e) {
                Toast.show("Could not read that file");
            } catch (ConfigCodec.InvalidConfig e) {
                Toast.show(e.getMessage());
            }
        }, "*.json");
    }

    @Override
    public void close() {
        Paths.saveConfig();
        client.setScreen(null);
    }
}
