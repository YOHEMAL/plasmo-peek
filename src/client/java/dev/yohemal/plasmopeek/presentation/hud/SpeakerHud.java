package dev.yohemal.plasmopeek.presentation.hud;

import dev.yohemal.plasmopeek.core.speaker.HudSettings;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Content;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Side;
import dev.yohemal.plasmopeek.core.speaker.Speaker;
import dev.yohemal.plasmopeek.presentation.compat.GameUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static dev.yohemal.plasmopeek.presentation.hud.SpeakerLayout.*;

public final class SpeakerHud {
    private static final int BACKGROUND = 0xD10B141D;
    private static final int WHITE = 0xFFFFFFFF;
    private static final UUID PREVIEW_ID = new UUID(0, 2);
    private final List<Speaker> speakers;
    private final Supplier<HudSettings> settings;

    public SpeakerHud(List<Speaker> speakers, Supplier<HudSettings> settings) {
        this.speakers = speakers;
        this.settings = settings;
    }

    public void draw(GameUi gui) {
        var client = Minecraft.getInstance();
        var screen = GameUi.screen(client);
        var connection = client.getConnection();
        if (speakers.isEmpty() || client.player == null || client.level == null || connection == null
                || GameUi.hidden(client) || (screen != null && !(screen instanceof ChatScreen))
                || client.options.keyPlayerList.isDown()) {
            return;
        }

        var selected = settings.get();
        var layout = vertical(gui.guiHeight(), speakers.size(), selected);
        gui.pushList(edge(gui, selected), layout.start(), selected.scale());
        try {
            int y = 0;
            for (int i = 0; i < layout.visible(); i++) {
                var speaker = speakers.get(i);
                var info = connection.getPlayerInfo(speaker.id());
                String username = info != null ? GameUi.name(info) : speaker.name();
                drawRow(gui, client.font, selected, y, info, speaker.id(), username, speaker.speaking());
                y += layout.step();
            }
            if (layout.showMore()) {
                String more = "+" + (speakers.size() - layout.visible());
                int width = client.font.width(more) + 8;
                int x = selected.position() == Side.RIGHT ? -width : 0;
                int opacity = speakers.get(layout.visible()).speaking() ? 100 : selected.idleOpacity();
                gui.fill(x, y, x + width, y + 13, withOpacity(BACKGROUND, opacity));
                gui.text(client.font, more, x + 4, y + 3, withOpacity(WHITE, opacity), true);
            }
        } finally {
            gui.popList();
        }
    }

    private static int edge(GameUi gui, HudSettings settings) {
        return settings.position() == Side.RIGHT ? gui.guiWidth() - MARGIN : MARGIN;
    }

    public static void preview(GameUi gui, Minecraft client, HudSettings settings, int height) {
        var user = client.getUser();
        var connection = client.getConnection();
        var info = connection == null ? null : connection.getPlayerInfo(user.getProfileId());
        var layout = vertical(height, settings.alwaysShow() ? 2 : 1, settings);
        gui.pushList(edge(gui, settings), layout.start(), settings.scale());
        try {
            drawRow(gui, client.font, settings, 0, info, user.getProfileId(), user.getName(), true);
            if (settings.alwaysShow() && layout.visible() > 1) {
                drawRow(gui, client.font, settings, layout.step(), null, PREVIEW_ID,
                        "Alex".equals(user.getName()) ? "Steve" : "Alex", false);
            }
        } finally {
            gui.popList();
        }
    }

    static int withOpacity(int color, int percent) {
        int alpha = ((color >>> 24) * percent + 50) / 100;
        return (alpha << 24) | (color & 0xFFFFFF);
    }

    private static void drawRow(GameUi gui, Font font, HudSettings settings, int y, PlayerInfo info,
                                UUID id, String username, boolean speaking) {
        boolean right = settings.position() == Side.RIGHT;
        int opacity = speaking ? 100 : settings.idleOpacity();
        int background = withOpacity(BACKGROUND, opacity);
        int foreground = withOpacity(WHITE, opacity);
        int edge = 0;
        if (settings.content() != Content.ID_ONLY) {
            int head = right ? edge - HEAD : edge;
            gui.fill(head, y, head + HEAD, y + HEAD, background);
            gui.face(info, id, head + 2, y + 2, HEAD - 4, foreground);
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
