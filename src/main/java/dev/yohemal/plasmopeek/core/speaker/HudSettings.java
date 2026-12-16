package dev.yohemal.plasmopeek.core.speaker;

public record HudSettings(Side position, Alignment alignment, Content content, boolean alwaysShow, int idleOpacity) {
    public enum Side { LEFT, RIGHT }
    public enum Alignment { CENTER, TOP }
    public enum Content { BOTH, ICON_ONLY, ID_ONLY }

    public static final int MIN_IDLE_OPACITY = 1;
    public static final int MAX_IDLE_OPACITY = 99;
    public static final HudSettings DEFAULT = new HudSettings(Side.LEFT, Alignment.CENTER, Content.BOTH, false, 30);

    public HudSettings {
        idleOpacity = Math.max(MIN_IDLE_OPACITY, Math.min(MAX_IDLE_OPACITY, idleOpacity));
    }
}
