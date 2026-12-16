package dev.yohemal.plasmopeek.infra.plasmo;

import su.plo.voice.api.addon.AddonInitializer;
import su.plo.voice.api.addon.AddonLoaderScope;
import su.plo.voice.api.addon.annotation.Addon;
import su.plo.voice.api.client.PlasmoVoiceClient;
import su.plo.voice.api.client.audio.source.ClientAudioSource;
import su.plo.voice.api.client.config.ClientConfig;

import java.util.UUID;

@Addon(id = "pv-addon-plasmo-peek", name = "Plasmo Peek", scope = AddonLoaderScope.CLIENT,
        version = "${addonVersion}", authors = "YOHEMAL")
public final class VoiceAddon implements AddonInitializer {
    @${guice ? 'javax.inject.Inject' : 'su.plo.voice.api.addon.InjectPlasmoVoice'}
    private PlasmoVoiceClient injected;
    private volatile PlasmoVoiceClient active;

    @Override
    public void onAddonInitialize() {
        active = injected;
    }

    @Override
    public void onAddonShutdown() {
        active = null;
    }

    public PlasmoVoiceClient client() {
        return active;
    }

    static boolean canListen(UUID id, ClientConfig.Voice.Volumes volumes) {
<% if (oldVolumes) { %>
        // Before the per-player accessors, Plasmo stored both values under source_<player UUID>.
        String key = "source_" + id;
        return !volumes.getMute(key).value() && volumes.getVolume(key).value() > 0;
<% } else { %>
        return !volumes.getPlayerMute(id).value() && volumes.getPlayerVolume(id).value() > 0;
<% } %>
    }

    static boolean audible(ClientAudioSource<?> source, PlasmoVoiceClient voice) {
        if (source.isClosed() || !source.isActivated() || !source.canHear()) {
            return false;
        }
<% if (oldVolumes) { %>
        var line = voice.getSourceLineManager().getLineById(source.getSourceInfo().getLineId()).orElse(null);
        var config = voice.getConfig().getVoice();
        var volumes = config.getVolumes();
        return line != null && config.getVolume().value() > 0 && !volumes.getMute(line.getName()).value()
                && volumes.getVolume(line.getName()).value() > 0;
<% } else { %>
        return source.getEffectiveVolume() > 0;
<% } %>
    }
}
