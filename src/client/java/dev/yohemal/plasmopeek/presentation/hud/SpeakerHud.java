package dev.yohemal.plasmopeek.presentation.hud;

import dev.yohemal.plasmopeek.core.speaker.HudSettings;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Content;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Side;
import dev.yohemal.plasmopeek.core.speaker.Speaker.State;
import dev.yohemal.plasmopeek.core.speaker.impl.SpeakerTracker;
import dev.yohemal.plasmopeek.presentation.compat.GameUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.UUID;
import java.util.function.Supplier;

import static dev.yohemal.plasmopeek.presentation.hud.SpeakerLayout.*;

public final class SpeakerHud {
    private static final UUID PREVIEW_ID = new UUID(0, 2);
    private final SpeakerTracker tracker;
    private final Supplier<HudSettings> settings;

    public SpeakerHud(SpeakerTracker tracker, Supplier<HudSettings> settings) {
        this.tracker = tracker;
        this.settings = settings;
    }

    public void draw(GameUi gui) {
        var speakers = tracker.visible();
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
        long now = System.nanoTime();
        gui.pushTransform(edge(gui, selected), layout.start(), selected.scale());
        try {
            int y = 0;
            for (int i = 0; i < layout.visible(); i++) {
                var speaker = speakers.get(i);
                var info = connection.getPlayerInfo(speaker.id());
                String username = info != null ? GameUi.name(info) : speaker.name();
                long elapsed = speaker.speaking() ? tracker.speakingNanos(speaker.id(), now) : 0;
                drawRow(gui, client.font, selected, y, info, speaker.id(), username, speaker.state(), elapsed);
                y += layout.step();
            }
            if (layout.showMore()) {
                String more = "+" + (speakers.size() - layout.visible());
                int opacity = speakers.get(layout.visible()).speaking() ? 100 : selected.idleOpacity();
                SpeakerPlate.label(gui, client.font, selected, more, 0, y, opacity, true);
            }
        } finally {
            gui.popTransform();
        }
    }

    private static int edge(GameUi gui, HudSettings settings) {
        return settings.position() == Side.RIGHT ? gui.guiWidth() - MARGIN : MARGIN;
    }

    public static void preview(GameUi gui, Minecraft client, HudSettings settings, int height, long elapsedNanos) {
        var user = client.getUser();
        var connection = client.getConnection();
        var info = connection == null ? null : connection.getPlayerInfo(user.getProfileId());
        var layout = vertical(height, settings.alwaysShow() ? 2 : 1, settings);
        gui.pushTransform(edge(gui, settings), layout.start(), settings.scale());
        try {
            drawRow(gui, client.font, settings, 0, info, user.getProfileId(), user.getName(), State.SPEAKING, elapsedNanos);
            if (settings.alwaysShow() && layout.visible() > 1) {
                drawRow(gui, client.font, settings, layout.step(), null, PREVIEW_ID,
                        "Alex".equals(user.getName()) ? "Kai" : "Alex", State.IDLE, 0);
            }
        } finally {
            gui.popTransform();
        }
    }

    private static void drawRow(GameUi gui, Font font, HudSettings settings, int y, PlayerInfo info,
                                UUID id, String username, State state, long elapsedNanos) {
        boolean speaking = state == State.SPEAKING;
        var motion = speaking ? SpeakerAnimation.at(settings, elapsedNanos) : SpeakerAnimation.STILL;
        int opacity = speaking ? motion.opacity() : settings.idleOpacity();
        if (opacity == 0) return;
        boolean transform = motion.offsetX() != 0 || motion.scale() != 1;
        if (transform) {
            // Scale around the center line of this row, keeping its left or right anchor fixed.
            int height = settings.content() == Content.ID_ONLY ? PLATE : HEAD;
            gui.pushTransform(motion.offsetX(), y + height * (1 - motion.scale()) / 2, motion.scale());
            y = 0;
        }
        try {
            drawContent(gui, font, settings, y, info, id, username, opacity, motion.headLift(), state == State.MUTED);
        } finally {
            if (transform) gui.popTransform();
        }
    }

    private static void drawContent(GameUi gui, Font font, HudSettings settings, int y, PlayerInfo info,
                                    UUID id, String username, int opacity, float lift, boolean muted) {
        boolean right = settings.position() == Side.RIGHT;
        int edge = 0;
        if (settings.content() != Content.ID_ONLY) {
            int head = right ? -HEAD : 0;
            if (lift > 0) gui.pushTransform(0, -lift, 1);
            try {
                SpeakerPlate.head(gui, settings.theme(), head, y, opacity);
                gui.face(info, id, head + 2, y + 2, HEAD - 4, SpeakerPlate.withOpacity(0xFFFFFFFF, opacity));
                if (muted) SpeakerPlate.mutedMic(gui, head, y);
            } finally {
                if (lift > 0) gui.popTransform();
            }
            edge = right ? -HEAD : HEAD;
            y += (HEAD - PLATE) / 2;
        }
        if (settings.content() != Content.ICON_ONLY) {
            SpeakerPlate.label(gui, font, settings, displayName(username), edge, y, opacity, false);
        }
    }
}
