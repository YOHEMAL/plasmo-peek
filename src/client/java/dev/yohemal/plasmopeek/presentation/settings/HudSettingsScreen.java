package dev.yohemal.plasmopeek.presentation.settings;

import dev.yohemal.plasmopeek.core.speaker.HudSettings;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Alignment;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Animation;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Content;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Side;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Theme;
import dev.yohemal.plasmopeek.infra.config.HudSettingsStore;
import dev.yohemal.plasmopeek.presentation.hud.SpeakerHud;
import dev.yohemal.plasmopeek.presentation.compat.GameUi;
import dev.yohemal.plasmopeek.presentation.compat.SettingsBase;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.Locale;

import static dev.yohemal.plasmopeek.core.speaker.HudSettings.MAX_IDLE_OPACITY;
import static dev.yohemal.plasmopeek.core.speaker.HudSettings.MAX_SCALE;
import static dev.yohemal.plasmopeek.core.speaker.HudSettings.MIN_IDLE_OPACITY;
import static dev.yohemal.plasmopeek.core.speaker.HudSettings.MIN_SCALE;

public final class HudSettingsScreen extends SettingsBase {
    private static final int CONTROLS_HEIGHT = 136;
    private final Screen parent;
    private final HudSettingsStore settings;
    private CycleButton<Boolean> always;
    private CycleButton<Content> content;
    private CycleButton<Side> position;
    private CycleButton<Alignment> alignment;
    private CycleButton<Theme> theme;
    private CycleButton<Animation> animation;
    private Button replay;
    private long previewStartNanos;
    private SettingSlider opacity;
    private SettingSlider scale;

    public HudSettingsScreen(Screen parent, HudSettingsStore settings) {
        super(label("title"));
        this.parent = parent;
        this.settings = settings;
    }

    private static Component label(String key) {
        return Component.translatable("plasmo_peek.settings." + key);
    }

    private static Component valueLabel(Enum<?> option) {
        return label(option.name().toLowerCase(Locale.ROOT));
    }

    @Override
    protected void init() {
        var selected = settings.current();
        int left = width / 2 - 152;
        int right = width / 2 + 2;
        int y = height - CONTROLS_HEIGHT;
        always = addRenderableWidget(CycleButton.onOffBuilder(selected.alwaysShow())
                .withTooltip(value -> Tooltip.create(label("always_hint")))
                .create(left, y, 150, 20, label("always"), (button, value) -> updateSelection()));
        content = addRenderableWidget(cycle(HudSettingsScreen::valueLabel, selected.content(), Content.values())
                .create(right, y, 150, 20, label("content"), (button, value) -> updateSelection()));
        opacity = addRenderableWidget(new SettingSlider(left, y + 22, "opacity", selected.idleOpacity(),
                MIN_IDLE_OPACITY, MAX_IDLE_OPACITY));
        scale = addRenderableWidget(new SettingSlider(left, y + 44, "scale", selected.scalePercent(),
                MIN_SCALE, MAX_SCALE));
        position = addRenderableWidget(cycle(HudSettingsScreen::valueLabel, selected.position(), Side.values())
                .create(left, y + 66, 150, 20, label("position"), (button, value) -> updateSelection()));
        alignment = addRenderableWidget(cycle(HudSettingsScreen::valueLabel, selected.alignment(), Alignment.values())
                .create(right, y + 66, 150, 20, label("alignment"), (button, value) -> updateSelection()));
        theme = addRenderableWidget(cycle(HudSettingsScreen::valueLabel, selected.theme(), Theme.values())
                .create(left, y + 88, 150, 20, label("theme"), (button, value) -> updateSelection()));
        animation = addRenderableWidget(cycle(HudSettingsScreen::valueLabel, selected.animation(), Animation.values())
                .withTooltip(value -> Tooltip.create(label(value == Animation.BOUNCE ? "bounce_hint" : "animation_hint")))
                .create(right, y + 88, 150, 20, label("animation"), (button, value) -> updateSelection()));
        replay = addRenderableWidget(Button.builder(label("replay"), ignored -> previewStartNanos = System.nanoTime())
                .bounds(left, y + 110, 150, 20).build());
        replay.active = selected.effectiveAnimation() != Animation.NONE;
        previewStartNanos = System.nanoTime();
        opacity.active = selected.alwaysShow();
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, ignored -> finishSaving())
                .bounds(right, y + 110, 150, 20).build());
    }

    private void finishSaving() {
        var selected = settings.current();
        // Retry a failed save, and don't close over a newer edit or a screen opened with Esc.
        settings.save(selected).thenAcceptAsync(saved -> {
            if (saved && GameUi.screen(minecraft) == this && settings.current() == selected) onClose();
        }, minecraft);
    }

    private void updateSelection() {
        opacity.active = always.getValue();
        var selected = new HudSettings(position.getValue(), alignment.getValue(), content.getValue(), always.getValue(),
                opacity.percent(), scale.percent(), theme.getValue(), animation.getValue());
        replay.active = selected.effectiveAnimation() != Animation.NONE;
        if (selected.effectiveAnimation() != settings.current().effectiveAnimation()) {
            previewStartNanos = System.nanoTime();
        }
        settings.save(selected);
    }

    private final class SettingSlider extends PercentSlider {
        private final String key;
        private final int min;
        private final int range;

        SettingSlider(int x, int y, String key, int percent, int min, int max) {
            super(x, y, (double) (percent - min) / (max - min));
            this.key = key;
            this.min = min;
            this.range = max - min;
            updateMessage();
        }

        private int percent() {
            return min + (int) Math.round(value * range);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("plasmo_peek.settings." + key, percent() + "%"));
        }

        @Override
        protected void applyValue() {
            updateSelection();
        }

        @Override
        protected void step(int direction) {
            value = Math.max(0, Math.min(1, (double) (percent() + direction - min) / range));
            applyValue();
            updateMessage();
        }
    }

    @Override
    public void onClose() {
        GameUi.setScreen(minecraft, parent);
    }

    @Override
    protected void preview(GameUi gui) {
        int controlsY = height - CONTROLS_HEIGHT;
        int titleY = controlsY - 17;
        boolean saveFailed = settings.saveFailed();
        // Two 200% rows need 104 pixels. The short idle name fits beside the title at 320x240.
        SpeakerHud.preview(gui, minecraft, settings.current(), saveFailed ? titleY : controlsY,
                System.nanoTime() - previewStartNanos);
        gui.centeredText(font, saveFailed ? label("error") : title,
                width / 2, titleY, saveFailed ? 0xFFFF6666 : 0xFFFFFFFF);
    }
}
