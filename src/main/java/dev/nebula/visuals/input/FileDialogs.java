package dev.nebula.visuals.input;

import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

/** Native dialogs through LWJGL tinyfd, off the render thread. The callback runs on the client thread. */
public final class FileDialogs {
    private FileDialogs() {}
    private static boolean open;

    public static void open(String title, Consumer<Path> then, String... patterns) { run(title, false, "", then, patterns); }
    public static void save(String title, String suggested, Consumer<Path> then) { run(title, true, suggested, then, "*.json"); }

    private static void run(String title, boolean save, String suggested, Consumer<Path> then, String... patterns) {
        if (open) return;
        open = true;
        MinecraftClient client = MinecraftClient.getInstance();
        Thread t = new Thread(() -> {
            String result = null;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer filters = stack.mallocPointer(patterns.length);
                for (String p : patterns) filters.put(stack.UTF8(p));
                filters.flip();
                result = save ? TinyFileDialogs.tinyfd_saveFileDialog(title, suggested, filters, null)
                        : TinyFileDialogs.tinyfd_openFileDialog(title, suggested, filters, null, false);
            } finally {
                String chosen = result;
                client.execute(() -> {
                    open = false;
                    if (chosen != null) then.accept(Path.of(chosen));
                });
            }
        }, "nebula-file-dialog");
        t.setDaemon(true);
        t.start();
    }
}
