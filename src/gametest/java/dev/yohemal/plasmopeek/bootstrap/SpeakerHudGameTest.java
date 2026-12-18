package dev.yohemal.plasmopeek.bootstrap;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import dev.yohemal.plasmopeek.core.speaker.HudSettings;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Alignment;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Animation;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Content;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Side;
import dev.yohemal.plasmopeek.core.speaker.HudSettings.Theme;
import dev.yohemal.plasmopeek.core.speaker.Speaker;
import dev.yohemal.plasmopeek.infra.config.HudSettingsStore;
import dev.yohemal.plasmopeek.presentation.settings.HudSettingsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import su.plo.voice.api.client.PlasmoVoiceClient;
import su.plo.voice.api.server.PlasmoVoiceServer;
import su.plo.voice.api.server.audio.provider.ArrayAudioFrameProvider;
import su.plo.voice.api.server.audio.source.ServerAudioSource;
import su.plo.voice.api.server.audio.source.ServerDirectSource;
import su.plo.voice.api.server.audio.source.ServerPlayerSource;
import su.plo.voice.proto.data.player.VoicePlayerInfo;
import su.plo.voice.proto.packets.tcp.clientbound.PlayerDisconnectPacket;
import su.plo.voice.proto.packets.tcp.clientbound.PlayerInfoUpdatePacket;
import su.plo.voice.server.ModVoiceServer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class SpeakerHudGameTest implements FabricClientGameTest {
    private static final List<String> NAMES = List.of("Haruto", "mikan_08", "BluePenguin", "Sora");
    private static final Speaker FIRST = example(0, false);
    private static final Speaker SECOND = example(1, false);
    private static final Speaker THIRD = example(2, false);
    private boolean talking;
    private boolean overflow;

    private static Speaker example(int index, boolean speaking) {
        return new Speaker(new UUID(0, index + 1), NAMES.get(index), speaking);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        var loader = FabricLoader.getInstance();
        var entries = loader.getEntrypoints("client", ClientModInitializer.class);
        var mod = entries.stream().filter(PlasmoPeekClient.class::isInstance)
                .map(PlasmoPeekClient.class::cast).findFirst().orElseThrow();
        var voice = entries.stream().filter(PlasmoVoiceClient.class::isInstance)
                .map(PlasmoVoiceClient.class::cast).findFirst().orElseThrow();
        context.runOnClient(client -> {
            if (!voice.getAddonManager().isLoaded("pv-addon-plasmo-peek")) {
                throw new AssertionError("Plasmo Voice did not load the addon");
            }
            voice.getConfig().getVoice().getDisableInputDevice().set(true);
            voice.getConfig().getCheckForUpdates().set(false);
            client.getLanguageManager().setSelected("ja_jp");
            client.getLanguageManager().onResourceManagerReload(client.getResourceManager());
            ClientTickEvents.START_CLIENT_TICK.register(mc -> {
                if (mc.level != null && talking) {
                    mod.speakers.hear(THIRD.id(), THIRD.name());
                }
                if (mc.level != null && overflow) {
                    for (int i = 5; i <= 25; i++) {
                        mod.speakers.nearby(new UUID(0, i), "Guest" + i);
                    }
                }
            });
        });
        try (var world = context.worldBuilder().create()) {
            context.waitFor(client -> client.level != null && client.gui.screen() == null);
            world.getConnection().waitForChunksRender();
            context.waitFor(client -> voice.getUdpClientManager().isConnected(), 500);
            context.takeScreenshot("silent");
            checkVoiceStream(context, world, mod, voice, false);
            if (loader.isModLoaded("modmenu")) {
                context.setScreen(() -> new ModMenuIntegration().getModConfigScreenFactory().create(null));
                context.waitForScreen(HudSettingsScreen.class);
                cycle(context, Side.class);
                assertSaved(new HudSettings(Side.RIGHT, Alignment.CENTER, Content.BOTH, false, 30));
                context.getInput().pressKey(InputConstants.KEY_ESCAPE);
                context.waitFor(client -> client.gui.screen() == null);
                open(context);
                cycle(context, Side.class);
                closeWithDone(context, HudSettings.DEFAULT);
            }

            setScale(context, 2);
            var self = context.computeOnClient(client ->
                    new Speaker(client.player.getUUID(), client.player.getScoreboardName(), false));
            var mutedSelf = new Speaker(self.id(), self.name(), Speaker.State.MUTED);
            expect(context, mod);
            open(context);
            cycle(context, Boolean.class);
            expect(context, mod, self);
            context.takeScreenshot("settings");
            closeWithDone(context, new HudSettings(Side.LEFT, Alignment.CENTER, Content.BOTH, true, 30));
            expect(context, mod, self);
            context.runOnClient(client -> voice.getConfig().getVoice().getMicrophoneDisabled().set(true));
            expect(context, mod, mutedSelf);
            context.takeScreenshot("muted-self");
            context.runOnClient(client -> voice.getConfig().getVoice().getMicrophoneDisabled().set(false));
            expect(context, mod, self);
            checkVoiceStream(context, world, mod, voice, true, self);

            var guests = addGuests(context, voice);
            expect(context, mod, self, FIRST, SECOND, THIRD);
            context.takeScreenshot("idle");
            checkEligibility(context, mod, voice, guests.getFirst(), self);
            checkAppearance(context, mod, self);
            context.runOnClient(client -> talking = false);
            expect(context, mod, self, FIRST, SECOND, THIRD);
            context.runOnClient(client -> talking = true);
            open(context);
            cycle(context, Side.class);
            cycle(context, Alignment.class);
            captureSettings(context, "settings-right");
            closeWithDone(context, new HudSettings(Side.RIGHT, Alignment.TOP, Content.BOTH, true, 30));
            context.takeScreenshot("right-top");
            context.runOnClient(client -> voice.getConfig().getVoice().getMicrophoneDisabled().set(true));
            expect(context, mod, example(2, true), mutedSelf, FIRST, SECOND);
            context.takeScreenshot("muted-right");
            checkDisplaySize(context);
            context.runOnClient(client -> voice.getConfig().getVoice().getMicrophoneDisabled().set(false));
            expect(context, mod, example(2, true), self, FIRST, SECOND);
            open(context);
            cycle(context, Content.class);
            closeWithDone(context, new HudSettings(Side.RIGHT, Alignment.TOP, Content.ICON_ONLY, true, 30));
            context.takeScreenshot("icons");
            context.runOnClient(client -> voice.getConfig().getVoice().getMicrophoneDisabled().set(true));
            expect(context, mod, example(2, true), mutedSelf, FIRST, SECOND);
            context.takeScreenshot("muted-icons");
            open(context);
            cycle(context, Content.class);
            if (PlasmoPeekClient.SETTINGS.current().effectiveAnimation() != Animation.NONE) {
                throw new AssertionError("Head bounce should be inactive without icons");
            }
            checkReplay(context, false);
            cycle(context, Alignment.class);
            closeWithDone(context, new HudSettings(Side.RIGHT, Alignment.CENTER, Content.ID_ONLY, true, 30));
            expect(context, mod, example(2, true), mutedSelf, FIRST, SECOND);
            context.takeScreenshot("muted-ids");
            context.runOnClient(client -> voice.getConfig().getVoice().getMicrophoneDisabled().set(false));
            expect(context, mod, example(2, true), self, FIRST, SECOND);
            context.takeScreenshot("ids");
            open(context);
            cycle(context, Animation.class);
            assertSaved(new HudSettings(Side.RIGHT, Alignment.CENTER, Content.ID_ONLY, true, 30, 100,
                    Theme.DARK, Animation.SLIDE));
            if (PlasmoPeekClient.SETTINGS.current().effectiveAnimation() != Animation.SLIDE) {
                throw new AssertionError("Slide should be available without icons");
            }
            checkReplay(context, true);
            context.takeScreenshot("ids-slide-preview");
            for (int i = 1; i < Animation.values().length; i++) {
                cycle(context, Animation.class);
            }
            cycle(context, Content.class);
            cycle(context, Alignment.class);
            cycle(context, Side.class);
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            context.waitFor(client -> client.gui.screen() == null);
            assertSaved(new HudSettings(Side.LEFT, Alignment.TOP, Content.BOTH, true, 30));
            context.takeScreenshot("left-top");

            context.getInput().resizeWindow(640, 360);
            setScale(context, 1);
            context.takeScreenshot("small-window");
            context.getInput().resizeWindow(960, 540);
            setScale(context, 0);
            context.takeScreenshot("auto-scale");
            context.runOnClient(client -> {
                overflow = true;
                for (int line = 1; line <= 10; line++) {
                    client.gui.hud.getChat().addClientSystemMessage(Component.literal("Chat " + line));
                }
            });
            context.waitTicks(3);
            context.takeScreenshot("overflow-chat");
            context.getInput().pressKey(InputConstants.KEY_F1);
            context.waitFor(client -> client.gui.hud.isHidden());
            context.takeScreenshot("hidden");
            context.getInput().pressKey(InputConstants.KEY_F1);
            context.runOnClient(client -> {
                overflow = false;
                client.gui.hud.getChat().clearMessages(false);
            });
            open(context);
            cycle(context, Boolean.class);
            cycle(context, Alignment.class);
            closeWithDone(context, HudSettings.DEFAULT);
            expect(context, mod, example(2, true));
            context.takeScreenshot("speaking-only");
            checkOpacity(context, mod, self);
            context.runOnClient(client -> {
                talking = false;
                for (var guest : guests) {
                    client.level.removeEntity(guest.getId(), Entity.RemovalReason.DISCARDED);
                }
            });
            expect(context, mod, self);
            open(context);
            cycle(context, Boolean.class);
            closeWithDone(context, new HudSettings(Side.LEFT, Alignment.CENTER, Content.BOTH, false, 1));
            expect(context, mod);
        }
    }

    // Test-only client entities and Plasmo Voice presence packets exercise the normal proximity filter.
    private static List<RemotePlayer> addGuests(ClientGameTestContext context, PlasmoVoiceClient voice) {
        return context.computeOnClient(client -> {
            var guests = new ArrayList<RemotePlayer>();
            for (int i = 0; i < NAMES.size(); i++) {
                var speaker = example(i, false);
                var guest = new RemotePlayer(client.level, new GameProfile(speaker.id(), speaker.name()));
                guest.setId(-100 - i);
                guest.snapTo(client.player.position().add(0, 3 + i, 0));
                client.level.addEntity(guest);
                guests.add(guest);
                if (i < 3) {
                    voice.getServerConnection().orElseThrow().handle(new PlayerInfoUpdatePacket(
                            new VoicePlayerInfo(speaker.id(), speaker.name(), false, false, false)));
                }
            }
            return guests;
        });
    }

    private static void checkEligibility(ClientGameTestContext context, PlasmoPeekClient mod,
                                         PlasmoVoiceClient voice, RemotePlayer guest, Speaker self) {
        var connection = voice.getServerConnection().orElseThrow();
        var volumes = voice.getConfig().getVoice().getVolumes();
        int range = voice.getActivationManager().getActivationByName("proximity").orElseThrow().getDistance();
        context.runOnClient(client -> guest.snapTo(client.player.position().add(0, range + 1, 0)));
        expect(context, mod, self, SECOND, THIRD);
        context.runOnClient(client -> guest.snapTo(client.player.position().add(0, range, 0)));
        expect(context, mod, self, SECOND, THIRD, FIRST);
        context.runOnClient(client -> volumes.setPlayerMute(FIRST.id(), true));
        expect(context, mod, self, SECOND, THIRD);
        context.runOnClient(client -> volumes.setPlayerMute(FIRST.id(), false));
        expect(context, mod, self, SECOND, THIRD, FIRST);
        for (int i = 0; i < 3; i++) {
            var muted = new VoicePlayerInfo(FIRST.id(), FIRST.name(), i == 0, i == 1, i == 2);
            context.runOnClient(client -> connection.handle(new PlayerInfoUpdatePacket(muted)));
            expect(context, mod, self, SECOND, THIRD);
            context.runOnClient(client -> connection.handle(new PlayerInfoUpdatePacket(
                    new VoicePlayerInfo(FIRST.id(), FIRST.name(), false, false, false))));
            expect(context, mod, self, SECOND, THIRD, FIRST);
        }
        context.runOnClient(client -> connection.handle(new PlayerDisconnectPacket(FIRST.id())));
        expect(context, mod, self, SECOND, THIRD);
        context.runOnClient(client -> {
            volumes.setMute("proximity", true);
            connection.handle(new PlayerInfoUpdatePacket(new VoicePlayerInfo(FIRST.id(), FIRST.name(), false, false, false)));
        });
        expect(context, mod);
        context.runOnClient(client -> volumes.setMute("proximity", false));
        expect(context, mod, self, FIRST, SECOND, THIRD);
    }

    private static void expect(ClientGameTestContext context, PlasmoPeekClient mod, Speaker... players) {
        context.waitTicks(3);
        var actual = context.computeOnClient(client -> List.copyOf(mod.speakers.visible()));
        if (!actual.equals(List.of(players))) {
            throw new AssertionError("Expected " + List.of(players) + " but got " + actual);
        }
    }

    private void checkAppearance(ClientGameTestContext context, PlasmoPeekClient mod, Speaker self) {
        for (var animation : List.of(Animation.SLIDE, Animation.FADE, Animation.ZOOM, Animation.NONE, Animation.BOUNCE)) {
            open(context);
            cycle(context, Animation.class);
            var name = animation.name().toLowerCase(Locale.ROOT);
            checkReplay(context, animation != Animation.NONE);
            context.takeScreenshot("animation-preview-" + name);
            closeWithDone(context, new HudSettings(Side.LEFT, Alignment.CENTER, Content.BOTH, true, 30, 100,
                    Theme.DARK, animation));
            context.runOnClient(client -> talking = true);
            context.waitFor(client -> mod.speakers.speakingNanos(THIRD.id(), System.nanoTime()) >= 90_000_000L, 500);
            context.takeScreenshot(switch (animation) {
                case NONE -> "bounce-off";
                case BOUNCE -> "bounce-on";
                default -> "animation-" + name;
            });
            expect(context, mod, example(2, true), self, FIRST, SECOND);
            if (animation != Animation.BOUNCE) {
                context.runOnClient(client -> talking = false);
                expect(context, mod, self, FIRST, SECOND, THIRD);
            }
        }
        context.waitFor(client -> mod.speakers.speakingNanos(THIRD.id(), System.nanoTime()) >= 300_000_000L, 500);
        context.takeScreenshot("left-center");
        context.waitFor(client -> mod.speakers.speakingNanos(THIRD.id(), System.nanoTime()) >= 1_390_000_000L, 500);
        context.takeScreenshot("bounce-repeat");
        context.waitFor(client -> mod.speakers.speakingNanos(THIRD.id(), System.nanoTime()) >= 1_600_000_000L, 500);

        // Keep the same speaker active while comparing the four themes.
        for (var theme : List.of(Theme.LIGHT, Theme.MINECRAFT, Theme.TRANSPARENT, Theme.DARK)) {
            open(context);
            cycle(context, Theme.class);
            var name = theme.name().toLowerCase(Locale.ROOT);
            context.takeScreenshot("theme-preview-" + name);
            closeWithDone(context, new HudSettings(Side.LEFT, Alignment.CENTER, Content.BOTH, true, 30, 100,
                    theme, Animation.BOUNCE));
            context.takeScreenshot("theme-" + name);
        }
    }

    private static void checkReplay(ClientGameTestContext context, boolean enabled) {
        String key = "plasmo_peek.settings.replay";
        context.runOnClient(client -> {
            var text = Component.translatable(key).getString();
            var replay = client.gui.screen().children().stream().filter(Button.class::isInstance)
                    .map(Button.class::cast).filter(button -> button.getMessage().getString().equals(text))
                    .findFirst().orElseThrow();
            if (replay.active != enabled) throw new AssertionError("Unexpected replay state");
        });
        if (enabled) {
            context.clickScreenButton(key);
            context.waitTicks(2);
        }
    }

    private static void checkDisplaySize(ClientGameTestContext context) {
        for (int percent : new int[]{50, 137, 200, 100}) {
            open(context);
            context.runOnClient(client -> {
                var slider = client.gui.screen().children().stream().filter(AbstractSliderButton.class::isInstance)
                        .map(AbstractSliderButton.class::cast).skip(1).findFirst().orElseThrow();
                var button = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0);
                double start = slider.getX() + 4;
                double y = slider.getY() + 10;
                double delta = (slider.getWidth() - 8) * (percent - 50) / 150.0;
                var drag = new MouseButtonEvent(start + delta, y, button);
                slider.mouseClicked(new MouseButtonEvent(start, y, button), false);
                slider.mouseDragged(drag, delta, 0);
                if (PlasmoPeekClient.SETTINGS.current().scalePercent() != percent) {
                    throw new AssertionError("Display size did not change during drag");
                }
                slider.mouseReleased(drag);
            });
            context.waitTicks(2);
            if (percent == 200) context.takeScreenshot("scale-preview");
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            context.waitFor(client -> client.gui.screen() == null);
            assertSaved(new HudSettings(Side.RIGHT, Alignment.TOP, Content.BOTH, true, 30, percent));
            context.waitTicks(3);
            context.takeScreenshot("scale-" + percent);
        }
    }

    private static void checkOpacity(ClientGameTestContext context, PlasmoPeekClient mod, Speaker self) {
        setScale(context, 2);
        open(context);
        if (context.computeOnClient(client -> slider(client.gui.screen().children()).active)) {
            throw new AssertionError("Idle opacity should be inactive in speaking-only mode");
        }
        cycle(context, Boolean.class);
        for (int percent : new int[]{65, 99, 1}) {
            context.runOnClient(client -> {
                var slider = slider(client.gui.screen().children());
                if (!slider.active) {
                    throw new AssertionError("Opacity slider stayed inactive");
                }
                double x = slider.getX() + 4 + (slider.getWidth() - 8) * (percent - 1) / 98.0;
                var click = new MouseButtonEvent(x, slider.getY() + 10, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
                if (!slider.mouseClicked(click, false)) {
                    throw new AssertionError("Slider did not accept click");
                }
                slider.mouseReleased(click);
            });
            context.waitTicks(2);
            if (percent == 65) {
                captureSettings(context, "opacity-preview");
            }
            var saved = new HudSettings(Side.LEFT, Alignment.CENTER, Content.BOTH, true, percent);
            closeWithDone(context, saved);
            expect(context, mod, example(2, true), self, FIRST, SECOND);
            context.takeScreenshot("opacity-" + percent);
            open(context);
            if (percent == 1) {
                cycle(context, Content.class);
                cycle(context, Content.class);
                for (int i = 0; i < 3; i++) cycle(context, Theme.class);
                closeWithDone(context, new HudSettings(Side.LEFT, Alignment.CENTER, Content.ID_ONLY, true, 1, 100,
                        Theme.TRANSPARENT, Animation.BOUNCE));
                context.takeScreenshot("ids-transparent-1");
                open(context);
                cycle(context, Theme.class);
                cycle(context, Content.class);
                assertSaved(saved);
            }
            if (percent == 65) {
                cycle(context, Boolean.class);
                closeWithDone(context, new HudSettings(Side.LEFT, Alignment.CENTER, Content.BOTH, false, 65));
                expect(context, mod, example(2, true));
                open(context);
                cycle(context, Boolean.class);
                closeWithDone(context, saved);
                expect(context, mod, example(2, true), self, FIRST, SECOND);
                open(context);
            }
        }
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitFor(client -> client.gui.screen() == null);
    }

    private static AbstractSliderButton slider(List<?> widgets) {
        return widgets.stream().filter(AbstractSliderButton.class::isInstance).map(AbstractSliderButton.class::cast)
                .findFirst().orElseThrow();
    }

    private static void setScale(ClientGameTestContext context, int scale) {
        context.runOnClient(client -> {
            client.options.guiScale().set(scale);
            client.resizeGui();
        });
        context.waitTicks(3);
    }

    private static void open(ClientGameTestContext context) {
        context.getInput().pressKey(InputConstants.KEY_K);
        context.waitForScreen(HudSettingsScreen.class);
    }

    private static void cycle(ClientGameTestContext context, Class<?> type) {
        context.runOnClient(client -> {
            for (var child : client.gui.screen().children()) {
                if (child instanceof CycleButton<?> button && type.isInstance(button.getValue())) {
                    if (!button.active) throw new AssertionError("Inactive option " + type);
                    button.onPress(new MouseButtonEvent(button.getX() + 5, button.getY() + 5,
                            new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)));
                    return;
                }
            }
            throw new AssertionError("Option missing " + type);
        });
        context.waitTicks(2);
    }

    private static void captureSettings(ClientGameTestContext context, String name) {
        context.takeScreenshot(name);
        for (String language : List.of("en_us", "ja_jp")) {
            context.runOnClient(client -> {
                client.getLanguageManager().setSelected(language);
                client.getLanguageManager().onResourceManagerReload(client.getResourceManager());
            });
            context.waitTicks(2);
            if (language.equals("en_us")) context.takeScreenshot(name + "-en");
        }
    }

    private static void closeWithDone(ClientGameTestContext context, HudSettings settings) {
        assertSaved(settings);
        context.clickScreenButton("gui.done");
        context.waitFor(client -> client.gui.screen() == null);
        context.waitTicks(3);
    }

    private static void assertSaved(HudSettings expected) {
        var store = PlasmoPeekClient.SETTINGS;
        if (!expected.equals(store.current())) {
            throw new AssertionError("Expected live settings " + expected + " but got " + store.current());
        }
        if (!store.flush()) {
            throw new AssertionError("Could not persist settings");
        }
        var current = new HudSettingsStore(FabricLoader.getInstance().getConfigDir());
        if (!expected.equals(current.current())) {
            throw new AssertionError("Expected " + expected + " but read " + current.current());
        }
    }

    // Send silent Opus frames from the integrated server through Plasmo Voice's own UDP connection.
    private static void checkVoiceStream(ClientGameTestContext context, TestSingleplayerContext world,
                                         PlasmoPeekClient mod, PlasmoVoiceClient clientVoice,
                                         boolean proximity, Speaker... after) {
        var id = context.computeOnClient(client -> client.player.getUUID());
        var server = world.getServer();
        PlasmoVoiceServer voice = ModVoiceServer.INSTANCE;
        ServerAudioSource<?> source = server.computeOnServer(mc -> {
            var player = voice.getPlayerManager().getPlayerById(id).orElseThrow();
            var line = voice.getSourceLineManager().getLineByName("proximity").orElseThrow();
            if (proximity) {
                var local = line.createPlayerSource(player, false);
                // This single-player test source needs to be audible to its own sender.
                local.clearFilters();
                return local;
            }
            var direct = line.createDirectSource(player, false);
            direct.setSender(player);
            return direct;
        });
        try (var frames = new ArrayAudioFrameProvider(voice, false)) {
            frames.addSamples(new short[960 * 20]);
            frames.setLoop(true);
            var sender = source instanceof ServerPlayerSource local
                    ? local.createAudioSender(frames, (short) 16)
                    : ((ServerDirectSource) source).createAudioSender(frames);
            sender.start();
            try {
                context.waitFor(client -> mod.speakers.visible().size() == 1
                        && mod.speakers.visible().getFirst().id().equals(id)
                        && mod.speakers.visible().getFirst().speaking(), 500);
                context.takeScreenshot(proximity ? "proximity" : "direct");
                // Mute while the test server is still sending our own voice back to us.
                context.runOnClient(client -> clientVoice.getConfig().getVoice().getMicrophoneDisabled().set(true));
                if (after.length == 0) {
                    expect(context, mod);
                } else {
                    expect(context, mod, new Speaker(id, after[0].name(), Speaker.State.MUTED));
                }
            } finally {
                sender.stop();
                context.runOnClient(client -> clientVoice.getConfig().getVoice().getMicrophoneDisabled().set(false));
            }
        } finally {
            server.runOnServer(mc -> source.remove());
        }
        var expected = List.of(after);
        context.waitFor(client -> mod.speakers.visible().equals(expected), 500);
        context.takeScreenshot(proximity ? "proximity-ended" : "direct-ended");
    }

}
