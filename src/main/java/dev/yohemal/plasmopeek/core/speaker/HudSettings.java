package dev.yohemal.plasmopeek.core.speaker;

public record HudSettings(Side position, Alignment alignment, Content content, boolean alwaysShow, int idleOpacity,
                          int scalePercent) {
    public enum Side { LEFT, RIGHT }
    public enum Alignment { CENTER, TOP }
    public enum Content { BOTH, ICON_ONLY, ID_ONLY }

    public static final int MIN_IDLE_OPACITY = 1;
    public static final int MAX_IDLE_OPACITY = 99;
    public static final int MIN_SCALE = 50;
    public static final int MAX_SCALE = 200;
    public static final HudSettings DEFAULT = new HudSettings(Side.LEFT, Alignment.CENTER, Content.BOTH, false, 30);

    public HudSettings(Side position, Alignment alignment, Content content, boolean alwaysShow, int idleOpacity) {
        this(position, alignment, content, alwaysShow, idleOpacity, 100);
    }

    public HudSettings {
        idleOpacity = Math.max(MIN_IDLE_OPACITY, Math.min(MAX_IDLE_OPACITY, idleOpacity));
        scalePercent = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scalePercent));
    }

    public float scale() {
        return scalePercent / 100f;
    }
}
