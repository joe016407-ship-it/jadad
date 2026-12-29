package dev.nebula.visuals.presets;

import dev.nebula.visuals.config.ConfigCodec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;

public final class PresetStore {
    private static final long MAX_BYTES = 1_000_000;
    private final Path dir;

    public PresetStore(Path dir) { this.dir = dir; }

    public static String cleanName(String raw) throws IOException {
        String n = raw.strip().replaceAll("[^\\p{L}\\p{N} _-]", "");
        if (n.isEmpty() || n.length() > 40) throw new IOException("Preset names need 1-40 letters, numbers, spaces, - or _");
        return n;
    }
    private Path path(String name) throws IOException { return dir.resolve(cleanName(name) + ".json"); }

    public List<String> list() throws IOException {
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> s = Files.list(dir)) {
            return s.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".json"))
                    .map(n -> n.substring(0, n.length() - 5)).sorted(String.CASE_INSENSITIVE_ORDER).toList();
        }
    }

    public static void writeAtomically(Path target, String text) throws IOException {
        Files.createDirectories(target.toAbsolutePath().getParent());
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        Files.writeString(tmp, text, StandardCharsets.UTF_8);
        try {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static String read(Path file) throws IOException {
        if (Files.size(file) > MAX_BYTES) throw new IOException("File is too large to be a preset");
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    public void save(String name) throws IOException { writeAtomically(path(name), ConfigCodec.encode()); }
    public void load(String name) throws IOException, ConfigCodec.InvalidConfig { ConfigCodec.decode(read(path(name))); }
    public void delete(String name) throws IOException { Files.delete(path(name)); }

    public void rename(String from, String to) throws IOException {
        Path target = path(to);
        if (Files.exists(target)) throw new FileAlreadyExistsException("A preset with that name exists");
        Files.move(path(from), target);
    }

    public void exportTo(String name, Path out) throws IOException { writeAtomically(out, read(path(name))); }

    /** Validates by decoding into the live config, then restores it, so importing never changes settings. */
    public String importFrom(Path file) throws IOException, ConfigCodec.InvalidConfig {
        String json = read(file);
        String before = ConfigCodec.encode();
        ConfigCodec.decode(json);
        ConfigCodec.decode(before);
        String base = file.getFileName().toString().replaceFirst("\\.json$", "");
        String name = cleanName(base);
        for (int i = 2; Files.exists(path(name)); i++) name = cleanName(base) + " " + i;
        writeAtomically(path(name), json);
        return name;
    }
}
