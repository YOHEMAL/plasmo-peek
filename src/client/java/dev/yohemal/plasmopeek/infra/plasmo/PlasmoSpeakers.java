package dev.yohemal.plasmopeek.infra.plasmo;

import dev.yohemal.plasmopeek.core.speaker.impl.SpeakerTracker;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import su.plo.voice.api.client.PlasmoVoiceClient;
import su.plo.voice.api.client.audio.source.ClientAudioSource;
import su.plo.voice.api.client.config.ClientConfig;
import su.plo.voice.api.client.connection.ServerConnection;
import su.plo.voice.proto.data.audio.capture.VoiceActivation;
import su.plo.voice.proto.data.audio.source.DirectSourceInfo;
import su.plo.voice.proto.data.audio.source.PlayerSourceInfo;
import su.plo.voice.proto.data.player.VoicePlayerInfo;

import java.util.List;

import static dev.yohemal.plasmopeek.infra.plasmo.VoiceAddon.canListen;

public final class PlasmoSpeakers {
    private PlasmoSpeakers() {}

    public static void update(PlasmoVoiceClient voice, SpeakerTracker speakers, LocalPlayer local,
                              List<AbstractClientPlayer> players, boolean alwaysShow) {
        var connection = voice == null ? null : voice.getServerConnection().orElse(null);
        if (connection == null || voice.getServerInfo().isEmpty() || !voice.getUdpClientManager().isConnected()
                || voice.getConfig().getVoice().getDisabled().value()) {
            speakers.clear();
            return;
        }

        var volumes = voice.getConfig().getVoice().getVolumes();
        if (alwaysShow) {
            var proximity = voice.getActivationManager().getActivationByName(VoiceActivation.PROXIMITY_NAME).orElse(null);
            if (proximity != null && proximity.getDistance() > 0 && !volumes.getMute(VoiceActivation.PROXIMITY_NAME).value()
                    && volumes.getVolume(VoiceActivation.PROXIMITY_NAME).value() > 0) {
                observeNearby(speakers, local, players, proximity.getDistance(), connection, volumes);
            }
        }
        // A group or a distant sender can be audible beyond our own proximity range.
        for (var source : voice.getSourceManager().getSources()) {
            observeSource(voice, speakers, source, connection, volumes);
        }
        if (isTransmitting(voice)) {
            speakers.hear(local.getUUID(), local.getName().getString());
        }
        speakers.finishTick();
    }

    private static void observeNearby(SpeakerTracker speakers, LocalPlayer local, List<AbstractClientPlayer> players,
                                      double range, ServerConnection connection, ClientConfig.Voice.Volumes volumes) {
        for (var player : players) {
            if (player == local || local.distanceToSqr(player) > range * range || !player.isAlive()
                    || player.isSpectator() || player.isInvisibleTo(local)) {
                continue;
            }
            var id = player.getUUID();
            var profile = connection.getPlayerById(id).orElse(null);
            if (profile != null && canSpeak(profile) && canListen(id, volumes)) {
                speakers.nearby(id, player.getName().getString());
            }
        }
    }

    private static boolean canSpeak(VoicePlayerInfo player) {
        return !player.isMuted() && !player.isMicrophoneMuted() && !player.isVoiceDisabled();
    }

    static void observeSource(PlasmoVoiceClient voice, SpeakerTracker speakers, ClientAudioSource<?> source,
                              ServerConnection connection, ClientConfig.Voice.Volumes volumes) {
        if (!VoiceAddon.audible(source, voice)) {
            return;
        }
        var info = source.getSourceInfo();
        if (info instanceof PlayerSourceInfo player && player.getPlayerInfo() != null) {
            var sender = player.getPlayerInfo();
            var id = sender.getPlayerId();
            if (canSpeak(connection.getPlayerById(id).orElse(sender)) && canListen(id, volumes)) {
                speakers.hear(id, sender.getPlayerNick());
            }
        } else if (info instanceof DirectSourceInfo direct && direct.getSender() != null) {
            var sender = direct.getSender();
            var profile = connection.getPlayerById(sender.getId()).orElse(null);
            if ((profile == null || canSpeak(profile)) && canListen(sender.getId(), volumes)) {
                speakers.hear(sender.getId(), sender.getName());
            }
        }
    }

    static boolean isTransmitting(PlasmoVoiceClient voice) {
        var capture = voice.getAudioCapture();
        if (!capture.isActive() || capture.isServerMuted() || voice.getConfig().getVoice().getMicrophoneDisabled().value()) {
            return false;
        }
        for (var activation : voice.getActivationManager().getActivations()) {
            if (activation.isActive() && !activation.isDisabled()) {
                return true;
            }
        }
        return false;
    }
}
