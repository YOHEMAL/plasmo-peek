package dev.yohemal.plasmopopper.presentation.hud;

import dev.yohemal.plasmopopper.core.speaker.HudSettings;
import dev.yohemal.plasmopopper.core.speaker.HudSettings.Content;
import dev.yohemal.plasmopopper.core.speaker.HudSettings.Side;
import dev.yohemal.plasmopopper.core.speaker.Speaker;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static dev.yohemal.plasmopopper.presentation.hud.SpeakerLayout.*;

public final class SpeakerHud implements HudElement {
    private static final int BACKGROUND = 0xD10B141D;
    private static final int WHITE = 0xFFFFFFFF;
    private static final UUID PREVIEW_ID = new UUID(0, 2);
    private final List<Speaker> speakers;
    private final Supplier<HudSettings> settings;

    public SpeakerHud(List<Speaker> speakers, Supplier<HudSettings> settings) {
        this.speakers = speakers;
        this.settings = settings;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui, DeltaTracker delta) {
        var client = Minecraft.getInstance();
        var hud = client.gui.hud;
        var screen = client.gui.screen();
        var connection = client.getConnection();
        if (speakers.isEmpty() || client.player == null || client.level == null || connection == null
                || hud.isHidden() || (screen != null && !(screen instanceof ChatScreen))
                || hud.getDebugOverlay().showDebugScreen() || client.options.keyPlayerList.isDown()) {
            return;
        }

        var selected = settings.get();
        var layout = vertical(gui.guiHeight(), speakers.size(), selected);
        int y = layout.start();
        for (int i = 0; i < layout.visible(); i++) {
            var speaker = speakers.get(i);
            var info = connection.getPlayerInfo(speaker.id());
            PlayerSkin skin = null;
            if (selected.content() != Content.ID_ONLY) {
                skin = info != null ? info.getSkin() : DefaultPlayerSkin.get(speaker.id());
            }
            String username = info != null ? info.getProfile().name() : speaker.name();
            drawRow(gui, client.font, selected, y, skin, username, speaker.speaking());
            y += layout.step();
        }
        if (layout.showMore()) {
            String more = "+" + (speakers.size() - layout.visible());
            int width = client.font.width(more) + 8;
            int x = selected.position() == Side.RIGHT ? gui.guiWidth() - MARGIN - width : MARGIN;
            int opacity = speakers.get(layout.visible()).speaking() ? 100 : selected.idleOpacity();
            gui.fill(x, y, x + width, y + 13, withOpacity(BACKGROUND, opacity));
            gui.text(client.font, more, x + 4, y + 3, withOpacity(WHITE, opacity), true);
        }
    }

    public static void preview(GuiGraphicsExtractor gui, Minecraft client, HudSettings settings) {
        var user = client.getUser();
        var skin = client.player != null ? client.player.getSkin() : DefaultPlayerSkin.get(user.getProfileId());
        var layout = vertical(gui.guiHeight(), settings.alwaysShow() ? 2 : 1, settings);
        drawRow(gui, client.font, settings, layout.start(), skin, user.getName(), true);
        if (settings.alwaysShow()) {
            drawRow(gui, client.font, settings, layout.start() + layout.step(), DefaultPlayerSkin.get(PREVIEW_ID),
                    "Alex".equals(user.getName()) ? "Steve" : "Alex", false);
        }
    }

    static int withOpacity(int color, int percent) {
        int alpha = ((color >>> 24) * percent + 50) / 100;
        return (alpha << 24) | (color & 0xFFFFFF);
    }

    private static void drawRow(GuiGraphicsExtractor gui, Font font, HudSettings settings, int y, PlayerSkin skin,
                                String username, boolean speaking) {
        boolean right = settings.position() == Side.RIGHT;
        int opacity = speaking ? 100 : settings.idleOpacity();
        int background = withOpacity(BACKGROUND, opacity);
        int foreground = withOpacity(WHITE, opacity);
        int edge = right ? gui.guiWidth() - MARGIN : MARGIN;
        if (settings.content() != Content.ID_ONLY) {
            int head = right ? edge - HEAD : edge;
            gui.fill(head, y, head + HEAD, y + HEAD, background);
            PlayerFaceExtractor.extractRenderState(gui, skin, head + 2, y + 2, HEAD - 4, foreground);
            edge += right ? -HEAD : HEAD;
            y += (HEAD - PLATE) / 2;
        }
        if (settings.content() == Content.ICON_ONLY) {
            return;
        }
        String name = displayName(username);
        int width = font.width(name) + 13;
        int left = right ? edge - width : edge;
        int end = left + width;
        gui.fill(right ? left + 2 : left, y, right ? end : end - 2, y + PLATE, background);
        int tip = right ? left + 1 : end - 2;
        gui.fill(tip, y + 1, tip + 1, y + PLATE - 1, background);
        tip += right ? -1 : 1;
        gui.fill(tip, y + 2, tip + 1, y + PLATE - 2, background);
        gui.text(font, name, left + (right ? 7 : 6), y + 4, foreground, true);
    }
}
