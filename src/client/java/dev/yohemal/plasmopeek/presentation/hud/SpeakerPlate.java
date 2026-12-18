package dev.yohemal.plasmopeek.presentation.hud;

import dev.yohemal.plasmopeek.core.speaker.HudSettings;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Side;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Theme;
import dev.yohemal.plasmopeek.presentation.compat.GameUi;
import net.minecraft.client.gui.Font;

import static dev.yohemal.plasmopeek.presentation.hud.SpeakerLayout.HEAD;
import static dev.yohemal.plasmopeek.presentation.hud.SpeakerLayout.PLATE;

final class SpeakerPlate {
    private SpeakerPlate() {}

    static int withOpacity(int color, int percent) {
        int alpha = ((color >>> 24) * percent + 50) / 100;
        return (alpha << 24) | (color & 0xFFFFFF);
    }

    static int textColor(Theme theme, int opacity) {
        // Minecraft's text shader discards glyphs below 0.1 alpha. Keep IDs and +N visible
        // even when there is no plate behind them. Faces and plates use the exact setting.
        return withOpacity(theme == Theme.LIGHT ? 0xFF14202B : 0xFFFFFFFF, Math.max(10, opacity));
    }

    static void head(GameUi gui, Theme theme, int x, int y, int opacity) {
        background(gui, theme, x, y, x + HEAD, y + HEAD, opacity, 0);
    }

    static void mutedMic(GameUi gui, int headX, int headY) {
        // Keep the mic and slash opaque regardless of idle opacity.
        int x = headX + HEAD - 9;
        int y = headY + HEAD - 8;
        int white = 0xFFFFFFFF;
        gui.fill(x + 3, y + 1, x + 6, y + 5, white);
        gui.fill(x + 1, y + 3, x + 2, y + 6, white);
        gui.fill(x + 7, y + 3, x + 8, y + 6, white);
        gui.fill(x + 2, y + 6, x + 7, y + 7, white);
        gui.fill(x + 4, y + 7, x + 5, y + 8, white);
        for (int i = 1; i <= 7; i++) {
            gui.fill(x + i, y + 8 - i, x + i + 1, y + 9 - i, 0xFFFF454F);
        }
    }

    static void label(GameUi gui, Font font, HudSettings settings, String text, int edge, int y, int opacity,
                      boolean counter) {
        boolean right = settings.position() == Side.RIGHT;
        int width = font.width(text) + (counter ? 8 : 13);
        int x = right ? edge - width : edge;
        var theme = settings.theme();
        background(gui, theme, x, y, x + width, y + (counter ? 13 : PLATE), opacity, counter ? 0 : right ? -1 : 1);
        gui.text(font, text, x + (counter ? 4 : right ? 7 : 6), y + (counter ? 3 : 4),
                textColor(theme, opacity), theme != Theme.LIGHT);
    }

    private static void background(GameUi gui, Theme theme, int x, int y, int end, int bottom, int opacity, int tip) {
        if (theme == Theme.TRANSPARENT) return;
        if (theme == Theme.MINECRAFT) {
            // Keep the pixel borders disjoint so idle and fading rows don't accumulate alpha.
            border(gui, x, y, end, bottom, withOpacity(0xFF100F11, opacity), withOpacity(0xFF100F11, opacity));
            border(gui, x + 1, y + 1, end - 1, bottom - 1, withOpacity(0xFFCDCDCD, opacity),
                    withOpacity(0xFF3B3B3B, opacity));
            gui.fill(x + 2, y + 2, end - 2, bottom - 2, withOpacity(0xF5666666, opacity));
            return;
        }
        int color = withOpacity(theme == Theme.LIGHT ? 0xF2F4F8FC : 0xD10B141D, opacity);
        gui.fill(tip < 0 ? x + 2 : x, y, tip > 0 ? end - 2 : end, bottom, color);
        if (tip != 0) {
            int step = tip < 0 ? x + 1 : end - 2;
            gui.fill(step, y + 1, step + 1, bottom - 1, color);
            gui.fill(step + tip, y + 2, step + tip + 1, bottom - 2, color);
        }
    }

    private static void border(GameUi gui, int x, int y, int end, int bottom, int highlight, int shade) {
        gui.fill(x, y, end, y + 1, highlight);
        gui.fill(x, y + 1, x + 1, bottom - 1, highlight);
        gui.fill(end - 1, y + 1, end, bottom - 1, shade);
        gui.fill(x, bottom - 1, end, bottom, shade);
    }
}
