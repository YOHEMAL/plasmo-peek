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
import java.util.UUID;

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
        int range = alwaysShow ? proximityRange(voice, volumes) : 0;
        var localId = local.getUUID();
        observeLocal(voice, speakers, localId, local.getScoreboardName(), range > 0);
        if (range > 0) {
            observeNearby(speakers, local, players, range, connection, volumes);
        }
        // A group or a distant sender can be audible beyond our own proximity range.
        for (var source : voice.getSourceManager().getSources()) {
            observeSource(voice, speakers, source, connection, volumes, localId);
        }
        speakers.finishTick();
    }

    private static int proximityRange(PlasmoVoiceClient voice, ClientConfig.Voice.Volumes volumes) {
        var name = VoiceActivation.PROXIMITY_NAME;
        var proximity = voice.getActivationManager().getActivationByName(name).orElse(null);
        if (proximity == null || volumes.getMute(name).value() || volumes.getVolume(name).value() <= 0) {
            return 0;
        }
        return proximity.getDistance();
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
                              ServerConnection connection, ClientConfig.Voice.Volumes volumes, UUID localId) {
        if (!VoiceAddon.audible(source, voice)) {
            return;
        }
        var info = source.getSourceInfo();
        UUID id;
        String name;
        VoicePlayerInfo fallback;
        if (info instanceof PlayerSourceInfo player && player.getPlayerInfo() != null) {
            fallback = player.getPlayerInfo();
            id = fallback.getPlayerId();
            name = fallback.getPlayerNick();
        } else if (info instanceof DirectSourceInfo direct && direct.getSender() != null) {
            fallback = null;
            id = direct.getSender().getId();
            name = direct.getSender().getName();
        } else {
            return;
        }
        // The server's copy of our profile can lag behind the microphone toggle.
        if (localId.equals(id) && localMuted(voice)) {
            return;
        }
        var profile = connection.getPlayerById(id).orElse(fallback);
        if ((profile == null || canSpeak(profile)) && canListen(id, volumes)) {
            speakers.hear(id, name);
        }
    }

    private static boolean localMuted(PlasmoVoiceClient voice) {
        return voice.getAudioCapture().isServerMuted() || voice.getConfig().getVoice().getMicrophoneDisabled().value();
    }

    static void observeLocal(PlasmoVoiceClient voice, SpeakerTracker speakers, UUID id, String name, boolean showIdle) {
        if (localMuted(voice)) {
            if (showIdle) speakers.mutedSelf(id, name);
            return;
        }
        if (voice.getAudioCapture().isActive()) {
            for (var activation : voice.getActivationManager().getActivations()) {
                if (activation.isActive() && !activation.isDisabled()) {
                    speakers.hear(id, name);
                    return;
                }
            }
        }
        if (showIdle) {
            speakers.nearby(id, name);
        }
    }
}
