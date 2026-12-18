package dev.yohemal.plasmopeek.presentation.hud;

import dev.yohemal.plasmopeek.core.speaker.HudSettings;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Animation;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Side;

/** Relative to the row's outer edge. The list layout itself stays still. */
record SpeakerAnimation(float offsetX, float scale, float headLift, int opacity) {
    static final SpeakerAnimation STILL = new SpeakerAnimation(0, 1, 0, 100);
    private static final long DURATION_NANOS = 240_000_000L;
    private static final long BOUNCE_INTERVAL_NANOS = 1_300_000_000L;

    static SpeakerAnimation at(HudSettings settings, long elapsedNanos) {
        var animation = settings.effectiveAnimation();
        if (animation == Animation.BOUNCE) elapsedNanos %= BOUNCE_INTERVAL_NANOS;
        if (elapsedNanos >= DURATION_NANOS) return STILL;
        float t = Math.max(0, elapsedNanos) / (float) DURATION_NANOS;
        float remaining = (1 - t) * (1 - t);
        return switch (animation) {
            case BOUNCE -> new SpeakerAnimation(0, 1, 3 * 4 * t * (1 - t), 100);
            case SLIDE -> new SpeakerAnimation((settings.position() == Side.RIGHT ? 12 : -12) * remaining, 1, 0, 100);
            case FADE -> {
                int start = settings.alwaysShow() ? settings.idleOpacity() : 0;
                yield new SpeakerAnimation(0, 1, 0, start + Math.round((100 - start) * t));
            }
            case ZOOM -> new SpeakerAnimation(0, 1 - 0.3f * remaining, 0, 100);
            case NONE -> STILL;
        };
    }
}
