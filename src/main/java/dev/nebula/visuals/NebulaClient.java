package dev.nebula.visuals;

import dev.nebula.visuals.compat.Paths;
import dev.nebula.visuals.config.Modules;
import dev.nebula.visuals.cosmetics.Trails;
import dev.nebula.visuals.cosmetics.WingsFeature;
import dev.nebula.visuals.hud.HudRenderer;
import dev.nebula.visuals.input.Keys;
import dev.nebula.visuals.larp.LarpRenderer;
import dev.nebula.visuals.overlay.OverlayManager;
import dev.nebula.visuals.render.MenuScreen;
import dev.nebula.visuals.sky.SkyRenderer;
import dev.nebula.visuals.update.UpdateChecker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NebulaClient implements ClientModInitializer {
    public static final String ID = "nebulavisuals";
    public static final Logger LOG = LoggerFactory.getLogger(ID);
    /** Panic key: true means draw nothing of ours. Never saved. */
    public static boolean panic;
    public static boolean overlaysHidden;
    /** Set by the 'Vanilla menu' link so the title screen is not replaced again this session. */
    public static boolean vanillaMenu;

    public static Identifier id(String path) { return Identifier.of(ID, path); }

    public static boolean active(dev.nebula.visuals.config.Module m) { return !panic && m.enabled; }

    @Override
    public void onInitializeClient() {
        Paths.loadConfig();
        Keys.register();

        HudElementRegistry.addLast(id("hud"), HudRenderer::render);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Keys.tick(client);
            Trails.tick(client);
            LarpRenderer.tick(client);
        });
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(context -> {
            SkyRenderer.render(context);
            Trails.render(context);
            LarpRenderer.render(context);
        });
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer<?> player) helper.register(new WingsFeature(player));
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen && active(Modules.mainMenu) && !vanillaMenu) {
                client.execute(() -> {
                    if (client.currentScreen == screen) client.setScreen(new MenuScreen());
                });
            }
        });
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            if (Modules.updates.enabled) UpdateChecker.check(false);
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            Paths.saveConfig();
            OverlayManager.close();
        });
    }
}
