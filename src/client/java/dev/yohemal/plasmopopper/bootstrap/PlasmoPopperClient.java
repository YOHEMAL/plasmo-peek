package dev.yohemal.plasmopopper.bootstrap;

import com.mojang.blaze3d.platform.InputConstants;
import dev.yohemal.plasmopopper.core.speaker.impl.SpeakerTracker;
import dev.yohemal.plasmopopper.infra.config.HudSettingsStore;
import dev.yohemal.plasmopopper.infra.plasmo.PlasmoSpeakers;
import dev.yohemal.plasmopopper.presentation.hud.SpeakerHud;
import dev.yohemal.plasmopopper.presentation.settings.HudSettingsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import su.plo.voice.api.client.PlasmoVoiceClient;

public final class PlasmoPopperClient implements ClientModInitializer {
    private static final HudSettingsStore SETTINGS = new HudSettingsStore(
            FabricLoader.getInstance().getConfigDir().resolve("plasmo_popper.properties"));
    final SpeakerTracker speakers = new SpeakerTracker();
    private final PlasmoSpeakers plasmo = new PlasmoSpeakers();

    static Screen settingsScreen(Screen parent) {
        return new HudSettingsScreen(parent, SETTINGS);
    }

    @Override
    public void onInitializeClient() {
        PlasmoVoiceClient.getAddonsLoader().load(plasmo);
        var settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.plasmo_popper.settings",
                InputConstants.KEY_K, KeyMapping.Category.MULTIPLAYER));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> speakers.clear());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (settingsKey.consumeClick()) {
                if (client.level != null && client.gui.screen() == null) {
                    client.gui.setScreen(settingsScreen(null));
                }
            }
            if (client.level == null || client.player == null) {
                speakers.clear();
                return;
            }
            plasmo.update(speakers, client.player, client.level.players(), SETTINGS.current().alwaysShow());
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("plasmo_popper", "speakers"),
                new SpeakerHud(speakers.visible(), SETTINGS::current));
    }
}
