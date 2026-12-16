package dev.yohemal.plasmopopper.presentation.settings;

import dev.yohemal.plasmopopper.core.speaker.HudSettings;
import dev.yohemal.plasmopopper.core.speaker.HudSettings.Alignment;
import dev.yohemal.plasmopopper.core.speaker.HudSettings.Content;
import dev.yohemal.plasmopopper.core.speaker.HudSettings.Side;
import dev.yohemal.plasmopopper.infra.config.HudSettingsStore;
import dev.yohemal.plasmopopper.presentation.hud.SpeakerHud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import static dev.yohemal.plasmopopper.core.speaker.HudSettings.MAX_IDLE_OPACITY;
import static dev.yohemal.plasmopopper.core.speaker.HudSettings.MIN_IDLE_OPACITY;

public final class HudSettingsScreen extends Screen {
    private final Screen parent;
    private final HudSettingsStore settings;
    private HudSettings selected;
    private CycleButton<Boolean> always;
    private CycleButton<Content> content;
    private CycleButton<Side> position;
    private CycleButton<Alignment> alignment;
    private OpacitySlider opacity;
    private boolean saving;
    private boolean saveFailed;

    public HudSettingsScreen(Screen parent, HudSettingsStore settings) {
        super(label("title"));
        this.parent = parent;
        this.settings = settings;
        selected = settings.current();
    }

    private static Component label(String key) {
        return Component.translatable("plasmo_popper.settings." + key);
    }

    private static Component valueLabel(Enum<?> option) {
        return label(option.name().toLowerCase(Locale.ROOT));
    }

    @Override
    protected void init() {
        int left = width / 2 - 152;
        int right = width / 2 + 2;
        int y = height - 94;
        always = addRenderableWidget(CycleButton.onOffBuilder(selected.alwaysShow())
                .withTooltip(value -> Tooltip.create(label("always_hint")))
                .create(left, y, 150, 20, label("always"), (button, value) -> updateSelection()));
        content = addRenderableWidget(CycleButton.<Content>builder(HudSettingsScreen::valueLabel, selected.content())
                .withValues(Content.values())
                .create(right, y, 150, 20, label("content"), (button, value) -> updateSelection()));
        opacity = addRenderableWidget(new OpacitySlider(left, y + 22, selected.idleOpacity()));
        position = addRenderableWidget(CycleButton.<Side>builder(HudSettingsScreen::valueLabel, selected.position())
                .withValues(Side.values())
                .create(left, y + 44, 150, 20, label("position"), (button, value) -> updateSelection()));
        alignment = addRenderableWidget(CycleButton.<Alignment>builder(HudSettingsScreen::valueLabel, selected.alignment())
                .withValues(Alignment.values())
                .create(right, y + 44, 150, 20, label("alignment"), (button, value) -> updateSelection()));
        always.active = content.active = position.active = alignment.active = !saving;
        opacity.active = !saving && selected.alwaysShow();
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, ignored -> onClose())
                .bounds(left, y + 68, 150, 20).build()).active = !saving;
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, ignored -> save())
                .bounds(right, y + 68, 150, 20).build()).active = !saving;
    }

    private void updateSelection() {
        selected = new HudSettings(position.getValue(), alignment.getValue(), content.getValue(), always.getValue(),
                opacity.percent());
        opacity.active = !saving && selected.alwaysShow();
    }

    private final class OpacitySlider extends AbstractSliderButton {
        private static final int RANGE = MAX_IDLE_OPACITY - MIN_IDLE_OPACITY;

        private static double fraction(int percent) {
            return (double) (percent - MIN_IDLE_OPACITY) / RANGE;
        }

        OpacitySlider(int x, int y, int percent) {
            super(x, y, 304, 20, Component.empty(), fraction(percent));
            updateMessage();
        }

        private int percent() {
            return MIN_IDLE_OPACITY + (int) Math.round(value * RANGE);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("plasmo_popper.settings.opacity", percent() + "%"));
        }

        @Override
        protected void applyValue() {
            updateSelection();
        }

        @Override
        public boolean keyPressed(KeyEvent key) {
            if (active && canChangeValue && (key.isLeft() || key.isRight())) {
                setValue(fraction(percent() + (key.isLeft() ? -1 : 1)));
                return true;
            }
            return super.keyPressed(key);
        }
    }

    private void save() {
        saving = true;
        saveFailed = false;
        rebuildWidgets();
        CompletableFuture.supplyAsync(() -> settings.save(selected), Util.ioPool()).whenCompleteAsync((saved, error) -> {
            saving = false;
            if (minecraft.gui.screen() == this) {
                if (error == null && saved) {
                    onClose();
                } else {
                    saveFailed = true;
                    rebuildWidgets();
                }
            }
        }, minecraft);
    }

    @Override
    public boolean isInGameUi() {
        return minecraft.level != null;
    }

    @Override
    public void onClose() {
        if (!saving) {
            minecraft.gui.setScreen(parent);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        SpeakerHud.preview(gui, minecraft, selected);
        gui.centeredText(font, saveFailed ? label("error") : title,
                width / 2, height - 111, saveFailed ? 0xFFFF6666 : 0xFFFFFFFF);
        super.extractRenderState(gui, mouseX, mouseY, delta);
    }
}
