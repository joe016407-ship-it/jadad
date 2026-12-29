package dev.nebula.test;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.config.Modules;
import dev.nebula.visuals.hud.HudEditorScreen;
import dev.nebula.visuals.layers.LayerEditorScreen;
import dev.nebula.visuals.presets.PresetScreen;
import dev.nebula.visuals.render.ClickGuiScreen;
import dev.nebula.visuals.render.MenuScreen;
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

    private static void shot(ClientGameTestContext context, String name) {
        context.waitTicks(30);
        context.takeScreenshot(name);
    }
}
