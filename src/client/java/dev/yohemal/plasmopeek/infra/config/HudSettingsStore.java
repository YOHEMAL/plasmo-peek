package dev.yohemal.plasmopeek.infra.config;

import dev.yohemal.plasmopeek.core.speaker.HudSettings;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Alignment;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Animation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

public final class HudSettingsStore {
    private static final Logger LOG = LoggerFactory.getLogger("plasmo_peek");
    private final Path file;
    private volatile HudSettings current = HudSettings.DEFAULT;
    private volatile CompletableFuture<Boolean> pending = CompletableFuture.completedFuture(true);

    public HudSettingsStore(Path configDir) {
        file = configDir.resolve("plasmo_peek.properties");
        Path source = Files.notExists(file) ? configDir.resolve("plasmo_popper.properties") : file;
        if (Files.exists(source)) {
            try (var reader = Files.newBufferedReader(source)) {
                var properties = new Properties();
                properties.load(reader);
                var defaults = HudSettings.DEFAULT;
                // The former horizontal strip becomes a top-aligned list on the left.
                boolean legacyTop = "TOP".equals(properties.getProperty("position"));
                var legacyAnimation = "false".equalsIgnoreCase(properties.getProperty("headBounce"))
                        ? Animation.NONE : defaults.animation();
                current = new HudSettings(
                        option(properties, "position", defaults.position()),
                        option(properties, "alignment", legacyTop ? Alignment.TOP : defaults.alignment()),
                        option(properties, "content", defaults.content()),
                        Boolean.parseBoolean(properties.getProperty("alwaysShow")),
                        number(properties, "idleOpacity", defaults.idleOpacity()),
                        number(properties, "scalePercent", defaults.scalePercent()),
                        option(properties, "theme", defaults.theme()),
                        option(properties, "animation", legacyAnimation));
            } catch (IOException | IllegalArgumentException error) {
                LOG.warn("Could not read {}, using defaults", source, error);
            }
        }
    }

    private static int number(Properties properties, String key, int fallback) {
        try {
            return Integer.parseInt(properties.getProperty(key, String.valueOf(fallback)));
        } catch (NumberFormatException error) {
            return fallback;
        }
    }

    private static <E extends Enum<E>> E option(Properties properties, String key, E fallback) {
        try {
            return Enum.valueOf(fallback.getDeclaringClass(), properties.getProperty(key, fallback.name()));
        } catch (IllegalArgumentException error) {
            return fallback;
        }
    }

    public HudSettings current() {
        return current;
    }

    public synchronized CompletionStage<Boolean> save(HudSettings selected) {
        if (selected.equals(current) && !saveFailed()) {
            return pending;
        }
        current = selected;
        // Serialize writes across screens and skip slider positions superseded before their turn.
        pending = pending.thenApplyAsync(ignored -> current != selected || write(selected));
        return pending;
    }

    public boolean saveFailed() {
        return !pending.getNow(true);
    }

    public boolean flush() {
        return pending.join();
    }

    private boolean write(HudSettings selected) {
        try {
            Files.createDirectories(file.getParent());
            String data = """
                    position=%s
                    alignment=%s
                    content=%s
                    alwaysShow=%s
                    idleOpacity=%d
                    scalePercent=%d
                    theme=%s
                    animation=%s
                    """.formatted(selected.position(), selected.alignment(), selected.content(), selected.alwaysShow(),
                    selected.idleOpacity(), selected.scalePercent(), selected.theme(), selected.animation());
            if (Files.isDirectory(file)) throw new IOException("Expected a settings file, found a directory");
            // Profiles can share one settings file. Replacing the link would silently detach this profile.
            if (Files.isSymbolicLink(file)) {
                Files.writeString(file, data);
                return true;
            }
            Path temporary = Files.createTempFile(file.getParent(), "plasmo_peek", ".tmp");
            try {
                Files.writeString(temporary, data);
                try {
                    Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException | FileAlreadyExistsException error) {
                    Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
            return true;
        } catch (IOException | SecurityException error) {
            LOG.error("Could not save {}", file, error);
            return false;
        }
    }
}
