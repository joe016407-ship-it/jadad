package dev.nebula.test;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.config.Modules;
import dev.nebula.visuals.hud.HudEditorScreen;
import dev.nebula.visuals.larp.LarpRenderer;
import dev.nebula.visuals.layers.LayerEditorScreen;
import dev.nebula.visuals.presets.PresetScreen;
import dev.nebula.visuals.render.ClickGuiScreen;
import dev.nebula.visuals.render.MenuScreen;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.Perspective;

/** Smoke test: the mod loads, every screen opens and the world features render without crashing. */
public final class SmokeTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.setScreen(MenuScreen::new);
        shot(context, "01-main-menu");

        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getClientWorld().waitForChunksRender();
            context.getInput().resizeWindow(1600, 900); // after loading: software rendering is slow
            shot(context, "02-hud-default");

            context.runOnClient(client -> {
                Modules.sky.enabled = true;
                Modules.wings.enabled = true;
                Modules.hats.enabled = true;
                Modules.ribbons.enabled = true;
                Modules.particles.enabled = true;
                Modules.cps.enabled = true;
                Modules.vignette.enabled = true;
                client.player.setPitch(-30);
            });
            world.getServer().runCommand("time set midnight");
            shot(context, "03-sky-nebula");

            for (String style : new String[] {"aurora", "storm", "voronoi"}) {
                context.runOnClient(client -> Modules.skyStyle.text = style);
                shot(context, "04-sky-" + style);
            }

            context.runOnClient(client -> {
                Modules.fog.enabled = true;
                client.player.setPitch(10);
                client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            });
            shot(context, "05-cosmetics-fog");

            // the limo, both ways, with everything else on
            context.runOnClient(client -> {
                Modules.larpMode();
                Modules.fog.enabled = false;
                Modules.fakeName.text = "LarpKing";
                Modules.fakeSkin.text = testSkin();
                Modules.identity.enabled = true;
                client.player.setYaw(35);
                client.player.setPitch(15);
                client.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
            });
            shot(context, "10-limo-bounce");
            context.waitTicks(4);
            context.takeScreenshot("11-limo-bounce-later");
            context.runOnClient(client -> {
                Modules.carMode.text = "ride";
                client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
                client.player.setPitch(30);
            });
            shot(context, "12-limo-ride");
            context.getInput().holdKey(options -> options.forwardKey);
            context.waitTicks(25);
            context.takeScreenshot("13-limo-driving");
            context.getInput().releaseKey(options -> options.forwardKey);
            context.getInput().pressKey(options -> options.jumpKey);
            context.runOnClient(client -> LarpRenderer.burst(client.player.getX() + 1.5, client.player.getY() + 1.5, client.player.getZ() + 1.5));
            context.waitTicks(5);
            context.takeScreenshot("14-sparks-ring");

            // daylight side views: the car keeps its heading while the camera turns round it
            world.getServer().runCommand("time set noon");
            context.runOnClient(client -> {
                Modules.identity.enabled = false; // the plain account skin for the daylight views
                client.player.setYaw(client.player.getYaw() + 75);
                client.player.setPitch(12);
                client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            });
            shot(context, "15-day-side-ride");
            context.runOnClient(client -> Modules.carMode.text = "bounce");
            shot(context, "16-day-side-bounce");
            // three-quarter view from the front
            context.runOnClient(client -> {
                client.player.setYaw(client.player.getYaw() + 70);
                client.player.setPitch(18);
            });
            shot(context, "17-day-front-bounce");

            context.setScreen(() -> new ClickGuiScreen(null));
            shot(context, "06-click-gui");
            context.setScreen(() -> new HudEditorScreen(null));
            shot(context, "07-hud-editor");
            context.setScreen(LayerEditorScreen::new);
            shot(context, "08-overlay-editor");
            context.setScreen(() -> new PresetScreen(null));
            shot(context, "09-presets");
            context.setScreen(() -> null);
        }

        // the runner requires the vanilla title screen at the end
        NebulaClient.vanillaMenu = true;
        context.setScreen(TitleScreen::new);
    }

    /** A plain generated skin: gold body, so the override is easy to see. */
    private static String testSkin() {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 64; x++) for (int y = 0; y < 64; y++) {
            boolean outer = (y >= 32 && y < 48) || (x >= 32 && y < 16) || (y >= 48 && (x < 16 || x >= 48));
            image.setRGB(x, y, outer ? 0 : (x / 4 + y / 4) % 2 == 0 ? 0xFFE8B23A : 0xFFC98F1E);
        }
        try {
            Path file = Files.createTempFile("skin", ".png");
            ImageIO.write(image, "png", file.toFile());
            return file.toString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void shot(ClientGameTestContext context, String name) {
        context.waitTicks(30);
        context.takeScreenshot(name);
    }
}
