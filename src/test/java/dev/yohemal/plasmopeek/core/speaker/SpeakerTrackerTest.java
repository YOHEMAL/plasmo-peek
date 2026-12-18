package dev.yohemal.plasmopeek.core.speaker;

import dev.yohemal.plasmopeek.core.speaker.impl.SpeakerTracker;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SpeakerTrackerTest {
    private final SpeakerTracker tracker = new SpeakerTracker();
    private final UUID first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();

    @Test
    void repeatsDoNotDuplicateOrReorderSpeakers() {
        tracker.hear(first, "One");
        tracker.hear(second, "Two");
        tracker.finishTick();
        tracker.hear(second, "Two");
        tracker.hear(first, "One");
        tracker.hear(first, "One");
        tracker.finishTick();
        assertEquals(List.of(first, second), tracker.visible().stream().map(Speaker::id).toList());
        tracker.clear();
        assertTrue(tracker.visible().isEmpty());
    }

    @Test
    void speakingTimeSurvivesRepeatedFramesAndResetsOnSilenceRemovalAndDisconnect() {
        tracker.hear(first, "One");
        tracker.finishTick();
        long sample = System.nanoTime() + 1_000_000L;
        long elapsed = tracker.speakingNanos(first, sample);
        assertTrue(elapsed >= 1_000_000L);
        tracker.hear(second, "Two");
        tracker.nearby(first, "One");
        tracker.hear(first, "One");
        tracker.hear(first, "One");
        tracker.finishTick();
        assertEquals(elapsed, tracker.speakingNanos(first, sample));
        tracker.nearby(first, "One");
        tracker.finishTick();
        assertEquals(0, tracker.speakingNanos(first, sample));
        assertEquals(0, tracker.speakingNanos(second, sample));
        tracker.hear(first, "One");
        tracker.finishTick();
        long later = System.nanoTime() + 1_000_000L;
        assertTrue(tracker.speakingNanos(first, later) >= 1_000_000L);
        tracker.clear();
        assertEquals(0, tracker.speakingNanos(first, later));
    }

    @Test
    void muteStopsMotionWinsOverEchoesAndPreservesIdleOrder() {
        tracker.nearby(first, "Me");
        tracker.nearby(second, "Other");
        tracker.finishTick();
        var idle = List.copyOf(tracker.visible());
        tracker.hear(first, "Me");
        tracker.finishTick();
        for (boolean echoFirst : List.of(false, true)) {
            if (echoFirst) tracker.hear(first, "Me");
            tracker.mutedSelf(first, "Me");
            if (!echoFirst) tracker.hear(first, "Me");
            tracker.hear(second, "Other");
            tracker.finishTick();
            assertEquals(List.of(new Speaker(second, "Other", true), new Speaker(first, "Me", Speaker.State.MUTED)),
                    tracker.visible());
            assertEquals(0L, tracker.speakingNanos(first, System.nanoTime() + 1_420_000_000L));
        }
        tracker.nearby(second, "Other");
        tracker.nearby(first, "Me");
        tracker.finishTick();
        assertEquals(idle, tracker.visible());
    }

    @Test
    void silenceRemovesHeadsAtTheNextUpdate() {
        tracker.hear(first, "One");
        tracker.hear(second, "Two");
        tracker.finishTick();
        tracker.hear(first, "One");
        tracker.finishTick();
        assertEquals(List.of(new Speaker(first, "One", true)), List.copyOf(tracker.visible()));
        tracker.finishTick();
        assertTrue(tracker.visible().isEmpty());
    }

    @Test
    void activeWinsInBothObservationOrdersAndSilenceRestoresTheOriginalOrder() {
        var third = UUID.randomUUID();
        tracker.nearby(first, "One");
        tracker.nearby(second, "Two");
        tracker.nearby(third, "Three");
        tracker.finishTick();
        var idle = List.copyOf(tracker.visible());
        assertTrue(idle.stream().noneMatch(Speaker::speaking));
        tracker.hear(third, "Three");
        tracker.nearby(third, "Three");
        tracker.nearby(second, "Two");
        tracker.hear(second, "Two");
        tracker.nearby(first, "One");
        tracker.finishTick();
        assertEquals(List.of(new Speaker(second, "Two", true), new Speaker(third, "Three", true),
                new Speaker(first, "One", false)), tracker.visible());
        tracker.nearby(second, "Two");
        tracker.nearby(first, "One");
        tracker.nearby(third, "Three");
        tracker.finishTick();
        assertEquals(idle, tracker.visible());
        tracker.hear(third, "Three");
        tracker.finishTick();
        assertEquals(List.of(new Speaker(third, "Three", true)), tracker.visible());
    }

    @Test
    void missingIdentityIsIgnored() {
        tracker.hear(null, "Name");
        tracker.hear(first, " ");
        tracker.hear(first, null);
        tracker.finishTick();
        assertTrue(tracker.visible().isEmpty());
    }
}
