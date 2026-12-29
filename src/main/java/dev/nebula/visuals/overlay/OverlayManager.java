package dev.nebula.visuals.overlay;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.compat.Paths;
import dev.nebula.visuals.config.Modules;
import dev.nebula.visuals.layers.Layer;
import dev.nebula.visuals.render.Toast;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

/** Decodes on a worker thread; uploads a few frames per render frame on the render thread. */
public final class OverlayManager {
    private OverlayManager() {}
    private static final int UPLOADS_PER_FRAME = 4;

    public static final class Loaded {
        private final Identifier[] ids;
        private Animation animation;
        private int uploaded;
        private boolean failed;
        private long elapsed, last;
        public int width = 1, height = 1;

        private Loaded(int cap) { ids = new Identifier[cap]; }
        public boolean ready() { return animation != null && uploaded == animation.frames.length; }
        public boolean failed() { return failed; }

        /** The texture to draw now. Pausing freezes the clock. */
        public Identifier frame(boolean paused, long now) {
            if (!paused && last != 0) elapsed += now - last;
            last = now;
            return ids[animation.frameAt(elapsed)];
        }
    }

    private static final Map<String, Loaded> cache = new HashMap<>();
    private static int counter, budget;
    private static ExecutorService worker;

    public static void beginFrame() { budget = UPLOADS_PER_FRAME; }

    public static Loaded get(Layer layer) { return get(layer.file); }

    public static Loaded get(String file) {
        Loaded l = cache.get(file);
        if (l == null) l = start(file);
        if (!l.failed && l.animation != null && l.uploaded < l.animation.frames.length) upload(l);
        return l;
    }

    private static Loaded start(String file) {
        int maxFrames = Modules.overlayMaxFrames.i();
        Loaded l = new Loaded(maxFrames);
        cache.put(file, l);
        ImageDecoder.Limits limits = new ImageDecoder.Limits((long) Modules.overlayMaxMb.i() << 20, Modules.overlayMaxDim.i(), maxFrames);
        if (worker == null) {
            worker = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "nebula-decoder");
                t.setDaemon(true);
                return t;
            });
        }
        worker.execute(() -> {
            try {
                var path = Paths.resolve(file);
                Animation a = VideoDecoder.isVideo(path) ? VideoDecoder.decode(path, limits) : ImageDecoder.decode(path, limits);
                MinecraftClient.getInstance().execute(() -> {
                    l.width = a.width;
                    l.height = a.height;
                    l.animation = a;
                });
            } catch (IOException | RuntimeException | OutOfMemoryError e) {
                NebulaClient.LOG.warn("Could not load overlay {}", file, e);
                String why = e instanceof IOException ? e.getMessage() : "Could not load " + file;
                MinecraftClient.getInstance().execute(() -> {
                    l.failed = true;
                    Toast.show(why);
                });
            }
        });
        return l;
    }

    private static void upload(Loaded l) {
        Animation a = l.animation;
        while (budget > 0 && l.uploaded < a.frames.length) {
            int[] argb = a.frames[l.uploaded];
            NativeImage image = new NativeImage(a.width, a.height, false);
            for (int y = 0; y < a.height; y++)
                for (int x = 0; x < a.width; x++) image.setColorArgb(x, y, argb[y * a.width + x]);
            Identifier id = NebulaClient.id("overlay/" + counter++);
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(id::toString, image));
            l.ids[l.uploaded] = id;
            a.frames[l.uploaded] = null; // the texture owns the pixels now
            l.uploaded++;
            budget--;
        }
    }

    /** Frees textures; files are decoded again on next use. */
    public static void reload() {
        for (Loaded l : cache.values())
            for (int i = 0; i < l.uploaded; i++) MinecraftClient.getInstance().getTextureManager().destroyTexture(l.ids[i]);
        cache.clear();
    }

    public static void close() {
        reload();
        if (worker != null) worker.shutdownNow();
        worker = null;
    }
}
