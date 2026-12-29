package dev.nebula.visuals.render;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.compat.Paths;
import dev.nebula.visuals.config.Category;
import dev.nebula.visuals.config.Config;
import dev.nebula.visuals.config.Module;
import dev.nebula.visuals.config.Modules;
import dev.nebula.visuals.config.Setting;
import dev.nebula.visuals.hud.HudEditorScreen;
import dev.nebula.visuals.input.FileDialogs;
import dev.nebula.visuals.input.Keys;
import dev.nebula.visuals.layers.LayerEditorScreen;
import dev.nebula.visuals.overlay.OverlayManager;
import dev.nebula.visuals.presets.PresetScreen;
import dev.nebula.visuals.update.UpdateChecker;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleConsumer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.text.Text;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

/** Sidebar, search, module cards, favourites and a rotatable player preview. */
public final class ClickGuiScreen extends Screen {
    private record Hit(int x, int y, int w, int h, Runnable click, DoubleConsumer drag) {}

    private final Screen parent;
    private final List<Hit> hits = new ArrayList<>();
    private final Set<String> expanded = new HashSet<>();
    private final Set<Setting> openColors = new HashSet<>();
    private final Map<Module, Float> toggles = new HashMap<>();
    private final float[] hsv = new float[3];
    private Category category = Category.VISUALS;
    private Setting typing;
    private String query = "";
    private DoubleConsumer dragging;
    private boolean rotating;
    private float rotation = 25, scroll, maxScroll;
    private double mx, my, lastDragX;
    private long opened = System.currentTimeMillis(), closing, lastFrame = System.currentTimeMillis();
    private int clipTop, clipBottom;
    private int previewX, previewY, previewW, previewH;

    public ClickGuiScreen(Screen parent) {
        super(Text.literal("Nebula Visuals"));
        this.parent = parent;
    }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {}
    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        mx = mouseX;
        my = mouseY;
        long now = System.currentTimeMillis();
        float dt = now - lastFrame;
        lastFrame = now;
        float open = Ui.ease(opened);
        if (closing != 0) {
            open = 1 - Ui.ease(closing);
            if (open <= 0.001f) {
                client.setScreen(parent);
                return;
            }
        }
        hits.clear();
        Ui.alpha = 1;
        Ui.dim(c, this, 0.45f * open);
        Ui.alpha = open;

        int pw = Math.min(width - 8, 560), ph = Math.min(height - 8, 300);
        int px = (width - pw) / 2, py = (height - ph) / 2;
        c.getMatrices().pushMatrix();
        float s = 0.96f + 0.04f * open;
        c.getMatrices().translate(width / 2f, height / 2f);
        c.getMatrices().scale(s, s);
        c.getMatrices().translate(-width / 2f, -height / 2f);

        Ui.round(c, px, py, pw, ph, Ui.PANEL);
        int side = 84, right = pw >= 440 ? 112 : 0;
        sidebar(c, px, py, side, ph);
        int mainX = px + side + 4, mainW = pw - side - right - 8;
        search(c, mainX, py + 8, mainW);
        cards(c, mainX, py + 28, mainW, ph - 32, dt);
        previewW = 0;
        if (right > 0) rightPanel(c, px + pw - right, py + 8, right - 8, ph - 16);
        c.getMatrices().popMatrix();
        // entity rendering ignores the matrix stack, so draw it only once the panel has settled
        if (previewW > 0 && open >= 0.999f) preview(c);
        Ui.alpha = 1;
        Toast.render(c, width, height);
    }

    private void button(DrawContext c, String label, int x, int y, int w, int h, boolean selected, Runnable action) {
        boolean hover = Ui.inside(mx, my, x, y, w, h);
        Ui.round(c, x, y, w, h, 4, selected ? ColorMath.withAlpha(Ui.accent(), 0.4f) : hover ? Ui.CARD_HOVER : Ui.CARD);
        Ui.text(c, Ui.fit(label, w - 8), x + 6, y + (h - 8) / 2, selected || hover ? Ui.TEXT : Ui.MUTED);
        hits.add(new Hit(x, y, w, h, action, null));
    }

    private void sidebar(DrawContext c, int x, int y, int w, int h) {
        Ui.round(c, x + 8, y + 10, 8, 8, 2, Ui.accent());
        Ui.text(c, "Nebula", x + 20, y + 10, Ui.TEXT);
        int cy = y + 28;
        for (Category cat : Category.values()) {
            String count = Integer.toString(Modules.in(cat).size());
            button(c, cat.label, x + 4, cy, w - 8, 16, cat == category && query.isEmpty(), () -> {
                category = cat;
                query = "";
                scroll = 0;
            });
            c.drawTexture(RenderPipelines.GUI_TEXTURED, NebulaClient.id("textures/icon/" + cat.name().toLowerCase(java.util.Locale.ROOT) + ".png"),
                    x + w - 26 - Ui.width(count), cy + 4, 0, 0, 8, 8, 16, 16, 16, 16, ColorMath.fade(Ui.MUTED, Ui.alpha));
            Ui.text(c, count, x + w - 10 - Ui.width(count), cy + 4, Ui.MUTED);
            cy += 18;
        }
        int by = y + h - 40;
        button(c, "HUD editor", x + 4, by, w - 8, 16, false, () -> client.setScreen(new HudEditorScreen(this)));
        button(c, "Overlays", x + 4, by + 18, w - 8, 16, false, () -> client.setScreen(new LayerEditorScreen()));
    }

    private void search(DrawContext c, int x, int y, int w) {
        Ui.round(c, x, y, w, 16, 4, Ui.CARD);
        boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
        Ui.text(c, query.isEmpty() ? "Search modules..." : query + (caret ? "_" : ""), x + 6, y + 4, query.isEmpty() ? Ui.MUTED : Ui.TEXT);
    }

    private void cards(DrawContext c, int x, int y, int w, int h, float dt) {
        clipTop = y;
        clipBottom = y + h;
        c.enableScissor(x, y, x + w, y + h);
        int cy = y - (int) scroll;
        for (Module m : Modules.ALL) {
            if (query.isEmpty() ? m.category != category : !m.matches(query)) continue;
            boolean isOpen = expanded.contains(m.id);
            int ch = 30;
            if (isOpen) {
                ch += 16; // reset row
                for (Setting set : m.settings) ch += height(set);
                if (actions(m)) ch += 16;
            }
            if (cy + ch >= clipTop && cy < clipBottom) card(c, m, x, cy, w, ch, isOpen, dt);
            cy += ch + 4;
        }
        if (category == Category.LARP && query.isEmpty()) {
            clippedButton(c, "LARP MODE: turn everything on", x, cy, w, 16, () -> {
                Modules.larpMode();
                Toast.show("Larp mode on. Press F5.");
            });
            cy += 20;
        }
        if (category == Category.CONFIG && query.isEmpty()) {
            clippedButton(c, "Presets...", x, cy, w, 16, () -> client.setScreen(new PresetScreen(this)));
            clippedButton(c, "Reset everything", x, cy + 20, w, 16, () -> {
                Config.resetAll();
                OverlayManager.reload();
                Toast.show("All settings reset");
            });
            cy += 40;
        }
        c.disableScissor();
        maxScroll = Math.max(0, cy + scroll - y - h);
        scroll = Math.min(scroll, maxScroll);
    }

    /** Buttons inside the scrolling list only react where they are visible. */
    private void clippedButton(DrawContext c, String label, int x, int y, int w, int h, Runnable action) {
        button(c, label, x, y, w, h, false, action);
        clip();
    }

    /** Trims the most recent hit box to the list viewport. */
    private void clip() {
        Hit hit = hits.remove(hits.size() - 1);
        int top = Math.max(hit.y, clipTop), bottom = Math.min(hit.y + hit.h, clipBottom);
        if (bottom > top) hits.add(new Hit(hit.x, top, hit.w, bottom - top, hit.click, hit.drag));
    }

    private void add(int x, int y, int w, int h, Runnable click, DoubleConsumer drag) {
        hits.add(new Hit(x, y, w, h, click, drag));
        clip();
    }

    private void card(DrawContext c, Module m, int x, int y, int w, int h, boolean isOpen, float dt) {
        boolean hover = Ui.inside(mx, my, x, y, w, 30) && my >= clipTop && my < clipBottom;
        Ui.round(c, x, y, w, h, hover ? Ui.CARD_HOVER : Ui.CARD);
        if (m.enabled) Ui.fill(c, x, y + 8, 2, 14, Ui.accent());
        Ui.text(c, m.name, x + 8, y + 5, Ui.TEXT);
        Ui.text(c, Ui.fit(m.description, w - 76), x + 8, y + 17, Ui.MUTED);
        add(x, y, w, 30, () -> {
            if (!expanded.remove(m.id)) expanded.add(m.id);
        }, null);
        Ui.text(c, isOpen ? "v" : ">", x + w - 14, y + 11, Ui.MUTED);
        Ui.text(c, "*", x + w - 56, y + 11, m.favorite ? Ui.accent() : Ui.LINE);
        add(x + w - 60, y + 6, 14, 18, () -> m.favorite = !m.favorite, null);
        toggle(c, m, x + w - 42, y + 10, dt);

        if (!isOpen) return;
        int sy = y + 30;
        for (Setting set : m.settings) {
            setting(c, set, x + 8, sy, w - 16);
            sy += height(set);
        }
        if (actions(m)) {
            actions(c, m, x + 8, sy, w - 16);
            sy += 16;
        }
        clippedButton(c, "Reset module", x + 8, sy, 72, 14, () -> {
            m.reset();
            if (m == Modules.overlays) OverlayManager.reload();
        });
    }

    private void toggle(DrawContext c, Module m, int x, int y, float dt) {
        float target = m.enabled ? 1 : 0;
        float t = toggles.getOrDefault(m, target);
        int ms = Modules.animate.on() ? Modules.toggleMs.i() : 0;
        float step = ms <= 0 ? 1 : dt / ms;
        t = t < target ? Math.min(target, t + step) : Math.max(target, t - step);
        toggles.put(m, t);
        Ui.round(c, x, y, 20, 10, 5, ColorMath.mix(Ui.LINE, Ui.accent(), t));
        Ui.round(c, x + 1 + Math.round(10 * t), y + 1, 8, 8, 4, Ui.TEXT);
        add(x - 2, y - 4, 24, 18, () -> m.enabled = !m.enabled, null);
    }

    private int height(Setting s) { return s.type == Setting.Type.COLOR && openColors.contains(s) ? 62 : 14; }

    private void setting(DrawContext c, Setting s, int x, int y, int w) {
        Ui.text(c, Ui.fit(s.label, w / 2), x, y + 3, Ui.MUTED);
        int cx = x + w / 2, cw = w / 2;
        switch (s.type) {
            case BOOL -> {
                Ui.round(c, x + w - 10, y + 2, 10, 10, 2, s.on() ? Ui.accent() : Ui.LINE);
                add(cx, y, cw, 14, () -> s.num = s.on() ? 0 : 1, null);
            }
            case NUMBER -> {
                float t = (float) ((s.num - s.min) / (s.max - s.min));
                slider(c, cx, y, cw - 32, t, Ui.accent(), v -> s.set(s.min + v * (s.max - s.min)));
                String value = s.step >= 1 ? Integer.toString(s.i()) : String.format("%.2f", s.num);
                Ui.text(c, value, x + w - Ui.width(value), y + 3, Ui.TEXT);
            }
            case CHOICE -> button(c, s.text, cx, y, cw, 13, false, s::cycle);
            case COLOR -> {
                Ui.round(c, x + w - 24, y + 2, 24, 10, 3, s.argb());
                add(cx, y, cw, 14, () -> {
                    if (!openColors.remove(s)) openColors.add(s);
                }, null);
                if (openColors.contains(s)) picker(c, s, x, y + 14, w);
            }
            case TEXT -> {
                boolean file = s == Modules.nebulaFile || s == Modules.fakeSkin;
                boolean focus = typing == s;
                String shown = focus ? s.text + (System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "")
                        : s.text.isEmpty() ? (file ? "Choose file..." : "Click to type") : s.text;
                button(c, shown, cx, y, cw, 13, focus, () -> {
                    if (file) FileDialogs.open(s.label, p -> s.text = p.toAbsolutePath().toString(), "*.png", "*.jpg", "*.jpeg");
                    else typing = s;
                });
            }
        }
        if (s.type == Setting.Type.CHOICE || s.type == Setting.Type.TEXT) clip();
    }

    /** Hue, saturation, brightness and alpha sliders. */
    private void picker(DrawContext c, Setting s, int x, int y, int w) {
        ColorMath.toHsv(s.argb(), hsv);
        float h = hsv[0], sat = hsv[1], val = hsv[2];
        int a = s.argb() >>> 24;
        String[] labels = {"Hue", "Saturation", "Brightness", "Alpha"};
        float[] values = {h, sat, val, a / 255f};
        for (int i = 0; i < 4; i++) {
            int channel = i;
            Ui.text(c, labels[i], x + 8, y + i * 12 + 2, Ui.MUTED);
            slider(c, x + 72, y + i * 12, w - 76, values[i], s.argb() | 0xFF000000, v -> {
                float[] now = {h, sat, val};
                int alphaNow = a;
                if (channel == 3) alphaNow = Math.round((float) v * 255);
                else now[channel] = channel == 0 ? Math.min(0.999f, (float) v) : (float) v;
                s.num = ColorMath.hsv(now[0], now[1], now[2], alphaNow) & 0xFFFFFFFFL;
            });
        }
    }

    private void slider(DrawContext c, int x, int y, int w, float t, int color, DoubleConsumer set) {
        t = Math.max(0, Math.min(1, t));
        Ui.round(c, x, y + 5, w, 3, 1, Ui.LINE);
        Ui.round(c, x, y + 5, Math.round(w * t), 3, 1, color);
        Ui.round(c, x + Math.round((w - 6) * t), y + 3, 6, 6, 3, Ui.TEXT);
        DoubleConsumer drag = mouse -> set.accept(Math.max(0, Math.min(1, (mouse - x) / w)));
        add(x, y, w, 12, null, drag);
    }

    private static boolean actions(Module m) { return m == Modules.updates || m == Modules.sky || m == Modules.overlays; }

    private void actions(DrawContext c, Module m, int x, int y, int w) {
        if (m == Modules.updates) {
            clippedButton(c, "Check now", x, y, 72, 14, () -> UpdateChecker.check(true));
        } else if (m == Modules.overlays) {
            clippedButton(c, "Edit overlays", x, y, 80, 14, () -> client.setScreen(new LayerEditorScreen()));
            clippedButton(c, "Reload files", x + 84, y, 72, 14, OverlayManager::reload);
        } else if (client.world != null) {
            String dim = client.world.getRegistryKey().getValue().toString();
            boolean off = List.of(Modules.skyExcluded.text.split(",")).contains(dim);
            clippedButton(c, (off ? "Enable in " : "Disable in ") + dim, x, y, w, 14, () -> {
                List<String> ids = new ArrayList<>(List.of(Modules.skyExcluded.text.split(",")));
                if (!ids.remove(dim)) ids.add(dim);
                ids.removeIf(String::isEmpty);
                Modules.skyExcluded.text = String.join(",", ids);
            });
        }
    }

    private void rightPanel(DrawContext c, int x, int y, int w, int h) {
        int previewHeight = client.player != null ? Math.min(130, h / 2) : 0;
        if (previewHeight > 0) {
            previewX = x;
            previewY = y;
            previewW = w;
            previewH = previewHeight;
            Ui.round(c, x, y, w, previewHeight, Ui.CARD);
        }
        int cy = y + previewHeight + (previewHeight > 0 ? 8 : 0);
        Ui.text(c, "Favorites", x + 2, cy, Ui.TEXT);
        cy += 12;
        boolean any = false;
        for (Module m : Modules.ALL) {
            if (!m.favorite || cy + 14 > y + h) continue;
            any = true;
            button(c, m.name, x, cy, w, 13, m.enabled, () -> m.enabled = !m.enabled);
            cy += 15;
        }
        if (!any) Ui.text(c, "Star a module (*)", x + 2, cy, Ui.MUTED);
    }

    /** The real player renderer, so skin and wings match the game. */
    private void preview(DrawContext c) {
        if (client.player == null) return;
        EntityRenderState state = client.getEntityRenderDispatcher().getAndUpdateRenderState(client.player, 1f);
        state.light = 0xF000F0;
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState living) {
            living.bodyYaw = 180 + rotation;
            living.relativeHeadYaw = 0;
            living.pitch = 0;
        }
        float size = previewH / 2.8f;
        c.addEntity(state, size, new Vector3f(0, state.height / 2f + 0.08f, 0), new Quaternionf().rotateZ((float) Math.PI),
                null, previewX, previewY, previewX + previewW, previewY + previewH);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing != 0) return true;
        typing = null;
        if (previewW > 0 && Ui.inside(click.x(), click.y(), previewX, previewY, previewW, previewH)) {
            rotating = true;
            lastDragX = click.x();
            return true;
        }
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!Ui.inside(click.x(), click.y(), h.x, h.y, h.w, h.h)) continue;
            if (h.drag != null) {
                dragging = h.drag;
                h.drag.accept(click.x());
            } else h.click.run();
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (rotating) {
            rotation += (float) (click.x() - lastDragX) * 2;
            lastDragX = click.x();
        } else if (dragging != null) dragging.accept(click.x());
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        rotating = false;
        dragging = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (float) vertical * 16));
        return true;
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (typing != null) {
            if (typing.text.length() < 64) typing.text += input.asString();
        } else if (query.length() < 24) {
            query += input.asString();
            scroll = 0;
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (typing != null) {
            int code = input.getKeycode();
            if (code == GLFW.GLFW_KEY_BACKSPACE && !typing.text.isEmpty()) typing.text = typing.text.substring(0, typing.text.length() - 1);
            else if (code == GLFW.GLFW_KEY_ENTER || code == GLFW.GLFW_KEY_ESCAPE) typing = null;
            else if (code == GLFW.GLFW_KEY_V && (org.lwjgl.glfw.GLFW.glfwGetKey(client.getWindow().getHandle(), GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                    || org.lwjgl.glfw.GLFW.glfwGetKey(client.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS)) {
                String paste = typing.text + client.keyboard.getClipboard().strip();
                typing.text = paste.substring(0, Math.min(64, paste.length()));
            }
            return true;
        }
        if (input.getKeycode() == GLFW.GLFW_KEY_BACKSPACE) {
            if (!query.isEmpty()) query = query.substring(0, query.length() - 1);
        } else if (Keys.gui.matchesKey(input)) {
            close();
        } else if (Keys.panic.matchesKey(input)) {
            Keys.togglePanic();
            Toast.show(NebulaClient.panic ? "Panic: vanilla visuals" : "Visuals restored");
        } else return super.keyPressed(input);
        return true;
    }

    @Override
    public void close() {
        Paths.saveConfig();
        if (closing == 0) closing = System.currentTimeMillis();
    }
}
