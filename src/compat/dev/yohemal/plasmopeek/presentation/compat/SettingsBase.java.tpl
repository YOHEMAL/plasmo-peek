package dev.yohemal.plasmopeek.presentation.compat;

import net.minecraft.client.gui.${graphics};
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
<% if (mc >= 12111) { %>
import net.minecraft.client.input.KeyEvent;
<% } %>

import java.util.function.Function;

public abstract class SettingsBase extends Screen {
    protected SettingsBase(Component title) {
        super(title);
    }

    protected static <T> CycleButton.Builder<T> cycle(Function<T, Component> label, T value, T[] choices) {
<% if (mc >= 12111) { %>
        return CycleButton.builder(label, value).withValues(choices);
<% } else { %>
        return CycleButton.builder(label).withValues(choices).withInitialValue(value);
<% } %>
    }

    protected abstract void preview(GameUi gui);

<% if (mc >= 12111) { %>
    @Override
    public boolean isInGameUi() {
        return minecraft.level != null;
    }
<% } %>

    @Override
<% if (mc >= 260400) { %>
    public void extractRenderState(${graphics} gui) {
        preview(new GameUi(gui));
        super.extractRenderState(gui);
<% } else if (mc >= 260100) { %>
    public void extractRenderState(${graphics} gui, int mouseX, int mouseY, float delta) {
        preview(new GameUi(gui));
        super.extractRenderState(gui, mouseX, mouseY, delta);
<% } else { %>
    public void render(${graphics} gui, int mouseX, int mouseY, float delta) {
<% if (mc < 12002) { %>
        renderBackground(gui);
<% } %>
        super.render(gui, mouseX, mouseY, delta);
        preview(new GameUi(gui));
<% } %>
    }

    protected abstract static class PercentSlider extends AbstractSliderButton {
        protected PercentSlider(int x, int y, double initial) {
            super(x, y, 304, 20, Component.empty(), initial);
        }

        protected abstract void step(int direction);

<% if (mc >= 12111) { %>
        @Override
        public boolean keyPressed(KeyEvent key) {
            if (active && canChangeValue && (key.isLeft() || key.isRight())) {
                step(key.isLeft() ? -1 : 1);
                return true;
            }
            return super.keyPressed(key);
        }
<% } %>
    }
}
