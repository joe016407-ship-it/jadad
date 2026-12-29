import dev.nebula.visuals.larp.CarModel;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Software rasteriser with a depth buffer, to look at the car without the game. */
public final class CarPreview {
    static final int W = 1200, H = 700;

    public static void main(String[] args) throws Exception {
        float[][] eyes = {{4.6f, 2.2f, 4.2f}, {5.6f, 1.2f, 0.01f}, {-3.6f, 2.8f, -4.4f}};
        String[] names = {"front", "side", "rear"};
        for (int v = 0; v < 3; v++) render(eyes[v], args[0] + "/car_" + names[v] + ".png");
    }

    static void render(float[] eye, String file) throws Exception {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) img.setRGB(x, y, y < H * 0.45 ? 0x8fb4e8 : 0x4d6b3c);
        float[] depth = new float[W * H];
        float fx = -eye[0], fy = 0.6f - eye[1], fz = -eye[2];
        float l = (float) Math.sqrt(fx * fx + fy * fy + fz * fz);
        fx /= l; fy /= l; fz /= l;
        float rx = -fz, rz = fx, rl = (float) Math.sqrt(rx * rx + rz * rz);
        rx /= rl; rz /= rl;
        float ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
        float[] f = {fx, fy, fz}, r = {rx, 0, rz}, u = {ux, uy, uz};
        int[] count = {0};
        CarModel.build((p, c) -> {
            count[0]++;
            float[][] s = new float[4][3];
            for (int k = 0; k < 4; k++) {
                float dx = p[k * 3] - eye[0], dy = p[k * 3 + 1] - eye[1], dz = p[k * 3 + 2] - eye[2];
                float d = dx * f[0] + dy * f[1] + dz * f[2];
                s[k][0] = W / 2f + (dx * r[0] + dy * r[1] + dz * r[2]) / d * 1350;
                s[k][1] = H / 2f - (dx * u[0] + dy * u[1] + dz * u[2]) / d * 1350;
                s[k][2] = 1 / d;
            }
            tri(img, depth, s[0], s[1], s[2], c[0], c[1], c[2]);
            tri(img, depth, s[0], s[2], s[3], c[0], c[2], c[3]);
        }, new CarModel.Look(0xFF101014, 0xFF8A0F24, 0xFF9B4DFF, eye[0], eye[1], eye[2]), 0.3f);
        ImageIO.write(img, "png", new File(file));
        System.out.println(file + " " + count[0] + " quads");
    }

    static void tri(BufferedImage img, float[] depth, float[] a, float[] b, float[] c, int ca, int cb, int cc) {
        float area = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
        if (Math.abs(area) < 1e-6f) return;
        int x0 = (int) Math.max(0, Math.min(a[0], Math.min(b[0], c[0]))), x1 = (int) Math.min(W - 1, Math.max(a[0], Math.max(b[0], c[0])) + 1);
        int y0 = (int) Math.max(0, Math.min(a[1], Math.min(b[1], c[1]))), y1 = (int) Math.min(H - 1, Math.max(a[1], Math.max(b[1], c[1])) + 1);
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            float w1 = ((x - a[0]) * (c[1] - a[1]) - (y - a[1]) * (c[0] - a[0])) / area;
            float w2 = ((b[0] - a[0]) * (y - a[1]) - (b[1] - a[1]) * (x - a[0])) / area;
            float w0 = 1 - w1 - w2;
            if (w0 < -0.001f || w1 < -0.001f || w2 < -0.001f) continue;
            float z = w0 * a[2] + w1 * b[2] + w2 * c[2];
            int i = y * W + x;
            float alpha = (w0 * (ca >>> 24) + w1 * (cb >>> 24) + w2 * (cc >>> 24)) / 255f;
            if (z <= depth[i] * (alpha < 0.99f ? 1 : 1.00001f)) continue;
            int out = 0, old = img.getRGB(x, y);
            for (int sh = 0; sh <= 16; sh += 8) {
                float v = w0 * (ca >> sh & 255) + w1 * (cb >> sh & 255) + w2 * (cc >> sh & 255);
                out |= (int) Math.max(0, Math.min(255, v * alpha + (old >> sh & 255) * (1 - alpha))) << sh;
            }
            img.setRGB(x, y, out);
            if (alpha > 0.99f) depth[i] = z;
        }
    }
}
