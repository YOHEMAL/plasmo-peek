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
                        store.save(options);
                        assertEquals(options, store.current());
                        assertTrue(store.flush());
                        assertEquals(options, new HudSettingsStore(configDir).current());
                    }
                }
            }
        }
    }

    @Test
    void displaySizeDefaultsClampsAndPersistsIndependentlyOfOpacity() throws IOException {
        var file = dir.resolve("plasmo_peek.properties");
        for (String value : new String[]{"", "scalePercent=invalid"}) {
            Files.writeString(file, "idleOpacity=84\n" + value);
            var options = new HudSettingsStore(dir).current();
            assertEquals(100, options.scalePercent());
            assertEquals(84, options.idleOpacity());
        }
        var store = new HudSettingsStore(dir);
        for (int percent : new int[]{25, 137, 251}) {
            var options = new HudSettings(Side.RIGHT, Alignment.TOP, Content.ICON_ONLY, false, 84, percent);
            store.save(options);
            assertTrue(store.flush());
            assertEquals(Math.max(50, Math.min(200, percent)), options.scalePercent());
            assertEquals(options, new HudSettingsStore(dir).current());
        }
    }

    @Test
    void rapidSliderChangesApplyImmediatelyAndPersistTheLastValue() {
        var store = new HudSettingsStore(dir);
        for (int percent = 1; percent <= 99; percent++) {
            var options = new HudSettings(Side.RIGHT, Alignment.TOP, Content.ID_ONLY, true, percent);
            store.save(options);
            assertEquals(options, store.current());
        }
        assertTrue(store.flush());
        assertEquals(new HudSettings(Side.RIGHT, Alignment.TOP, Content.ID_ONLY, true, 99),
                new HudSettingsStore(dir).current());
    }

    @Test
    void failedSaveKeepsLiveSettingsAndAllowsRetry() throws IOException {
        var configDir = Files.createFile(dir.resolve("config"));
        var store = new HudSettingsStore(configDir);
        var options = new HudSettings(Side.LEFT, Alignment.CENTER, Content.ICON_ONLY, true, 50);
        store.save(options);
        assertFalse(store.flush());
        assertTrue(store.saveFailed());
        assertEquals(options, store.current());

        Files.delete(configDir);
        store.save(options);
        assertTrue(store.flush());
        assertFalse(store.saveFailed());
        assertEquals(options, new HudSettingsStore(configDir).current());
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
        store.save(HudSettings.DEFAULT);
        assertTrue(store.flush());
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
