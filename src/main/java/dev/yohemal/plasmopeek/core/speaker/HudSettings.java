package dev.yohemal.plasmopeek.core.speaker;

public record HudSettings(Side position, Alignment alignment, Content content, boolean alwaysShow, int idleOpacity,
                          int scalePercent, Theme theme, Animation animation) {
    public enum Side { LEFT, RIGHT }
    public enum Alignment { CENTER, TOP }
    public enum Content { BOTH, ICON_ONLY, ID_ONLY }
    public enum Theme { DARK, LIGHT, MINECRAFT, TRANSPARENT }
    public enum Animation { BOUNCE, SLIDE, FADE, ZOOM, NONE }

    public static final int MIN_IDLE_OPACITY = 1;
    public static final int MAX_IDLE_OPACITY = 99;
    public static final int MIN_SCALE = 50;
    public static final int MAX_SCALE = 200;
    public static final HudSettings DEFAULT = new HudSettings(Side.LEFT, Alignment.CENTER, Content.BOTH, false, 30);

    public HudSettings(Side position, Alignment alignment, Content content, boolean alwaysShow, int idleOpacity) {
        this(position, alignment, content, alwaysShow, idleOpacity, 100);
    }

    public HudSettings(Side position, Alignment alignment, Content content, boolean alwaysShow, int idleOpacity,
                       int scalePercent) {
        this(position, alignment, content, alwaysShow, idleOpacity, scalePercent, Theme.DARK, Animation.BOUNCE);
    }

    public HudSettings {
        idleOpacity = Math.max(MIN_IDLE_OPACITY, Math.min(MAX_IDLE_OPACITY, idleOpacity));
        scalePercent = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scalePercent));
    }

    public float scale() {
        return scalePercent / 100f;
    }

    public Animation effectiveAnimation() {
        return content == Content.ID_ONLY && animation == Animation.BOUNCE ? Animation.NONE : animation;
    }
}
