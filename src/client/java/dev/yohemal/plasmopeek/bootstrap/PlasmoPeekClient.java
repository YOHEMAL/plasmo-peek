package dev.yohemal.plasmopeek.bootstrap;

import dev.yohemal.plasmopeek.core.speaker.impl.SpeakerTracker;
import dev.yohemal.plasmopeek.infra.config.HudSettingsStore;
import dev.yohemal.plasmopeek.infra.plasmo.PlasmoSpeakers;
import dev.yohemal.plasmopeek.infra.plasmo.VoiceAddon;
import dev.yohemal.plasmopeek.presentation.compat.GameUi;
import dev.yohemal.plasmopeek.presentation.compat.HeadTextures;
import dev.yohemal.plasmopeek.presentation.hud.SpeakerHud;
import dev.yohemal.plasmopeek.presentation.settings.HudSettingsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;
import su.plo.voice.api.client.PlasmoVoiceClient;

public final class PlasmoPeekClient implements ClientModInitializer {
    static final HudSettingsStore SETTINGS = new HudSettingsStore(FabricLoader.getInstance().getConfigDir());
    final SpeakerTracker speakers = new SpeakerTracker();
    private final VoiceAddon plasmo = new VoiceAddon();

    static Screen settingsScreen(Screen parent) {
        return new HudSettingsScreen(parent, SETTINGS);
    }

    @Override
    public void onInitializeClient() {
        PlasmoVoiceClient.getAddonsLoader().load(plasmo);
        var settingsKey = GameUi.registerKey();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> SETTINGS.flush());
        ClientLifecycleEvents.CLIENT_STARTED.register(HeadTextures::onStart);
        ClientLifecycleEvents.CLIENT_STOPPING.register(HeadTextures::clear);
        // Disconnect can arrive on a Netty thread. Both the timers and head textures belong to the client.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            speakers.clear();
            HeadTextures.clear(client);
        }));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            HeadTextures.tick(client);
            while (settingsKey.consumeClick()) {
                if (client.level != null && GameUi.screen(client) == null) {
                    GameUi.setScreen(client, settingsScreen(null));
                }
            }
            if (client.level == null || client.player == null) {
                speakers.clear();
                return;
            }
            PlasmoSpeakers.update(plasmo.client(), speakers, client.player, client.level.players(), SETTINGS.current().alwaysShow());
        });
        GameUi.registerHud(new SpeakerHud(speakers, SETTINGS::current));
    }
}
