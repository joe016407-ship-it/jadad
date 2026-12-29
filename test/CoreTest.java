import dev.nebula.visuals.config.*;
import dev.nebula.visuals.hud.*;
import dev.nebula.visuals.layers.*;
import dev.nebula.visuals.overlay.*;
import dev.nebula.visuals.presets.PresetStore;
import dev.nebula.visuals.render.ColorMath;
import dev.nebula.visuals.sky.SkyShader;
import dev.nebula.visuals.update.Versions;
import dev.nebula.visuals.cosmetics.RibbonBuffer;
import java.nio.file.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

/** Plain-Java tests for everything that does not need Minecraft. args: fixtureDir */
public class CoreTest {
    static int passed, failed;
    static void check(boolean ok, String name) { if (ok) passed++; else { failed++; System.out.println("FAIL " + name); } }
    interface Thrower { void run() throws Exception; }
    static void rejects(Thrower t, String name) { try { t.run(); check(false, name); } catch (Exception e) { check(true, name); } }

    public static void main(String[] args) throws Exception {
        Path fx = Path.of(args[0]);
        var lim = new ImageDecoder.Limits(25_000_000, 512, 200);

        // GIFs: composited output must match the reference frames written by Pillow
        for (String name : new String[]{"keep", "background", "previous"}) {
            Animation a = ImageDecoder.decode(fx.resolve(name + ".gif"), lim);
            check(a.frames.length == 3, name + " frame count " + a.frames.length);
            for (int f = 0; f < a.frames.length; f++) {
                BufferedImage want = ImageIO.read(fx.resolve(name + "_" + f + ".png").toFile());
                int bad = 0;
                for (int y = 0; y < a.height; y++) for (int x = 0; x < a.width; x++) {
                    int w = want.getRGB(x, y), g = a.frames[f][y * a.width + x];
                    if (!((w >>> 24) == 0 && (g >>> 24) == 0) && w != g) bad++;
                }
                check(bad == 0, name + " frame " + f + " differs in " + bad + " px");
            }
            check(a.duration() == 600, name + " duration " + a.duration());
            check(a.frameAt(0) == 0 && a.frameAt(99) == 0 && a.frameAt(100) == 1 && a.frameAt(300) == 2 && a.frameAt(600) == 0, name + " timing");
        }
        check(ImageDecoder.decode(fx.resolve("big.png"), new ImageDecoder.Limits(25_000_000, 100, 1)).width == 100, "downscale");
        check(ImageDecoder.decode(fx.resolve("photo.jpg"), lim).frames.length == 1, "jpg");
        rejects(() -> ImageDecoder.decode(fx.resolve("corrupt.png"), lim), "corrupt png");
        rejects(() -> ImageDecoder.decode(fx.resolve("truncated.gif"), lim), "truncated gif");
        rejects(() -> ImageDecoder.decode(fx.resolve("missing.png"), lim), "missing file");
        rejects(() -> ImageDecoder.decode(fx.resolve("big.png"), new ImageDecoder.Limits(10, 100, 1)), "size cap");

        if (VideoDecoder.available()) {
            for (String v : new String[]{"clip.mp4", "clip.webm"}) {
                Animation a = VideoDecoder.decode(fx.resolve(v), lim);
                check(a.frames.length >= 14 && a.frames.length <= 16 && a.width == 160, v + " " + a.frames.length + " " + a.width);
            }
            rejects(() -> VideoDecoder.decode(fx.resolve("corrupt.mp4"), lim), "corrupt video");
        }

        // config round trip and rejection
        Modules.sky.enabled = true; Modules.skyStyle.text = "voronoi"; Modules.accent.num = 0xFF00FF00L;
        Config.layers.layers.add(new Layer("a.png"));
        Config.layers.layers.add(new Layer("b.gif"));
        String saved = ConfigCodec.encode();
        Config.resetAll();
        check(!Modules.sky.enabled && Config.layers.layers.isEmpty(), "reset");
        ConfigCodec.decode(saved);
        check(Modules.sky.enabled && Modules.skyStyle.text.equals("voronoi") && Modules.accent.argb() == 0xFF00FF00, "round trip");
        check(Config.layers.layers.size() == 2 && Config.layers.layers.get(1).file.equals("b.gif"), "layer order");
        String current = ConfigCodec.encode();
        for (String bad : new String[]{"", "nonsense", "[]", "{}", saved.substring(0, saved.length() / 2),
                saved.replace("\"voronoi\"", "\"lava\""), saved.replace("#FF00FF00", "green"),
                saved.replace("\"b.gif\"", "\"\""), saved.replace("\"version\": 1", "\"version\": 99")}) {
            rejects(() -> ConfigCodec.decode(bad), "reject bad preset");
            check(ConfigCodec.encode().equals(current), "bad preset left config untouched");
        }
        String layout = ConfigCodec.encodeLayout();
        Config.layers.layers.clear();
        ConfigCodec.decodeLayout(layout);
        check(Config.layers.layers.size() == 2, "layout round trip");
        rejects(() -> ConfigCodec.decodeLayout("{\"format\":\"x\"}"), "bad layout");

        Path dir = Files.createTempDirectory("presets");
        PresetStore store = new PresetStore(dir.resolve("p"));
        store.save("one");
        store.rename("one", "two");
        check(store.list().equals(java.util.List.of("two")), "rename");
        store.exportTo("two", dir.resolve("out.json"));
        Modules.sky.enabled = false;
        String beforeImport = ConfigCodec.encode();
        check(store.importFrom(dir.resolve("out.json")).equals("out"), "import name");
        check(ConfigCodec.encode().equals(beforeImport), "import does not change live config");
        store.load("out");
        check(Modules.sky.enabled, "load");
        store.delete("out");
        check(store.list().size() == 1, "delete");
        check(PresetStore.cleanName("../../etc/passwd").equals("etcpasswd"), "no traversal");
        rejects(() -> PresetStore.cleanName("../.."), "empty name");

        LayerStack st = new LayerStack();
        st.layers.add(new Layer("1")); st.layers.add(new Layer("2"));
        check(st.reorder(0, 1) == 1 && st.layers.get(1).file.equals("1") && st.reorder(1, 5) == 1, "reorder");
        Layer l = st.layers.get(0); l.locked = true; l.move(0.3f, 0); l.resize(2);
        check(l.x == 0.5f && l.size == 0.25f, "lock");

        check(Snapping.snap(2, 50, 400, false) == 0 || Snapping.snap(2, 50, 400, false) == 4, "snap edge");
        check(Snapping.snap(173, 50, 400, false) == 175, "snap centre");
        check(Snapping.snap(999, 50, 400, true) == 350, "clamp");
        check(Snapping.snap(101, 50, 400, true) == 104, "grid");
        check(Snapping.toPixels(Snapping.toFraction(120, 50, 400), 50, 400) == 120, "fraction");
        CpsCounter c = new CpsCounter(); c.click(0); c.click(500); c.click(900);
        check(c.cps(950) == 3 && c.cps(1200) == 2 && c.cps(5000) == 0, "cps");
        check(Versions.compare("v1.2.10", "1.2.9") > 0 && Versions.compare("1.0", "1.0.0") == 0 && Versions.compare("1.0.0", "2.0.0-beta") < 0, "versions");
        check((ColorMath.timeTint(6000, 0.2f) >>> 24) == 0 && (ColorMath.timeTint(18000, 0.2f) & 0xFF) > 0x80, "tint");
        float[] hsv = new float[3];
        ColorMath.toHsv(0xFFE5484D, hsv);
        check(ColorMath.hsv(hsv[0], hsv[1], hsv[2], 255) == 0xFFE5484D, "hsv");
        RibbonBuffer r = new RibbonBuffer();
        for (int i = 0; i < 100; i++) r.push(i, 0, 0);
        check(r.size() == 64 && r.x(0) == 99 && r.x(1) == 98, "ribbon");
        r.push(5000, 0, 0);
        check(r.size() == 1, "ribbon teleport");

        // sky: render previews and time one full dome update
        String[] styles = {"gradient", "nebula", "aurora", "voronoi", "storm", "galaxy", "caustic", "billow"};
        int[] glows = {0, 0xFF9B6BFF, 0xFF34E07A, 0xFF3AA0FF, 0xFFE0606A, 0xFF4A8CFF, 0xFF35F0E0, 0xFFFF5A5A};
        for (int s = 0; s < styles.length; s++) {
            BufferedImage img = new BufferedImage(480, 180, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 180; y++) for (int x = 0; x < 480; x++) {
                double yaw = (x - 240) / 240.0 * 1.0, pitch = (180 - y) / 180.0 * 1.0;
                img.setRGB(x, y, SkyShader.color(s, (float) (Math.sin(yaw) * Math.cos(pitch)), (float) Math.sin(pitch),
                        (float) (Math.cos(yaw) * Math.cos(pitch)), 3f, 0xFF0B0620, 0xFF2A1458, glows[s]));
            }
            ImageIO.write(img, "png", fx.resolve("sky_" + styles[s] + ".png").toFile());
            int sink = 0; long best = Long.MAX_VALUE;
            for (int rep = 0; rep < 30; rep++) {
                long t0 = System.nanoTime();
                for (int i = 0; i < 129 * 49; i++) sink += SkyShader.color(s, (i % 129) / 129f, (i / 129) / 49f, 0.5f, rep, 1, 2, 3);
                best = Math.min(best, System.nanoTime() - t0);
            }
            System.out.printf("sky %s: %.2f ms per dome update (%d)%n", styles[s], best / 1e6, sink & 1);
        }
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
