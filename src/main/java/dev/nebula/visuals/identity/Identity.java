package dev.nebula.visuals.identity;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.compat.Paths;
import dev.nebula.visuals.config.Modules;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo;

/**
 * A different name and skin for yourself, on your own screen only. The account, chat messages you send
 * and what other players see are untouched.
 */
public final class Identity {
    private Identity() {}

    private static String loaded = "";
    private static AssetInfo.TextureAssetInfo texture;

    /** Every string the game draws passes through here. */
    public static String rename(String text) {
        if (NebulaClient.panic || !Modules.identity.enabled || text == null) return text;
        String fake = Modules.fakeName.text;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (fake.isBlank() || mc.getSession() == null) return text;
        String real = mc.getSession().getUsername();
        return text.indexOf(real) < 0 ? text : text.replace(real, fake);
    }

    /** The skin to draw for the local player, or the given one when no custom skin is set. */
    public static SkinTextures skin(SkinTextures original) {
        if (NebulaClient.panic || !Modules.identity.enabled) return original;
        String file = Modules.fakeSkin.text;
        if (file.isBlank()) return original;
        if (!file.equals(loaded)) load(file);
        if (texture == null) return original;
        return new SkinTextures(texture, original.cape(), original.elytra(),
                Modules.slimArms.on() ? PlayerSkinType.SLIM : PlayerSkinType.WIDE, original.secure());
    }

    /** Runs once per chosen file, on the render thread. A skin is tiny, so there is no worker. */
    private static void load(String file) {
        loaded = file;
        texture = null;
        try {
            Path path = Paths.resolve(file);
            if (Files.size(path) > 1_000_000) throw new IOException("skin file is over 1 MB");
            try (InputStream in = Files.newInputStream(path)) {
                NativeImage image = NativeImage.read(in);
                if (image.getWidth() != 64 || image.getHeight() != 64) {
                    image.close();
                    throw new IOException("a skin must be a 64x64 PNG");
                }
                AssetInfo.TextureAssetInfo info = new AssetInfo.TextureAssetInfo(NebulaClient.id("skin/custom"));
                MinecraftClient.getInstance().getTextureManager()
                        .registerTexture(info.texturePath(), new NativeImageBackedTexture(() -> "nebula skin", image));
                texture = info;
            }
        } catch (IOException | RuntimeException e) {
            NebulaClient.LOG.warn("Could not load skin {}: {}", file, e.getMessage());
            dev.nebula.visuals.render.Toast.show("Skin not loaded: " + e.getMessage());
        }
    }
}
