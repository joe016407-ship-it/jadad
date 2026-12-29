package dev.nebula.visuals.larp;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.config.Modules;
import net.minecraft.client.MinecraftClient;

/**
 * Where the car points and how high the bounce is. Purely a picture: the real player keeps vanilla
 * position, speed and hitbox, and nothing is sent to the server.
 */
public final class LarpState {
    private LarpState() {}

    private static float yaw, prevYaw, spin, prevSpin;
    private static double lastX, lastZ, speed;
    private static boolean wasActive;

    public static boolean riding() { return NebulaClient.active(Modules.car); }
    public static boolean bouncing() { return riding() && Modules.carMode.text.equals("bounce"); }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null) {
            wasActive = false;
            speed = 0;
            return;
        }
        if (mc.isPaused()) return;
        double x = mc.player.getX(), z = mc.player.getZ();
        double dx = x - lastX, dz = z - lastZ, moved = Math.sqrt(dx * dx + dz * dz);
        lastX = x;
        lastZ = z;
        if (!riding() || !wasActive) {
            yaw = prevYaw = mc.player.getYaw();
            wasActive = riding();
            speed = 0;
            return;
        }
        speed = moved < 8 ? speed * 0.6 + moved * 20 * 0.4 : 0; // blocks per second; ignore teleports
        prevYaw = yaw;
        prevSpin = spin;
        if (moved > 0.02 && moved < 8) {
            float heading = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float turn = wrap(heading - yaw);
            // walking backwards reverses the car instead of spinning it round
            boolean reverse = Math.abs(turn) > 120;
            if (reverse) turn = wrap(turn + 180);
            yaw += turn * 0.3f;
            spin += (float) (moved / 0.36) * (reverse ? -1 : 1);
        }
    }

    private static float wrap(float degrees) {
        float d = degrees % 360;
        return d >= 180 ? d - 360 : d < -180 ? d + 360 : d;
    }

    public static float yaw(float tickDelta) { return prevYaw + (yaw - prevYaw) * tickDelta; }
    public static float spin(float tickDelta) { return prevSpin + (spin - prevSpin) * tickDelta; }
    public static double speed() { return speed; }

    /** 0 on landing, 1 at the top of a hop. */
    public static float hop() {
        double beats = System.currentTimeMillis() % 1_000_000L / 1000.0 * Modules.bounceRate.num;
        return (float) Math.abs(Math.sin(beats * Math.PI));
    }

    /** How far the drawn model is lifted above the real feet. */
    public static float lift() {
        return bouncing() ? CarModel.HOOD_TOP + hop() * Modules.bounceHeight.f() : 0;
    }
}
