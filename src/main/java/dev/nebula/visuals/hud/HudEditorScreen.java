package dev.nebula.visuals.hud;

import dev.nebula.visuals.compat.Paths;
import dev.nebula.visuals.config.Config;
import dev.nebula.visuals.config.Modules;
import dev.nebula.visuals.render.ColorMath;
import dev.nebula.visuals.render.Ui;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class HudEditorScreen extends Screen {
    private final Screen parent;
    private HudElementId selected;
    private boolean dragging;
    private int grabX, grabY;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("HUD editor"));
        this.parent = parent;
    }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {}

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        Ui.alpha = 1;
        Ui.dim(c, this, 0.45f);
        if (Modules.grid.on()) {
            int line = 0x14FFFFFF;
            for (int x = Snapping.GRID * 2; x < width; x += Snapping.GRID * 2) c.fill(x, 0, x + 1, height, line);
            for (int y = Snapping.GRID * 2; y < height; y += Snapping.GRID * 2) c.fill(0, y, width, y + 1, line);
            c.fill(width / 2, 0, width / 2 + 1, height, 0x40FFFFFF);
            c.fill(0, height / 2, width, height / 2 + 1, 0x40FFFFFF);
        }
        for (HudElementId id : HudElementId.values()) {
            if (!HudRenderer.module(id).enabled) continue;
            HudRenderer.element(c, client, id, width, height);
            if (id == selected) outline(c, x(id), y(id), w(id), h(id));
        }
        String help = "Drag to move   Scroll: scale   Shift+scroll: opacity   Arrows: nudge   G: grid   R: reset";
        Ui.text(c, Ui.fit(help, width - 16), 8, height - 36, Ui.MUTED);
        if (selected != null) {
            HudPos p = Config.hud.get(selected);
            Ui.text(c, selected.label + "  " + Math.round(p.scale * 100) + "%  opacity " + Math.round(p.opacity * 100) + "%", 8, height - 48, Ui.TEXT);
        }
    }

    private void outline(DrawContext c, int x, int y, int w, int h) {
        int col = ColorMath.withAlpha(Ui.accent(), 1);
        c.fill(x - 1, y - 1, x + w + 1, y, col);
        c.fill(x - 1, y + h, x + w + 1, y + h + 1, col);
        c.fill(x - 1, y, x, y + h, col);
        c.fill(x + w, y, x + w + 1, y + h, col);
    }

    private int w(HudElementId id) { return Math.round(HudRenderer.size[id.ordinal()][0] * Config.hud.get(id).scale); }
    private int h(HudElementId id) { return Math.round(HudRenderer.size[id.ordinal()][1] * Config.hud.get(id).scale); }
    private int x(HudElementId id) { return Snapping.toPixels(Config.hud.get(id).x, w(id), width); }
    private int y(HudElementId id) { return Snapping.toPixels(Config.hud.get(id).y, h(id), height); }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        selected = null;
        for (HudElementId id : HudElementId.values()) {
            if (HudRenderer.module(id).enabled && Ui.inside(click.x(), click.y(), x(id), y(id), w(id), h(id))) {
                selected = id;
                grabX = (int) click.x() - x(id);
                grabY = (int) click.y() - y(id);
            }
        }
        if (selected != null && click.button() == 1) Config.hud.get(selected).reset(selected);
        dragging = selected != null && click.button() == 0;
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (!dragging) return false;
        place((int) click.x() - grabX, (int) click.y() - grabY, !click.hasShift());
        return true;
    }

    private void place(int px, int py, boolean snap) {
        int w = w(selected), h = h(selected);
        if (snap) {
            px = Snapping.snap(px, w, width, Modules.grid.on());
            py = Snapping.snap(py, h, height, Modules.grid.on());
        }
        HudPos p = Config.hud.get(selected);
        p.x = Snapping.toFraction(px, w, width);
        p.y = Snapping.toFraction(py, h, height);
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (selected == null) return false;
        HudPos p = Config.hud.get(selected);
        boolean shift = client.isShiftPressed();
        double amount = vertical != 0 ? vertical : horizontal;
        if (shift) p.opacity += (float) Math.signum(amount) * 0.05f;
        else p.scale += (float) Math.signum(amount) * 0.05f;
        p.sanitize();
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.getKeycode();
        if (key == GLFW.GLFW_KEY_G) Modules.grid.num = Modules.grid.on() ? 0 : 1;
        else if (selected != null && key == GLFW.GLFW_KEY_R) Config.hud.get(selected).reset(selected);
        else if (selected != null && key >= GLFW.GLFW_KEY_RIGHT && key <= GLFW.GLFW_KEY_UP) {
            int step = input.hasShift() ? 10 : 1;
            int dx = key == GLFW.GLFW_KEY_RIGHT ? step : key == GLFW.GLFW_KEY_LEFT ? -step : 0;
            int dy = key == GLFW.GLFW_KEY_DOWN ? step : key == GLFW.GLFW_KEY_UP ? -step : 0;
            place(x(selected) + dx, y(selected) + dy, false);
        } else return super.keyPressed(input);
        return true;
    }

    @Override
    public void close() {
        Paths.saveConfig();
        client.setScreen(parent);
    }
}
