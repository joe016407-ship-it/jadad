package dev.nebula.visuals.update;

import com.google.gson.JsonParser;
import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.config.Modules;
import dev.nebula.visuals.render.Toast;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

/** Reads the latest GitHub release tag and tells the player. It never downloads anything. */
public final class UpdateChecker {
    private UpdateChecker() {}

    public static void check(boolean manual) {
        String repo = Modules.updateRepo.text.strip();
        if (!repo.matches("[\\w.-]+/[\\w.-]+")) {
            if (manual) Toast.show("Set the GitHub repo (owner/name) first");
            return;
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.github.com/repos/" + repo + "/releases/latest"))
                .timeout(Duration.ofSeconds(10)).header("Accept", "application/vnd.github+json").build();
        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
                .sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .whenComplete((response, error) -> {
                    String message = null;
                    try {
                        if (error != null || response.statusCode() != 200) {
                            if (manual) message = "Update check failed";
                        } else {
                            String tag = JsonParser.parseString(response.body()).getAsJsonObject().get("tag_name").getAsString();
                            String mine = FabricLoader.getInstance().getModContainer(NebulaClient.ID).orElseThrow()
                                    .getMetadata().getVersion().getFriendlyString();
                            if (Versions.compare(tag, mine) > 0) message = "Update " + tag + " is available on github.com/" + repo;
                            else if (manual) message = "You are up to date";
                        }
                    } catch (RuntimeException e) {
                        if (manual) message = "Update check failed";
                    }
                    String shown = message;
                    if (shown != null) MinecraftClient.getInstance().execute(() -> Toast.show(shown));
                });
    }
}
