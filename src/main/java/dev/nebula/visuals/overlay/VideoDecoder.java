package dev.nebula.visuals.overlay;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/** Optional MP4/WebM support: FFmpeg writes a capped set of PNG frames which are then decoded. No audio. */
public final class VideoDecoder {
    private VideoDecoder() {}
    private static final int FPS = 15;
    private static volatile Boolean available;

    public static boolean isVideo(Path p) {
        String n = p.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
        return n.endsWith(".mp4") || n.endsWith(".webm");
    }

    public static boolean available() {
        if (available == null) {
            try {
                Process p = new ProcessBuilder("ffmpeg", "-version").redirectErrorStream(true)
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
                available = p.waitFor(5, TimeUnit.SECONDS) && p.exitValue() == 0;
            } catch (IOException e) {
                available = false;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return available;
    }

    public static Animation decode(Path file, ImageDecoder.Limits limits) throws IOException {
        if (!available()) throw new IOException("FFmpeg not found, so video overlays are disabled");
        if (!Files.isRegularFile(file)) throw new IOException("File not found: " + file.getFileName());
        if (Files.size(file) > limits.maxBytes()) throw new IOException(file.getFileName() + " is larger than the size limit");
        int dim = Math.min(limits.maxDim(), 480);
        int frameCap = Math.min(limits.maxFrames(), 300);
        Path dir = Files.createTempDirectory("nebula-video");
        try {
            String scale = "fps=" + FPS + ",scale='min(" + dim + ",iw)':'min(" + dim + ",ih)':force_original_aspect_ratio=decrease";
            Process p = new ProcessBuilder("ffmpeg", "-nostdin", "-v", "error", "-protocol_whitelist", "file",
                    "-i", file.toAbsolutePath().toString(), "-vf", scale, "-frames:v", Integer.toString(frameCap),
                    dir.resolve("f%05d.png").toString())
                    .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            if (!p.waitFor(60, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                throw new IOException("FFmpeg took too long on " + file.getFileName());
            }
            List<Path> pngs;
            try (Stream<Path> s = Files.list(dir)) { pngs = s.sorted().toList(); }
            if (p.exitValue() != 0 || pngs.isEmpty()) throw new IOException("Unsupported video codec: " + file.getFileName());
            List<int[]> frames = new ArrayList<>();
            int w = 0, h = 0;
            for (Path png : pngs) {
                Animation a = ImageDecoder.decode(png, new ImageDecoder.Limits(Long.MAX_VALUE, dim, 1));
                w = a.width; h = a.height;
                frames.add(a.frames[0]);
                if ((long) frames.size() * w * h > 32_000_000L) break;
            }
            int[] delays = new int[frames.size()];
            java.util.Arrays.fill(delays, 1000 / FPS);
            return new Animation(w, h, frames.toArray(int[][]::new), delays);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted");
        } finally {
            try (Stream<Path> s = Files.walk(dir)) {
                s.sorted(Comparator.reverseOrder()).forEach(x -> x.toFile().delete());
            }
        }
    }
}
