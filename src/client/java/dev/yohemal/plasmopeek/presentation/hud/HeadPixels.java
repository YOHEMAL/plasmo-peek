package dev.yohemal.plasmopeek.presentation.hud;

import java.util.function.IntBinaryOperator;

public final class HeadPixels {
    public static final int SIZE = 8;

    private HeadPixels() {}

    // Minecraft makes the base face opaque. Bake the hat at its original alpha before fading the icon.
    public static int[] compose(IntBinaryOperator pixel) {
        int[] face = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int base = pixel.applyAsInt(8 + x, 8 + y);
                int hat = pixel.applyAsInt(40 + x, 8 + y);
                int alpha = hat >>> 24;
                int color = 0xFF000000;
                for (int shift = 0; shift <= 16; shift += 8) {
                    int under = (base >>> shift) & 255;
                    int over = (hat >>> shift) & 255;
                    color |= ((under * (255 - alpha) + over * alpha + 127) / 255) << shift;
                }
                face[y * SIZE + x] = color;
            }
        }
        return face;
    }
}
