package dev.yohemal.plasmopeek.presentation.hud;

import dev.yohemal.plasmopeek.core.speaker.HudSettings;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Alignment;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Content;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Side;
import org.junit.jupiter.api.Test;

import static dev.yohemal.plasmopeek.presentation.hud.SpeakerLayout.*;
import static org.junit.jupiter.api.Assertions.*;

class SpeakerLayoutTest {
    @Test
    void percentScalesOnlyTheAlphaOfTheSkinTextAndBackground() {
        assertEquals(0x4DFFFFFF, SpeakerHud.withOpacity(0xFFFFFFFF, 30));
        assertEquals(0x3F0B141D, SpeakerHud.withOpacity(0xD10B141D, 30));
        assertEquals(0xA6FFFFFF, SpeakerHud.withOpacity(0xFFFFFFFF, 65));
        assertEquals(0xD10B141D, SpeakerHud.withOpacity(0xD10B141D, 100));
        assertEquals(0x03FFFFFF, SpeakerHud.withOpacity(0xFFFFFFFF, 1));
        assertEquals(0xFCFFFFFF, SpeakerHud.withOpacity(0xFFFFFFFF, 99));
    }

    @Test
    void sideRowsStayCentered() {
        var side = vertical(240, 3, HudSettings.DEFAULT);
        assertEquals(3, side.visible());
        assertEquals(120, side.start() + 34);
        assertFalse(side.showMore());
    }

    @Test
    void allPositionsUseTheSameLimitIncludingThreeLiteralDots() {
        assertEquals("Player123", displayName("Player123"));
        assertEquals("Player1234", displayName("Player1234"));
        assertEquals("Player1...", displayName("Player12345"));
        assertEquals("BluePen...", displayName("BluePenguin"));
        assertEquals("Player𠮷...", displayName("Player𠮷ABCDE"));
    }

    @Test
    void scaledListFitsWithFixedMarginsAndRoomForTheOverflowCount() {
        for (int percent = 50; percent <= 200; percent++) {
            for (var alignment : Alignment.values()) {
                for (var content : Content.values()) {
                    var options = new HudSettings(Side.RIGHT, alignment, content, true, 30, percent);
                    var list = vertical(241, 100, options);
                    assertTrue(list.showMore());
                    float height = (list.visible() * list.step() + 13) * options.scale();
                    assertTrue(list.start() >= MARGIN && list.start() + height <= 241 - MARGIN + 0.5f);
                    assertTrue(height + list.step() * options.scale() > 241 - 2 * MARGIN);
                    if (alignment == Alignment.TOP) assertEquals(MARGIN, list.start());
                    else assertEquals(120.5f, list.start() + height / 2, 0.76f);
                }
            }
        }
    }

    @Test
    void everySideAlignmentAndContentFitsInsideTheWindow() {
        assertArrayEquals(new Side[]{Side.LEFT, Side.RIGHT}, Side.values());
        for (var side : Side.values()) {
            for (var alignment : Alignment.values()) {
                for (var content : Content.values()) {
                    var settings = new HudSettings(side, alignment, content, true, 30);
                    for (int height : new int[]{240, 271, 360, 480, 1080}) {
                        for (int count = 1; count <= 100; count++) {
                            var list = vertical(height, count, settings);
                            assertEquals(count > list.visible(), list.showMore());
                            assertEquals(content == Content.ID_ONLY ? 20 : 24, list.step());
                            int used = list.visible() * list.step() + (list.showMore() ? 13 : -4);
                            assertEquals(alignment == Alignment.TOP ? MARGIN : (height - used) / 2, list.start());
                            assertTrue(list.start() >= MARGIN && list.start() + used <= height - MARGIN);
                            assertTrue(count == list.visible() || used + list.step() > height - 2 * MARGIN);
                        }
                    }
                }
            }
        }
    }
}
