package dev.nebula.visuals.overlay;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.w3c.dom.Node;

/** PNG, JPG and GIF decoding. Call off the render thread. Failures carry a message fit for the player. */
public final class ImageDecoder {
    private ImageDecoder() {}
    private static final long MAX_SOURCE_PIXELS = 40_000_000L;
    private static final long MAX_DECODED_PIXELS = 32_000_000L; // about 128 MB of ARGB

    public record Limits(long maxBytes, int maxDim, int maxFrames) {}

    public static Animation decode(Path file, Limits limits) throws IOException {
        if (!Files.isRegularFile(file)) throw new IOException("File not found: " + file.getFileName());
        if (Files.size(file) > limits.maxBytes) throw new IOException(file.getFileName() + " is larger than the size limit");
        try (ImageInputStream in = ImageIO.createImageInputStream(file.toFile())) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw new IOException("Unsupported or corrupt image: " + file.getFileName());
            ImageReader reader = readers.next();
            try {
                reader.setInput(in);
                return reader.getFormatName().equalsIgnoreCase("gif") ? gif(reader, limits) : still(reader, limits);
            } catch (RuntimeException e) {
                throw new IOException("Corrupt image: " + file.getFileName(), e);
            } finally {
                reader.dispose();
            }
        }
    }

    private static Animation still(ImageReader reader, Limits limits) throws IOException {
        checkSize(reader.getWidth(0), reader.getHeight(0));
        BufferedImage img = reader.read(0);
        int[] out = target(img.getWidth(), img.getHeight(), limits.maxDim);
        return new Animation(out[0], out[1], new int[][]{pixels(img, out[0], out[1])}, new int[]{100});
    }

    private static void checkSize(int w, int h) throws IOException {
        if (w <= 0 || h <= 0 || (long) w * h > MAX_SOURCE_PIXELS) throw new IOException("Image dimensions are too large");
    }

    private static int[] target(int w, int h, int maxDim) {
        float s = Math.min(1f, maxDim / (float) Math.max(w, h));
        return new int[]{Math.max(1, Math.round(w * s)), Math.max(1, Math.round(h * s))};
    }

    private static int[] pixels(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out.getRGB(0, 0, w, h, null, 0, w);
    }

    private static Animation gif(ImageReader reader, Limits limits) throws IOException {
        int w = 0, h = 0;
        Node screen = child(reader.getStreamMetadata().getAsTree("javax_imageio_gif_stream_1.0"), "LogicalScreenDescriptor");
        if (screen != null) {
            w = attr(screen, "logicalScreenWidth");
            h = attr(screen, "logicalScreenHeight");
        }
        if (w <= 0 || h <= 0) { w = reader.getWidth(0); h = reader.getHeight(0); }
        checkSize(w, h);
        int[] out = target(w, h, limits.maxDim);
        BufferedImage canvas = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        List<int[]> frames = new ArrayList<>();
        List<Integer> delays = new ArrayList<>();
        long budget = MAX_DECODED_PIXELS / ((long) out[0] * out[1]);

        for (int i = 0; i < limits.maxFrames && i < budget; i++) {
            BufferedImage frame;
            try {
                frame = reader.read(i);
            } catch (IndexOutOfBoundsException end) {
                break;
            }
            Node meta = reader.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
            Node desc = child(meta, "ImageDescriptor"), gce = child(meta, "GraphicControlExtension");
            int left = desc == null ? 0 : attr(desc, "imageLeftPosition");
            int top = desc == null ? 0 : attr(desc, "imageTopPosition");
            String disposal = gce == null ? "none" : gce.getAttributes().getNamedItem("disposalMethod").getNodeValue();
            int delay = gce == null ? 0 : attr(gce, "delayTime") * 10;

            int[] previous = disposal.equals("restoreToPrevious") ? canvas.getRGB(0, 0, w, h, null, 0, w) : null;
            Graphics2D g = canvas.createGraphics();
            g.drawImage(frame, left, top, null);
            g.dispose();
            frames.add(pixels(canvas, out[0], out[1]));
            delays.add(delay <= 10 ? 100 : delay); // same rule web browsers use for 0/10 ms

            if (previous != null) {
                canvas.setRGB(0, 0, w, h, previous, 0, w);
            } else if (disposal.equals("restoreToBackgroundColor")) {
                Graphics2D clear = canvas.createGraphics();
                clear.setComposite(AlphaComposite.Clear);
                clear.fillRect(left, top, frame.getWidth(), frame.getHeight());
                clear.dispose();
            }
        }
        if (frames.isEmpty()) throw new IOException("GIF has no readable frames");
        return new Animation(out[0], out[1], frames.toArray(int[][]::new), delays.stream().mapToInt(Integer::intValue).toArray());
    }

    private static Node child(Node node, String name) {
        for (Node c = node.getFirstChild(); c != null; c = c.getNextSibling()) if (c.getNodeName().equals(name)) return c;
        return null;
    }
    private static int attr(Node n, String name) {
        return Integer.parseInt(n.getAttributes().getNamedItem(name).getNodeValue());
    }
}
