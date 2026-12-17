package dev.yohemal.plasmopeek.presentation.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HeadPixelsTest {
    @Test
    void opaqueGlassesHideTheEyesEvenWhenTheHeadIsFaded() {
        var face = HeadPixels.compose((x, y) -> x < 40 ? 0xFF993399 : 0xFF101010);
        for (int color : face) {
            assertEquals(0x4D101010, SpeakerPlate.withOpacity(color, 30));
            assertEquals(0xA6101010, SpeakerPlate.withOpacity(color, 65));
        }
    }

    @Test
    void samplesTheMatchingFaceAndHatPixelsAndPreservesPartialAlpha() {
        var face = HeadPixels.compose((x, y) -> {
            if (x == 8 && y == 8) return 0xFF123456;
            if (x == 15 && y == 15) return 0xFF0000FF;
            if (x == 47 && y == 15) return 0x80FF0000;
            return 0x00FFFFFF;
        });
        assertEquals(0xFF123456, face[0]);
        assertEquals(0xFF80007F, face[63]);
        assertEquals(0x0380007F, SpeakerPlate.withOpacity(face[63], 1));
        assertEquals(0xFC80007F, SpeakerPlate.withOpacity(face[63], 99));
    }
}
