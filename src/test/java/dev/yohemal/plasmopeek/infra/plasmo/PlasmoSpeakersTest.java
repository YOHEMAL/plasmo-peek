package dev.yohemal.plasmopeek.infra.plasmo;

import dev.yohemal.plasmopeek.core.speaker.Speaker;
import dev.yohemal.plasmopeek.core.speaker.impl.SpeakerTracker;
import org.junit.jupiter.api.Test;
import su.plo.config.entry.BooleanConfigEntry;
import su.plo.config.entry.DoubleConfigEntry;
import su.plo.voice.api.client.audio.line.ClientSourceLine;
import su.plo.voice.api.client.audio.line.ClientSourceLineManager;
import su.plo.voice.api.client.PlasmoVoiceClient;
import su.plo.voice.api.client.audio.capture.AudioCapture;
import su.plo.voice.api.client.audio.capture.ClientActivation;
import su.plo.voice.api.client.audio.capture.ClientActivationManager;
import su.plo.voice.api.client.audio.source.ClientAudioSource;
import su.plo.voice.api.client.config.ClientConfig;
import su.plo.voice.api.client.connection.ServerConnection;
import su.plo.voice.proto.data.audio.source.DirectSourceInfo;
import su.plo.voice.proto.data.audio.source.PlayerSourceInfo;
import su.plo.voice.proto.data.audio.source.SourceInfo;
import su.plo.voice.proto.data.audio.source.StaticSourceInfo;
import su.plo.voice.proto.data.player.VoicePlayerInfo;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlasmoSpeakersTest {
    private final SpeakerTracker speakers = new SpeakerTracker();
    private final BooleanConfigEntry muted = new BooleanConfigEntry(false);
    private final DoubleConfigEntry volume = new DoubleConfigEntry(1, 0, 2);
    private final ClientConfig.Voice.Volumes volumes = stub(ClientConfig.Voice.Volumes.class,
            Map.of("getPlayerMute", muted, "getPlayerVolume", volume, "getMute", muted, "getVolume", volume));
    private final UUID id = UUID.randomUUID();
    private final UUID localId = UUID.randomUUID();
    private final PlayerSourceInfo proximity = new PlayerSourceInfo("test", UUID.randomUUID(), UUID.randomUUID(),
            "proximity", (byte) 0, null, false, true, 0, new VoicePlayerInfo(id, "Mochi", false, false, false));

    @Test
    void proximityAndGroupFromOnePlayerProduceOneRow() {
        var group = new DirectSourceInfo("test", UUID.randomUUID(), UUID.randomUUID(), "group", (byte) 0,
                null, false, true, 0, proximity.getPlayerInfo().toGameProfile(), null, null, true);
        observe(proximity, true, true, false, 1);
        observe(group, true, true, false, 1);
        speakers.finishTick();
        assertEquals(List.of(new Speaker(id, "Mochi", true)), speakers.visible());
    }

    @Test
    void nonPlayerOrInaudibleSourceDoesNotTriggerHud() {
        observe(new StaticSourceInfo(), true, true, false, 1);
        observe(new DirectSourceInfo(), true, true, false, 1);
        observe(proximity, false, true, false, 1);
        observe(proximity, true, false, false, 1);
        observe(proximity, true, true, true, 1);
        observe(proximity, true, true, false, 0);
        speakers.finishTick();
        assertTrue(speakers.visible().isEmpty());
    }

    @Test
    void mutedPlayersDoNotReappearWhenAnAudioSourceIsStillActive() {
        var player = proximity.getPlayerInfo();
        player.setMuted(true);
        observe(proximity, true, true, false, 1);
        player.setMuted(false);
        player.setVoiceDisabled(true);
        observe(proximity, true, true, false, 1);
        player.setVoiceDisabled(false);
        player.setMicrophoneMuted(true);
        observe(proximity, true, true, false, 1);
        player.setMicrophoneMuted(false);
        muted.set(true);
        observe(proximity, true, true, false, 1);
        muted.set(false);
        volume.set(0.0);
        observe(proximity, true, true, false, 1);
        speakers.finishTick();
        assertTrue(speakers.visible().isEmpty());
    }

    @Test
    void speakingOnlyRequiresEnabledCaptureAndAnActiveChannel() {
        PlasmoSpeakers.observeLocal(voice(true, true, false, false), speakers, id, "Me", false);
        speakers.finishTick();
        assertEquals(List.of(new Speaker(id, "Me", true)), speakers.visible());
        PlasmoSpeakers.observeLocal(voice(false, true, false, false), speakers, id, "Me", false);
        PlasmoSpeakers.observeLocal(voice(true, false, false, false), speakers, id, "Me", false);
        speakers.finishTick();
        assertTrue(speakers.visible().isEmpty());
    }

    @Test
    void localPlayerCanWaitSpeakAndReturnWithoutDuplicating() {
        var other = new Speaker(UUID.randomUUID(), "Other", false);
        var self = new Speaker(id, "Me", false);
        speakers.nearby(other.id(), other.name());
        PlasmoSpeakers.observeLocal(voice(false, false, false, false), speakers, id, self.name(), true);
        speakers.finishTick();
        assertEquals(List.of(other, self), speakers.visible());

        speakers.nearby(other.id(), other.name());
        PlasmoSpeakers.observeLocal(voice(true, true, false, false), speakers, id, self.name(), true);
        speakers.hear(id, self.name());
        speakers.finishTick();
        assertEquals(List.of(new Speaker(id, "Me", true), other), speakers.visible());

        speakers.nearby(other.id(), other.name());
        PlasmoSpeakers.observeLocal(voice(true, false, false, false), speakers, id, self.name(), true);
        speakers.finishTick();
        assertEquals(List.of(other, self), speakers.visible());
    }

    @Test
    void microphoneAndServerMuteKeepOneIdleRowOnlyInAlwaysShowMode() {
        for (boolean always : List.of(false, true)) {
            for (boolean active : List.of(false, true)) {
                for (boolean serverMute : List.of(false, true)) {
                    PlasmoSpeakers.observeLocal(voice(true, active, serverMute, !serverMute), speakers, id, "Me", always);
                    speakers.finishTick();
                    var mutedSelf = new Speaker(id, "Me", Speaker.State.MUTED);
                    assertEquals(always ? List.of(mutedSelf) : List.of(), speakers.visible());
                    assertEquals(0L, speakers.speakingNanos(id, System.nanoTime()));
                }
            }
        }
    }

    @Test
    void aDelayedEchoCannotOverrideLocalMuteOrHideRemoteSpeakers() {
        var group = new DirectSourceInfo("test", UUID.randomUUID(), UUID.randomUUID(), "group", (byte) 0,
                null, false, true, 0, proximity.getPlayerInfo().toGameProfile(), null, null, true);
        for (var source : List.of(proximity, group)) {
            for (boolean serverMute : List.of(true, false)) {
                observe(source, true, true, false, 1, id, serverMute, !serverMute);
                speakers.finishTick();
                assertTrue(speakers.visible().isEmpty());

                observe(source, true, true, false, 1, localId, serverMute, !serverMute);
                speakers.finishTick();
                assertEquals(List.of(new Speaker(id, "Mochi", true)), speakers.visible());
            }
        }
    }

    private void observe(SourceInfo info, boolean active, boolean audible, boolean closed, float volume) {
        observe(info, active, audible, closed, volume, localId, false, false);
    }

    private void observe(SourceInfo info, boolean active, boolean audible, boolean closed, float volume,
                         UUID self, boolean serverMute, boolean micMute) {
        var source = stub(ClientAudioSource.class, Map.of("getSourceInfo", info, "isActivated", active,
                "isClosed", closed, "canHear", audible, "getEffectiveVolume", volume));
        var connection = stub(ServerConnection.class, Map.of("getPlayerById", Optional.of(proximity.getPlayerInfo())));
        var line = stub(ClientSourceLine.class, Map.of("getName", "proximity"));
        var lines = stub(ClientSourceLineManager.class, Map.of("getLineById", Optional.of(line)));
        var config = stub(ClientConfig.Voice.class, Map.of("getVolume", new DoubleConfigEntry(volume, 0, 2),
                "getVolumes", volumes, "getMicrophoneDisabled", new BooleanConfigEntry(micMute)));
        var client = stub(PlasmoVoiceClient.class, Map.of("getSourceLineManager", lines,
                "getAudioCapture", stub(AudioCapture.class, Map.of("isServerMuted", serverMute)),
                "getConfig", stub(ClientConfig.class, Map.of("getVoice", config))));
        PlasmoSpeakers.observeSource(client, speakers, source, connection, volumes, self);
    }

    private static PlasmoVoiceClient voice(boolean capturing, boolean active, boolean serverMute, boolean micMute) {
        var capture = stub(AudioCapture.class, Map.of("isActive", capturing, "isServerMuted", serverMute));
        var channel = stub(ClientActivation.class, Map.of("isActive", active, "isDisabled", false));
        var manager = stub(ClientActivationManager.class, Map.of("getActivations", List.of(channel)));
        var config = stub(ClientConfig.Voice.class, Map.of("getMicrophoneDisabled", new BooleanConfigEntry(micMute)));
        return stub(PlasmoVoiceClient.class, Map.of("getAudioCapture", capture, "getActivationManager", manager,
                "getConfig", stub(ClientConfig.class, Map.of("getVoice", config))));
    }

    private static <T> T stub(Class<T> type, Map<String, Object> answers) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (!answers.containsKey(method.getName())) {
                throw new AssertionError(method);
            }
            return answers.get(method.getName());
        }));
    }
}
