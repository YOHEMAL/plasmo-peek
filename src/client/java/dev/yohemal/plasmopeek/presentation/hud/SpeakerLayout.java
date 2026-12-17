package dev.yohemal.plasmopeek.presentation.hud;

import dev.yohemal.plasmopeek.core.speaker.HudSettings;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Alignment;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Content;

record SpeakerLayout(int start, int step, int visible, boolean showMore) {
    static final int MARGIN = 8;
    static final int HEAD = 20;
    static final int PLATE = 16;
    private static final int GAP = 4;
    private static final int MORE_HEIGHT = 13;
    private static final int ID_LIMIT = 10;

    static SpeakerLayout vertical(int height, int count, HudSettings settings) {
        int step = (settings.content() == Content.ID_ONLY ? PLATE : HEAD) + GAP;
        // Keep the edge margin fixed in screen coordinates. Row sizes are in unscaled HUD units.
        int room = Math.max(0, height - 2 * MARGIN) * 100 / settings.scalePercent();
        int capacity = (room + GAP) / step;
        boolean more = count > capacity && room >= step + MORE_HEIGHT;
        if (more) {
            capacity = (room - MORE_HEIGHT) / step;
        }
        int rows = Math.min(count, capacity);
        int used = Math.max(0, rows * step + (more ? MORE_HEIGHT : -GAP));
        int start = settings.alignment() == Alignment.TOP ? MARGIN : (height - Math.round(used * settings.scale())) / 2;
        return new SpeakerLayout(start, step, rows, more);
    }

    static String displayName(String name) {
        if (name.codePointCount(0, name.length()) <= ID_LIMIT) {
            return name;
        }
        return name.substring(0, name.offsetByCodePoints(0, ID_LIMIT - 3)) + "...";
    }
}
