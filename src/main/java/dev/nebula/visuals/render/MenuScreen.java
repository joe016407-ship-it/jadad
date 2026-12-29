package dev.nebula.visuals.render;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.config.Modules;
import dev.nebula.visuals.overlay.OverlayManager;
import java.util.function.Supplier;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.client.realms.gui.screen.RealmsMainScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Text-only title screen with the signed-in account and skin head. */
public final class MenuScreen extends Screen {
    private static final String[] ENTRIES = {"Singleplayer", "Multiplayer", "Minecraft Realms", "Settings", "Client", "Quit"};
    private final float[] hover = new float[ENTRIES.length];
    private Supplier<SkinTextures> skin;
    private long lastFrame = System.currentTimeMillis();

    public MenuScreen() { super(Text.literal("Nebula Visuals menu")); }

    @Override
    protected void init() { skin = client.getSkinProvider().supplySkinTextures(client.getGameProfile(), false); }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        c.fill(0, 0, width, height, 0xFF0B0B0D);
        if (Modules.menuUseSky.on() && !Modules.nebulaFile.text.isEmpty()) {
            OverlayManager.beginFrame();
            OverlayManager.Loaded l = OverlayManager.get(Modules.nebulaFile.text);
            if (l.ready()) {
                float s = Math.max(width / (float) l.width, height / (float) l.height);
                int w = (int) Math.ceil(l.width * s), h = (int) Math.ceil(l.height * s);
                c.drawTexture(RenderPipelines.GUI_TEXTURED, l.frame(false, System.currentTimeMillis()),
                        (width - w) / 2, (height - h) / 2, 0, 0, w, h, l.width, l.height, l.width, l.height, 0xFFFFFFFF);
                c.fill(0, 0, width, height, 0x80000000);
                return;
            }
        }
        // slow drifting waves and faint sparkles at both sides
        float t = System.currentTimeMillis() % 1_000_000L / 1000f;
        for (int y = 0; y < height; y += 2) {
            float wave = (float) Math.sin(y * 0.02f + t * 0.3f) * 12;
            for (int band = 0; band < 4; band++) {
                int x = (int) (width * 0.04f * (band + 1) + wave);
                c.fill(x, y, x + 10, y + 2, 0x06FFFFFF);
                c.fill(width - x - 10, y, width - x, y + 2, 0x06FFFFFF);
            }
        }
        for (int i = 0; i < 24; i++) {
            int x = (i % 2 == 0 ? (i * 37) % (width / 4 + 1) : width - 1 - (i * 53) % (width / 4 + 1));
            int y = (i * 97) % height;
            int a = (int) (40 + 30 * Math.sin(t + i));
            c.fill(x - 2, y, x + 3, y + 1, a << 24 | 0xFFFFFF);
            c.fill(x, y - 2, x + 1, y + 3, a << 24 | 0xFFFFFF);
        }
    }

    private int top() { return Math.max(48, height / 2 - 40); }
    private int entryY(int i) { return top() + (i < 3 ? i * 18 : 62); }
    private int entryW(int i) { return i < 3 ? 120 : Ui.width(ENTRIES[i]) + 12; }
    private int entryX(int i) {
        if (i < 3) return width / 2 - 60;
        int x = width / 2 - (entryW(3) + entryW(4) + entryW(5) + 16) / 2;
        for (int k = 3; k < i; k++) x += entryW(k) + 8;
        return x;
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float step = Modules.animate.on() ? (now - lastFrame) / 100f : 1;
        lastFrame = now;
        Ui.alpha = 1;
        String title = "Nebula Visuals";
        int tx = (width - Ui.width(title)) / 2, ty = entryY(0) - 30;
        Ui.round(c, tx - 14, ty, 8, 8, 2, Ui.accent());
        Ui.text(c, title, tx, ty, Ui.TEXT);
        for (int i = 0; i < ENTRIES.length; i++) {
            int x = entryX(i), y = entryY(i), w = entryW(i);
            boolean over = Ui.inside(mouseX, mouseY, x, y - 4, w, 16);
            hover[i] = Math.max(0, Math.min(1, hover[i] + (over ? step : -step)));
            if (hover[i] > 0) Ui.round(c, x, y - 4, w, 16, ColorMath.withAlpha(0xFFFFFF, 0.14f * hover[i]));
            Ui.text(c, ENTRIES[i], x + (w - Ui.width(ENTRIES[i])) / 2, y, ColorMath.mix(Ui.MUTED, Ui.TEXT, hover[i]));
        }
        if (skin != null && width >= 360) figure(c, skin.get(), width / 2 + 100, top() - 20);
        String user = client.getSession().getUsername();
        int uw = Ui.width(user), ux = width - uw - 34;
        Ui.round(c, ux - 6, 8, uw + 36, 24, Ui.PANEL);
        if (skin != null) PlayerSkinDrawer.draw(c, skin.get(), ux, 12, 16);
        Ui.text(c, user, ux + 22, 16, Ui.TEXT);
        if (Modules.menuVanillaLink.on()) Ui.text(c, "Vanilla menu", 8, height - 16, Ui.MUTED);
        Toast.render(c, width, height);
    }

    /** Front view of the account's skin, built from the texture's flat regions (4x scale). */
    private static void figure(DrawContext c, SkinTextures skin, int x, int y) {
        Identifier t = skin.body().texturePath();
        part(c, t, x + 16, y, 8, 8, 8, 8);        // head
        part(c, t, x + 16, y, 40, 8, 8, 8);       // hat layer
        part(c, t, x + 16, y + 32, 20, 20, 8, 12); // torso
        part(c, t, x, y + 32, 44, 20, 4, 12);      // right arm
        part(c, t, x + 48, y + 32, 36, 52, 4, 12); // left arm
        part(c, t, x + 16, y + 80, 4, 20, 4, 12);  // right leg
        part(c, t, x + 32, y + 80, 20, 52, 4, 12); // left leg
    }

    private static void part(DrawContext c, Identifier texture, int x, int y, int u, int v, int w, int h) {
        c.drawTexture(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, w * 4, h * 4, w, h, 64, 64, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for (int i = 0; i < ENTRIES.length; i++) {
            if (!Ui.inside(click.x(), click.y(), entryX(i), entryY(i) - 4, entryW(i), 16)) continue;
            switch (i) {
                case 0 -> client.setScreen(new SelectWorldScreen(this));
                case 1 -> client.setScreen(new MultiplayerScreen(this));
                case 2 -> client.setScreen(new RealmsMainScreen(this));
                case 3 -> client.setScreen(new OptionsScreen(this, client.options));
                case 4 -> client.setScreen(new ClickGuiScreen(this));
                default -> client.scheduleStop();
            }
            return true;
        }
        if (Modules.menuVanillaLink.on() && Ui.inside(click.x(), click.y(), 8, height - 18, Ui.width("Vanilla menu"), 12)) {
            NebulaClient.vanillaMenu = true;
            client.setScreen(new TitleScreen());
        }
        return true;
    }
}
