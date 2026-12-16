package dev.yohemal.plasmopeek.infra.config;

import dev.yohemal.plasmopeek.core.speaker.HudSettings;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Alignment;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Content;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Side;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class HudSettingsStoreTest {
    @TempDir Path dir;

    @Test
    void allOptionsRoundTrip() {
        var configDir = dir.resolve("config");
        var store = new HudSettingsStore(configDir);
        assertEquals(HudSettings.DEFAULT, store.current());
        for (var side : Side.values()) {
            for (var alignment : Alignment.values()) {
                for (var content : Content.values()) {
                    for (boolean always : new boolean[]{true, false}) {
                        var options = new HudSettings(side, alignment, content, always, 65);
                        assertTrue(store.save(options));
                        assertEquals(options, store.current());
                        assertEquals(options, new HudSettingsStore(configDir).current());
                    }
                }
            }
        }
    }

    @Test
    void readsOldSettingsUntilPeekSettingsAreSaved() throws IOException {
        var oldFile = dir.resolve("plasmo_popper.properties");
        var newFile = dir.resolve("plasmo_peek.properties");
        String original = "position=RIGHT\ncontent=ID_ONLY\nalwaysShow=true\nidleOpacity=65\n";
        Files.writeString(oldFile, original);

        var store = new HudSettingsStore(dir);
        assertEquals(new HudSettings(Side.RIGHT, Alignment.CENTER, Content.ID_ONLY, true, 65), store.current());
        assertFalse(Files.exists(newFile));
        assertTrue(store.save(HudSettings.DEFAULT));
        assertTrue(Files.exists(newFile));
        assertEquals(original, Files.readString(oldFile));
        assertEquals(HudSettings.DEFAULT, new HudSettingsStore(dir).current());
    }

    @Test
    void opacityBoundsAndInvalidValues() throws IOException {
        var file = dir.resolve("plasmo_peek.properties");
        Files.writeString(file, "alwaysShow=true\nidleOpacity=-1\n");
        var minimum = new HudSettingsStore(dir).current();
        assertEquals(1, minimum.idleOpacity());
        Files.writeString(file, "alwaysShow=true\nidleOpacity=101\n");
        assertEquals(99, new HudSettingsStore(dir).current().idleOpacity());
        Files.writeString(file, "alwaysShow=true\nidleOpacity=invalid\n");
        var fallback = new HudSettingsStore(dir).current();
        assertEquals(30, fallback.idleOpacity());
        assertTrue(fallback.alwaysShow());
    }

    @Test
    void legacyPositionAndUnknownOptionsDoNotResetOtherChoices() throws IOException {
        var file = dir.resolve("plasmo_peek.properties");
        Files.writeString(file, "position=TOP\n");
        assertEquals(new HudSettings(Side.LEFT, Alignment.TOP, Content.BOTH, false, 30), new HudSettingsStore(dir).current());
        Files.writeString(file, "position=RIGHT\n");
        assertEquals(new HudSettings(Side.RIGHT, Alignment.CENTER, Content.BOTH, false, 30), new HudSettingsStore(dir).current());
        Files.writeString(file, "position=RIGHT\ncontent=unknown\nalignment=TOP\nalwaysShow=true\n");
        assertEquals(new HudSettings(Side.RIGHT, Alignment.TOP, Content.BOTH, true, 30), new HudSettingsStore(dir).current());
    }
}
