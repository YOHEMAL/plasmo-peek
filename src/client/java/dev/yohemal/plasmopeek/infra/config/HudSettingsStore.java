package dev.yohemal.plasmopeek.infra.config;

import dev.yohemal.plasmopeek.core.speaker.HudSettings;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Alignment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class HudSettingsStore {
    private static final Logger LOG = LoggerFactory.getLogger("plasmo_peek");
    private final Path file;
    private volatile HudSettings current = HudSettings.DEFAULT;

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
                current = new HudSettings(
                        option(properties, "position", defaults.position()),
                        option(properties, "alignment", legacyTop ? Alignment.TOP : defaults.alignment()),
                        option(properties, "content", defaults.content()),
                        Boolean.parseBoolean(properties.getProperty("alwaysShow")),
                        idleOpacity(properties));
            } catch (IOException | IllegalArgumentException error) {
                LOG.warn("Could not read {}, using defaults", source, error);
            }
        }
    }

    private static int idleOpacity(Properties properties) {
        try {
            return Integer.parseInt(properties.getProperty("idleOpacity", String.valueOf(HudSettings.DEFAULT.idleOpacity())));
        } catch (NumberFormatException error) {
            return HudSettings.DEFAULT.idleOpacity();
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

    public boolean save(HudSettings selected) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, """
                    position=%s
                    alignment=%s
                    content=%s
                    alwaysShow=%s
                    idleOpacity=%d
                    """.formatted(selected.position(), selected.alignment(), selected.content(), selected.alwaysShow(),
                    selected.idleOpacity()));
            current = selected;
            return true;
        } catch (IOException error) {
            LOG.error("Could not save {}", file, error);
            return false;
        }
    }
}
