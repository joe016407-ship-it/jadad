package dev.nebula.visuals.presets;

import dev.nebula.visuals.compat.Paths;
import dev.nebula.visuals.config.ConfigCodec;
import dev.nebula.visuals.input.FileDialogs;
import dev.nebula.visuals.overlay.OverlayManager;
import dev.nebula.visuals.render.ColorMath;
import dev.nebula.visuals.render.Toast;
import dev.nebula.visuals.render.Ui;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Type a name, then Save or Rename. Click a preset to select it. */
public final class PresetScreen extends Screen {
    private static final String[] BUTTONS = {"Save", "Load", "Rename", "Delete", "Export", "Import"};
    private final Screen parent;
    private List<String> presets = List.of();
    private String name = "", selected = "";
    private boolean confirmDelete;
    private int page;

    public PresetScreen(Screen parent) {
        super(Text.literal("Presets"));
        this.parent = parent;
    }

    @Override
    protected void init() { refresh(); }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {}
    @Override
    public boolean shouldPause() { return false; }

    private int left() { return width / 2 - 150; }
    private int top() { return Math.max(8, height / 2 - 100); }
    private int rows() { return Math.max(1, Math.min(9, (height - top() - 64) / 14)); }

    private void refresh() {
        try {
            presets = Paths.PRESETS.list();
        } catch (IOException e) {
            Toast.show("Could not list presets");
        }
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        Ui.alpha = 1;
        Ui.dim(c, this, 0.6f);
        int x = left(), y = top();
        Ui.round(c, x, y, 300, 56 + rows() * 14, Ui.PANEL);
        Ui.text(c, "Presets", x + 8, y + 8, Ui.TEXT);
        Ui.round(c, x + 8, y + 20, 284, 14, 3, Ui.CARD);
        Ui.text(c, name.isEmpty() ? "Name..." : name, x + 14, y + 23, name.isEmpty() ? Ui.MUTED : Ui.TEXT);
        for (int i = 0; i < BUTTONS.length; i++) {
            int bx = x + 8 + i * 48;
            boolean hover = Ui.inside(mouseX, mouseY, bx, y + 38, 44, 14);
            Ui.round(c, bx, y + 38, 44, 14, 3, hover ? Ui.CARD_HOVER : Ui.CARD);
            String label = i == 3 && confirmDelete ? "Sure?" : BUTTONS[i];
            Ui.text(c, label, bx + (44 - Ui.width(label)) / 2, y + 41, Ui.TEXT);
        }
        for (int i = 0; i < rows() && page + i < presets.size(); i++) {
            String p = presets.get(page + i);
            int ry = y + 56 + i * 14;
            boolean hover = Ui.inside(mouseX, mouseY, x + 8, ry, 284, 13);
            Ui.round(c, x + 8, ry, 284, 13, 3, p.equals(selected) ? ColorMath.withAlpha(Ui.accent(), 0.4f) : hover ? Ui.CARD_HOVER : Ui.CARD);
            Ui.text(c, p, x + 14, ry + 2, Ui.TEXT);
        }
        Toast.render(c, width, height);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int x = left(), y = top();
        for (int i = 0; i < BUTTONS.length; i++) {
            if (Ui.inside(click.x(), click.y(), x + 8 + i * 48, y + 38, 44, 14)) {
                press(i);
                return true;
            }
        }
        for (int i = 0; i < rows() && page + i < presets.size(); i++) {
            if (Ui.inside(click.x(), click.y(), x + 8, y + 56 + i * 14, 284, 13)) {
                selected = presets.get(page + i);
                confirmDelete = false;
            }
        }
        return true;
    }

    private void press(int button) {
        if (button != 3) confirmDelete = false;
        try {
            switch (button) {
                case 0 -> {
                    String target = name.isBlank() ? selected : name;
                    Paths.PRESETS.save(target);
                    selected = PresetStore.cleanName(target);
                    Toast.show("Saved");
                }
                case 1 -> {
                    Paths.PRESETS.load(selected);
                    OverlayManager.reload();
                    Paths.saveConfig();
                    Toast.show("Loaded " + selected);
                }
                case 2 -> {
                    Paths.PRESETS.rename(selected, name);
                    selected = PresetStore.cleanName(name);
                }
                case 3 -> {
                    if (!confirmDelete) confirmDelete = !selected.isEmpty();
                    else {
                        Paths.PRESETS.delete(selected);
                        selected = "";
                        confirmDelete = false;
                    }
                }
                case 4 -> {
                    String chosen = PresetStore.cleanName(selected);
                    FileDialogs.save("Export preset", chosen + ".json", path -> {
                        try {
                            Paths.PRESETS.exportTo(chosen, path);
                            Toast.show("Exported");
                        } catch (IOException e) {
                            Toast.show("Export failed");
                        }
                    });
                }
                default -> FileDialogs.open("Import preset", path -> {
                    try {
                        selected = Paths.PRESETS.importFrom(path);
                        refresh();
                        Toast.show("Imported. Press Load to apply it");
                    } catch (IOException e) {
                        Toast.show("Could not import that file");
                    } catch (ConfigCodec.InvalidConfig e) {
                        Toast.show("Rejected: " + e.getMessage());
                    }
                }, "*.json");
            }
        } catch (ConfigCodec.InvalidConfig e) {
            Toast.show("Rejected: " + e.getMessage());
        } catch (IOException e) {
            Toast.show(e.getMessage() == null ? "File operation failed" : e.getMessage());
        }
        refresh();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        page = Math.max(0, Math.min(presets.size() - rows(), page - (int) Math.signum(vertical)));
        return true;
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (name.length() < 40) name += input.asString();
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.getKeycode() == GLFW.GLFW_KEY_BACKSPACE && !name.isEmpty()) {
            name = name.substring(0, name.length() - 1);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void close() { client.setScreen(parent); }
}
