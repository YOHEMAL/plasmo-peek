package dev.yohemal.plasmopopper.infra.config;

import dev.yohemal.plasmopopper.core.speaker.HudSettings;
import dev.yohemal.plasmopopper.core.speaker.HudSettings.Alignment;
import dev.yohemal.plasmopopper.core.speaker.HudSettings.Content;
import dev.yohemal.plasmopopper.core.speaker.HudSettings.Side;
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
        var file = dir.resolve("config/plasmo_popper.properties");
        var store = new HudSettingsStore(file);
        assertEquals(HudSettings.DEFAULT, store.current());
        for (var side : Side.values()) {
            for (var alignment : Alignment.values()) {
                for (var content : Content.values()) {
                    for (boolean always : new boolean[]{true, false}) {
                        var options = new HudSettings(side, alignment, content, always, 65);
                        assertTrue(store.save(options));
                        assertEquals(options, store.current());
                        assertEquals(options, new HudSettingsStore(file).current());
                    }
                }
            }
        }
    }

    @Test
    void opacityBoundsAndInvalidValues() throws IOException {
        var file = dir.resolve("plasmo_popper.properties");
        Files.writeString(file, "alwaysShow=true\nidleOpacity=-1\n");
        var minimum = new HudSettingsStore(file).current();
        assertEquals(1, minimum.idleOpacity());
        Files.writeString(file, "alwaysShow=true\nidleOpacity=101\n");
        assertEquals(99, new HudSettingsStore(file).current().idleOpacity());
        Files.writeString(file, "alwaysShow=true\nidleOpacity=invalid\n");
        var fallback = new HudSettingsStore(file).current();
        assertEquals(30, fallback.idleOpacity());
        assertTrue(fallback.alwaysShow());
    }

    @Test
    void legacyPositionAndUnknownOptionsDoNotResetOtherChoices() throws IOException {
        var file = dir.resolve("plasmo_popper.properties");
        Files.writeString(file, "position=TOP\n");
        assertEquals(new HudSettings(Side.LEFT, Alignment.TOP, Content.BOTH, false, 30), new HudSettingsStore(file).current());
        Files.writeString(file, "position=RIGHT\n");
        assertEquals(new HudSettings(Side.RIGHT, Alignment.CENTER, Content.BOTH, false, 30), new HudSettingsStore(file).current());
        Files.writeString(file, "position=RIGHT\ncontent=unknown\nalignment=TOP\nalwaysShow=true\n");
        assertEquals(new HudSettings(Side.RIGHT, Alignment.TOP, Content.BOTH, true, 30), new HudSettingsStore(file).current());
    }
}
