package dev.nebula.visuals.hud;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.config.Category;
import dev.nebula.visuals.config.Config;
import dev.nebula.visuals.config.Module;
import dev.nebula.visuals.config.Modules;
import dev.nebula.visuals.input.Keys;
import dev.nebula.visuals.layers.Layer;
import dev.nebula.visuals.overlay.OverlayManager;
import dev.nebula.visuals.render.ColorMath;
import dev.nebula.visuals.render.Toast;
import dev.nebula.visuals.render.Ui;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

public final class HudRenderer {
    private HudRenderer() {}

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final CpsCounter left = new CpsCounter(), right = new CpsCounter();
    private static boolean leftDown, rightDown;

    // text rebuilt once a second, never per frame
    private static long refreshed;
    private static String infoText = "", cpsText = "0 | 0 CPS", leftCps = "0 CPS", rightCps = "0 CPS", countText = "";
    private static final List<String> activeNames = new ArrayList<>();
    private static final String[] durability = {"", "", "", ""};

    /** Last drawn size of each element before scaling; the editor uses these for hit boxes. */
    public static final int[][] size = new int[HudElementId.values().length][2];

    public static Module module(HudElementId id) {
        return switch (id) {
            case KEYSTROKES -> Modules.keystrokes;
            case KEYBINDS -> Modules.keybinds;
            case MODULE_LIST -> Modules.moduleList;
            case ARMOR -> Modules.armor;
            case CPS -> Modules.cps;
            case INFO -> Modules.info;
            case BANNER -> Modules.banner;
            case SPEED -> Modules.speedo;
        };
    }

    public static void render(DrawContext c, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        OverlayManager.beginFrame(); // upload budget for overlays and the sky image
        if (!NebulaClient.panic && !mc.options.hudHidden) {
            long now = System.currentTimeMillis();
            trackClicks(mc.options, now);
            if (now - refreshed >= 1000) refresh(mc, now);
            effects(c, mc, w, h);
            if (!NebulaClient.overlaysHidden && Modules.overlays.enabled) overlays(c, w, h, now);
            // the editor draws the elements itself
            if (!(mc.currentScreen instanceof HudEditorScreen)) {
                for (HudElementId id : HudElementId.values()) if (module(id).enabled) element(c, mc, id, w, h);
            }
        }
        if (mc.currentScreen == null) Toast.render(c, w, h);
    }

    private static void trackClicks(GameOptions o, long now) {
        boolean l = o.attackKey.isPressed(), r = o.useKey.isPressed();
        if (l && !leftDown) left.click(now);
        if (r && !rightDown) right.click(now);
        leftDown = l;
        rightDown = r;
    }

    private static void refresh(MinecraftClient mc, long now) {
        refreshed = now;
        int ping = 0;
        if (mc.getNetworkHandler() != null && mc.player != null) {
            var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null) ping = entry.getLatency();
        }
        String server = mc.getCurrentServerEntry() == null ? "singleplayer" : mc.getCurrentServerEntry().address;
        infoText = mc.getSession().getUsername() + "   " + server + "   " + mc.getCurrentFps() + " fps   "
                + ping + " ms   " + LocalTime.now().format(CLOCK);
        int l = left.cps(now), r = right.cps(now);
        cpsText = l + " | " + r + " CPS";
        leftCps = l + " CPS";
        rightCps = r + " CPS";
        activeNames.clear();
        // only the effects: HUD pieces are already visible on screen
        int effects = 0, on = 0;
        for (Module m : Modules.ALL) {
            if (m.category == Category.HUD || m.category == Category.CONFIG) continue;
            effects++;
            if (!m.enabled) continue;
            on++;
            if (activeNames.size() < 10) activeNames.add(m.name);
        }
        countText = on + " / " + effects + " effects";
        if (mc.player != null) {
            for (int i = 0; i < ARMOR.length; i++) {
                ItemStack s = mc.player.getEquippedStack(ARMOR[i]);
                durability[i] = s.isEmpty() ? "-" : s.isDamageable() ? (s.getMaxDamage() - s.getDamage()) * 100 / s.getMaxDamage() + "%" : "";
            }
        }
    }

    private static void effects(DrawContext c, MinecraftClient mc, int w, int h) {
        if (Modules.tint.enabled && mc.world != null) {
            c.fill(0, 0, w, h, ColorMath.timeTint(mc.world.getTimeOfDay(), Modules.tintStrength.f()));
        }
        if (Modules.vignette.enabled) {
            float strength = Modules.vignetteStrength.f();
            int color = Modules.vignetteColor.argb();
            int steps = 12, band = Math.max(1, Math.min(w, h) / 48);
            for (int i = 0; i < steps; i++) {
                float t = 1 - i / (float) steps;
                int col = ColorMath.withAlpha(color, strength * t * t);
                int o = i * band, n = o + band;
                c.fill(o, o, w - o, n, col);
                c.fill(o, h - n, w - o, h - o, col);
                c.fill(o, n, n, h - n, col);
                c.fill(w - n, n, w - o, h - n, col);
            }
        }
    }

    private static void overlays(DrawContext c, int w, int h, long now) {
        List<Layer> layers = Config.layers.layers;
        for (int i = 0, n = layers.size(); i < n; i++) {
            Layer layer = layers.get(i);
            if (!layer.disabled) overlay(c, layer, w, h, now);
        }
    }

    /** Draws one layer. Returns false while it is still loading or failed. */
    public static boolean overlay(DrawContext c, Layer layer, int screenW, int screenH, long now) {
        OverlayManager.Loaded l = OverlayManager.get(layer);
        if (!l.ready()) return false;
        int dh = Math.max(1, Math.round(layer.size * screenH));
        int dw = Math.max(1, Math.round(dh * l.width / (float) l.height));
        int x = Math.round(layer.x * screenW - dw / 2f), y = Math.round(layer.y * screenH - dh / 2f);
        c.drawTexture(RenderPipelines.GUI_TEXTURED, l.frame(layer.paused, now), x, y, 0, 0, dw, dh,
                l.width, l.height, l.width, l.height, ColorMath.withAlpha(0xFFFFFF, layer.opacity));
        return true;
    }

    public static void element(DrawContext c, MinecraftClient mc, HudElementId id, int screenW, int screenH) {
        HudPos p = Config.hud.get(id);
        int[] s = size[id.ordinal()];
        measure(mc, id, s);
        int w = Math.round(s[0] * p.scale), h = Math.round(s[1] * p.scale);
        float old = Ui.alpha;
        Ui.alpha = p.opacity;
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(Snapping.toPixels(p.x, w, screenW), Snapping.toPixels(p.y, h, screenH));
        c.getMatrices().scale(p.scale, p.scale);
        switch (id) {
            case KEYSTROKES -> keystrokes(c, mc.options);
            case KEYBINDS -> keybinds(c, mc.options, s[0]);
            case MODULE_LIST -> moduleList(c, s[0], s[1]);
            case ARMOR -> armor(c, mc);
            case CPS -> pill(c, cpsText, s[0]);
            case BANNER -> banner(c);
            case SPEED -> speed(c);
            case INFO -> {
                Ui.round(c, 0, 0, 16, 16, Ui.PANEL);
                Ui.round(c, 4, 4, 8, 8, 2, Ui.accent());
                Ui.round(c, 20, 0, s[0] - 20, 16, Ui.PANEL);
                Ui.text(c, infoText, 26, 4, Ui.TEXT);
            }
        }
        c.getMatrices().popMatrix();
        Ui.alpha = old;
    }

    private static void measure(MinecraftClient mc, HudElementId id, int[] s) {
        switch (id) {
            case KEYSTROKES -> { s[0] = 68; s[1] = 76; }
            case KEYBINDS -> { s[0] = 104; s[1] = 16 + 4 * 12 + 4; }
            case MODULE_LIST -> {
                int w = Ui.width(countText);
                for (int i = 0; i < activeNames.size(); i++) w = Math.max(w, Ui.width(activeNames.get(i)));
                s[0] = w + 16; s[1] = 16 + activeNames.size() * 12 + 4;
            }
            case ARMOR -> { s[0] = 4 * 28 + 4; s[1] = 32; }
            case CPS -> { s[0] = Ui.width(cpsText) + 12; s[1] = 16; }
            case BANNER -> { s[0] = Ui.width(Modules.bannerText.text) * 3 + 12; s[1] = 34; }
            case SPEED -> { s[0] = 74; s[1] = 34; }
            case INFO -> { s[0] = Ui.width(infoText) + 32; s[1] = 16; }
        }
    }

    /** Triple-size text with a soft halo made of faded copies. */
    private static void banner(DrawContext c) {
        float time = System.currentTimeMillis() % 100_000L / 1000f;
        int color = Modules.bannerRainbow.on() ? ColorMath.hsv(time * 0.2f % 1, 0.7f, 1, 255) : Modules.bannerColor.argb() | 0xFF000000;
        float pulse = 0.8f + 0.2f * (float) Math.sin(time * 4);
        String text = Modules.bannerText.text;
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(6, 5);
        c.getMatrices().scale(3, 3);
        for (int ring = 2; ring >= 1; ring--) {
            int halo = ColorMath.fade(color, (ring == 2 ? 0.14f : 0.35f) * pulse);
            for (int i = 0; i < 8; i++) {
                c.getMatrices().pushMatrix();
                c.getMatrices().translate((float) Math.cos(i * 0.785f) * ring * 0.55f, (float) Math.sin(i * 0.785f) * ring * 0.55f);
                Ui.text(c, text, 0, 0, halo);
                c.getMatrices().popMatrix();
            }
        }
        Ui.text(c, text, 0, 0, ColorMath.mix(0xFFFFFFFF, color, 0.15f));
        c.getMatrices().popMatrix();
    }

    private static void speed(DrawContext c) {
        Ui.round(c, 0, 0, 74, 34, Ui.PANEL);
        double kmh = dev.nebula.visuals.larp.LarpState.speed() * 3.6;
        Ui.text(c, Math.round(kmh) + " km/h", 8, 8, Ui.TEXT);
        Ui.round(c, 8, 22, 58, 5, 2, Ui.CARD);
        Ui.round(c, 8, 22, (int) Math.round(58 * Math.min(1, kmh / 40)), 5, 2, Ui.accent());
    }

    private static void pill(DrawContext c, String text, int w) {
        Ui.round(c, 0, 0, w, 16, Ui.PANEL);
        Ui.text(c, text, 6, 4, Ui.TEXT);
    }

    private static void key(DrawContext c, String label, int x, int y, int w, int h, boolean down) {
        Ui.round(c, x, y, w, h, 3, down ? Ui.accent() : Ui.CARD);
        Ui.text(c, label, x + (w - Ui.width(label)) / 2, y + (h - 8) / 2, down ? Ui.TEXT : Ui.MUTED);
    }

    private static void keystrokes(DrawContext c, GameOptions o) {
        Ui.round(c, 0, 0, 68, 76, Ui.PANEL);
        key(c, "W", 24, 4, 20, 16, o.forwardKey.isPressed());
        key(c, "A", 4, 22, 18, 16, o.leftKey.isPressed());
        key(c, "S", 24, 22, 20, 16, o.backKey.isPressed());
        key(c, "D", 46, 22, 18, 16, o.rightKey.isPressed());
        mouse(c, "LMB", leftCps, 4, o.attackKey.isPressed());
        mouse(c, "RMB", rightCps, 35, o.useKey.isPressed());
        Ui.round(c, 4, 64, 60, 8, 3, o.jumpKey.isPressed() ? Ui.accent() : Ui.CARD);
        Ui.fill(c, 26, 67, 16, 2, Ui.TEXT);
    }

    private static void mouse(DrawContext c, String label, String cps, int x, boolean down) {
        Ui.round(c, x, 40, 29, 22, 3, down ? Ui.accent() : Ui.CARD);
        Ui.text(c, label, x + (29 - Ui.width(label)) / 2, 42, Ui.TEXT);
        Ui.text(c, cps, x + (29 - Ui.width(cps)) / 2, 52, Ui.MUTED);
    }

    /** This mod's own keys, which are the ones the player needs to remember. */
    private static void keybinds(DrawContext c, GameOptions o, int w) {
        Ui.round(c, 0, 0, w, 16 + 4 * 12 + 4, Ui.PANEL);
        Ui.text(c, "KeyBinds", 6, 4, Ui.TEXT);
        Ui.round(c, w - 14, 5, 8, 6, 2, Ui.accent());
        row(c, "Menu", Keys.gui, 16, w);
        row(c, "Editor", Keys.editor, 28, w);
        row(c, "Overlays", Keys.toggleOverlays, 40, w);
        row(c, "Panic", Keys.panic, 52, w);
    }

    private static void row(DrawContext c, String name, KeyBinding key, int y, int w) {
        boolean down = key.isPressed();
        if (down) Ui.round(c, 2, y - 1, w - 4, 12, 3, ColorMath.withAlpha(Ui.accent(), 0.35f));
        Ui.text(c, name, 6, y + 1, down ? Ui.TEXT : Ui.MUTED);
        String bound = key.getBoundKeyLocalizedText().getString();
        Ui.text(c, bound, w - 6 - Ui.width(bound), y + 1, Ui.TEXT);
    }

    private static void moduleList(DrawContext c, int w, int h) {
        Ui.round(c, 0, 0, w, h, Ui.PANEL);
        Ui.text(c, countText, 8, 4, Ui.MUTED);
        for (int i = 0; i < activeNames.size(); i++) {
            Ui.fill(c, 3, 17 + i * 12, 2, 8, Ui.accent());
            Ui.text(c, activeNames.get(i), 8, 17 + i * 12, Ui.TEXT);
        }
    }

    private static void armor(DrawContext c, MinecraftClient mc) {
        Ui.round(c, 0, 0, 4 * 28 + 4, 32, Ui.PANEL);
        for (int i = 0; i < ARMOR.length; i++) {
            ItemStack s = mc.player == null ? ItemStack.EMPTY : mc.player.getEquippedStack(ARMOR[i]);
            if (!s.isEmpty()) c.drawItem(s, 8 + i * 28, 3);
            Ui.text(c, durability[i], 4 + i * 28 + (28 - Ui.width(durability[i])) / 2, 21, Ui.MUTED);
        }
    }
}
