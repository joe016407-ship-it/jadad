package dev.nebula.visuals.cosmetics;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.config.Modules;
import dev.nebula.visuals.render.ColorMath;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.math.Vec3d;

/** Ribbon and particle trails for the local player. Client-side only; the server never sees them. */
public final class Trails {
    private Trails() {}
    private static final RibbonBuffer ribbon = new RibbonBuffer();
    private static DustParticleEffect dust;
    private static int dustColor;
    private static double lastX, lastZ;

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.isPaused()) {
            if (mc.player == null) ribbon.clear();
            return;
        }
        double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
        double moved = (x - lastX) * (x - lastX) + (z - lastZ) * (z - lastZ);
        lastX = x;
        lastZ = z;
        if (NebulaClient.active(Modules.ribbons) && !mc.player.isInvisible()) ribbon.push(x, y, z);
        else ribbon.clear();
        if (NebulaClient.active(Modules.particles) && !mc.player.isInvisible() && moved > 0.001) {
            int color = Modules.particleColor.argb() & 0xFFFFFF;
            if (dust == null || color != dustColor) dust = new DustParticleEffect(dustColor = color, 0.8f);
            for (int i = 0; i < Modules.particleDensity.i(); i++) {
                mc.particleManager.addParticle(dust, x + (mc.player.getRandom().nextDouble() - 0.5) * 0.6,
                        y + 0.1 + mc.player.getRandom().nextDouble() * 0.3,
                        z + (mc.player.getRandom().nextDouble() - 0.5) * 0.6, 0, 0, 0);
            }
        }
    }

    public static void render(WorldRenderContext context) {
        int points = Math.min(ribbon.size(), Modules.ribbonLength.i());
        if (!NebulaClient.active(Modules.ribbons) || points < 2) return;
        Vec3d camera = context.worldState().cameraRenderState.pos;
        MatrixStack.Entry e = context.matrices().peek();
        VertexConsumer v = context.consumers().getBuffer(RenderLayers.lightning());
        int color = Modules.ribbonColor.argb(), count = Modules.ribbonCount.i();
        float width = Modules.ribbonWidth.f();
        for (int r = 0; r < count; r++) {
            double height = 0.3 + 1.1 * (count == 1 ? 0.5 : r / (double) (count - 1));
            for (int i = 0; i + 1 < points; i++) {
                float a = 1 - i / (float) points, b = 1 - (i + 1) / (float) points;
                float x0 = (float) (ribbon.x(i) - camera.x), z0 = (float) (ribbon.z(i) - camera.z);
                float x1 = (float) (ribbon.x(i + 1) - camera.x), z1 = (float) (ribbon.z(i + 1) - camera.z);
                float y0 = (float) (ribbon.y(i) + height - camera.y), y1 = (float) (ribbon.y(i + 1) + height - camera.y);
                int c0 = ColorMath.fade(color, a), c1 = ColorMath.fade(color, b);
                float h0 = width * a, h1 = width * b;
                v.vertex(e, x0, y0 - h0, z0).color(c0);
                v.vertex(e, x1, y1 - h1, z1).color(c1);
                v.vertex(e, x1, y1 + h1, z1).color(c1);
                v.vertex(e, x0, y0 + h0, z0).color(c0);
                // second winding so the ribbon shows from both sides
                v.vertex(e, x0, y0 + h0, z0).color(c0);
                v.vertex(e, x1, y1 + h1, z1).color(c1);
                v.vertex(e, x1, y1 - h1, z1).color(c1);
                v.vertex(e, x0, y0 - h0, z0).color(c0);
            }
        }
    }
}
