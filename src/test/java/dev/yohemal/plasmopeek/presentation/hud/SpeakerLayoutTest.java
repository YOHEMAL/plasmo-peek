package dev.yohemal.plasmopeek.presentation.hud;

import dev.yohemal.plasmopeek.core.speaker.HudSettings;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Alignment;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Animation;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Content;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Side;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Theme;
import org.junit.jupiter.api.Test;

import static dev.yohemal.plasmopeek.presentation.hud.SpeakerLayout.*;
import static org.junit.jupiter.api.Assertions.*;

class SpeakerLayoutTest {
    @Test
    void headBounceStaysInsideTheRowGapAndScreen() {
        assertEquals(0f, SpeakerAnimation.at(HudSettings.DEFAULT, 0).headLift());
        assertEquals(2.25f, SpeakerAnimation.at(HudSettings.DEFAULT, 60_000_000L).headLift());
        float peak = SpeakerAnimation.at(HudSettings.DEFAULT, 120_000_000L).headLift();
        assertEquals(3f, peak);
        assertEquals(2.25f, SpeakerAnimation.at(HudSettings.DEFAULT, 180_000_000L).headLift());
        assertEquals(0f, SpeakerAnimation.at(HudSettings.DEFAULT, 240_000_000L).headLift());
        assertEquals(0f, SpeakerAnimation.at(HudSettings.DEFAULT, 10_000_000_000L).headLift());
        for (var content : Content.values()) {
            var settings = new HudSettings(Side.RIGHT, Alignment.TOP, content, true, 30, 200);
            assertEquals(content != Content.ID_ONLY, settings.effectiveAnimation() == Animation.BOUNCE);
            if (settings.effectiveAnimation() == Animation.BOUNCE) {
                var layout = vertical(240, 3, settings);
                assertTrue(layout.start() > peak * settings.scale());
                assertTrue(layout.step() - peak > HEAD);
            }
            var off = new HudSettings(Side.LEFT, Alignment.CENTER, content, false, 30, 100,
                    Theme.DARK, Animation.NONE);
            assertEquals(Animation.NONE, off.effectiveAnimation());
        }
    }

    @Test
    void onlyHeadBounceRepeatsEvery1300MillisecondsDuringContinuousSpeech() {
        for (boolean always : new boolean[]{false, true}) {
            for (var content : Content.values()) {
                for (var animation : Animation.values()) {
                    var settings = new HudSettings(Side.LEFT, Alignment.TOP, content, always, 30, 100, Theme.DARK, animation);
                    boolean repeats = animation == Animation.BOUNCE && content != Content.ID_ONLY;
                    for (long cycle : new long[]{1, 2, 10000}) {
                        long start = cycle * 1_300_000_000L;
                        assertEquals(SpeakerAnimation.STILL, SpeakerAnimation.at(settings, start - 1));
                        assertEquals(0f, SpeakerAnimation.at(settings, start).headLift());
                        assertEquals(repeats ? new SpeakerAnimation(0, 1, 3, 100) : SpeakerAnimation.STILL,
                                SpeakerAnimation.at(settings, start + 120_000_000L));
                        assertEquals(SpeakerAnimation.STILL, SpeakerAnimation.at(settings, start + 240_000_000L));
                    }
                }
            }
        }
    }

    @Test
    void rowAnimationsStartAtTheSelectedEdgeAndSettleForEveryContentMode() {
        for (var side : Side.values()) {
            for (var content : Content.values()) {
                for (var animation : Animation.values()) {
                    var settings = new HudSettings(side, Alignment.CENTER, content, true, 30, 150, Theme.LIGHT, animation);
                    var mid = SpeakerAnimation.at(settings, 120_000_000L);
                    switch (settings.effectiveAnimation()) {
                        case SLIDE -> assertEquals(side == Side.RIGHT ? 3f : -3f, mid.offsetX());
                        case FADE -> assertEquals(65, mid.opacity());
                        case ZOOM -> assertEquals(0.925f, mid.scale(), 0.0001f);
                        case BOUNCE -> assertEquals(3f, mid.headLift());
                        case NONE -> assertEquals(SpeakerAnimation.STILL, mid);
                    }
                    assertEquals(SpeakerAnimation.STILL, SpeakerAnimation.at(settings, 240_000_000L));
                    assertEquals(SpeakerAnimation.STILL, SpeakerAnimation.at(settings, 5_000_000_000L));
                }
            }
        }
    }

    @Test
    void fadeStartsAtIdleOpacityOnlyForAlwaysVisibleLists() {
        for (boolean always : new boolean[]{false, true}) {
            var settings = new HudSettings(Side.LEFT, Alignment.TOP, Content.BOTH, always, 65, 100,
                    Theme.TRANSPARENT, Animation.FADE);
            int previous = SpeakerAnimation.at(settings, 0).opacity();
            assertEquals(always ? 65 : 0, previous);
            for (int ms = 10; ms <= 240; ms += 10) {
                int opacity = SpeakerAnimation.at(settings, ms * 1_000_000L).opacity();
                assertTrue(opacity >= previous && opacity <= 100);
                previous = opacity;
            }
            assertEquals(100, previous);
        }
    }

    @Test
    void textStaysAboveTheShaderCutoffWhileIconsAndBackgroundsCanBeFainter() {
        for (var theme : Theme.values()) {
            for (int percent = 1; percent <= 100; percent++) {
                int text = SpeakerPlate.textColor(theme, percent);
                assertEquals(Math.round(255 * Math.max(10, percent) / 100f), text >>> 24);
                assertEquals(theme == Theme.LIGHT ? 0x14202B : 0xFFFFFF, text & 0xFFFFFF);
            }
        }
    }

    @Test
    void percentScalesOnlyTheAlphaOfTheSkinAndBackground() {
        assertEquals(0x4DFFFFFF, SpeakerPlate.withOpacity(0xFFFFFFFF, 30));
        assertEquals(0x3F0B141D, SpeakerPlate.withOpacity(0xD10B141D, 30));
        assertEquals(0xA6FFFFFF, SpeakerPlate.withOpacity(0xFFFFFFFF, 65));
        assertEquals(0xD10B141D, SpeakerPlate.withOpacity(0xD10B141D, 100));
        assertEquals(0x03FFFFFF, SpeakerPlate.withOpacity(0xFFFFFFFF, 1));
        assertEquals(0xFCFFFFFF, SpeakerPlate.withOpacity(0xFFFFFFFF, 99));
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
