package dev.yohemal.plasmopeek.presentation.compat;

import com.mojang.blaze3d.platform.InputConstants;
import dev.yohemal.plasmopeek.presentation.hud.SpeakerHud;
import net.fabricmc.fabric.api.client.${mc >= 260100 ? 'keymapping.v1.KeyMappingHelper' : 'keybinding.v1.KeyBindingHelper'};
<% if (mc >= 12106) { %>
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.${mc >= 12111 ? 'Identifier' : 'ResourceLocation'};
<% } else { %>
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
<% } %>
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.${graphics};
import net.minecraft.client.gui.components.${mc >= 260100 ? 'PlayerFaceExtractor' : 'PlayerFaceRenderer'};
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;

import java.util.UUID;

public record GameUi(${graphics} gui) {
    public static KeyMapping registerKey() {
        // Minecraft uses this ID in options.txt. Keep existing custom key bindings after the rename.
        var key = new KeyMapping("key.plasmo_popper.settings", InputConstants.KEY_K,
                ${mc >= 12109 ? 'KeyMapping.Category.MULTIPLAYER' : '"key.categories.multiplayer"'});
        return ${mc >= 260100 ? 'KeyMappingHelper.registerKeyMapping' : 'KeyBindingHelper.registerKeyBinding'}(key);
    }

    public static void registerHud(SpeakerHud hud) {
<% if (mc >= 12106) { %>
        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
                ${mc >= 12111 ? 'Identifier' : 'ResourceLocation'}.fromNamespaceAndPath("plasmo_peek", "speakers"),
                ${mc >= 260400 ? 'gui' : '(gui, delta)'} -> hud.draw(new GameUi(gui)));
<% } else { %>
        HudRenderCallback.EVENT.register((gui, delta) -> hud.draw(new GameUi(gui)));
<% } %>
    }

    public static Screen screen(Minecraft client) {
        return client.${mc >= 260200 ? 'gui.screen()' : 'screen'};
    }

    public static void setScreen(Minecraft client, Screen screen) {
        client.${mc >= 260200 ? 'gui.' : ''}setScreen(screen);
    }

    public static boolean hidden(Minecraft client) {
<% if (mc >= 260200) { %>
        return client.gui.hud.isHidden() || client.gui.hud.getDebugOverlay().showDebugScreen();
<% } else if (mc >= 12002) { %>
        return client.options.hideGui || client.getDebugOverlay().showDebugScreen();
<% } else { %>
        return client.options.hideGui || client.options.renderDebug;
<% } %>
    }

    public static String name(PlayerInfo info) {
        return info.getProfile().${mc >= 12109 ? 'name' : 'getName'}();
    }

    public int guiHeight() { return gui.guiHeight(); }
    public int guiWidth() { return gui.guiWidth(); }

    public void pushTransform(float x, float y, float scale) {
        var pose = gui.pose();
<% if (mc >= 12106) { %>
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
<% } else { %>
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1);
<% } %>
    }

    public void popTransform() {
        gui.pose().${mc >= 12106 ? 'popMatrix' : 'popPose'}();
    }

    public void fill(int left, int top, int right, int bottom, int color) {
        gui.fill(left, top, right, bottom, color);
    }

    public void text(Font font, String name, int x, int y, int color, boolean shadow) {
<% if (mc < 12106) { %>
        // Older Font.adjustColor interprets alpha 0..3 as fully opaque. Use its lowest translucent value.
        if ((color >>> 24) < 4) {
            color = 0x04000000 | (color & 0xFFFFFF);
        }
<% } %>
        gui.${mc >= 260100 ? 'text' : 'drawString'}(font, name, x, y, color, shadow);
    }

    public void centeredText(Font font, Component text, int x, int y, int color) {
        gui.${mc >= 260100 ? 'centeredText' : 'drawCenteredString'}(font, text, x, y, color);
    }

    public void face(PlayerInfo player, UUID id, int x, int y, int size, int color) {
<% if (mc < 12002) { %>
        var skin = player == null ? DefaultPlayerSkin.getDefaultSkin(id) : player.getSkinLocation();
<% } else { %>
        var skin = player == null ? DefaultPlayerSkin.get(id) : player.getSkin();
<% } %>
        var head = (color >>> 24) == 255 ? null : HeadTextures.resolve(skin${mc < 12002 ? '' : mc < 12109 ? '.texture()' : '.body().texturePath()'});
<% if (mc >= 12102) { %>
        if (head != null) {
            gui.blit(${mc >= 260400 ? 'net.minecraft.client.gui.GuiPipeline.TEXTURED' : mc >= 12106 ? 'net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED' : 'net.minecraft.client.renderer.RenderType::guiTextured'},
                    head, x, y, 0f, 0f, size, size, 8, 8, 8, 8, color);
            return;
        }
<% } %>
<% if (mc >= 260100) { %>
        PlayerFaceExtractor.extractRenderState(gui, skin, x, y, size, color);
<% } else if (mc >= 12102) { %>
        PlayerFaceRenderer.draw(gui, skin, x, y, size, color);
<% } else { %>
        gui.setColor(1, 1, 1, (color >>> 24) / 255f);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        try {
            if (head != null) {
                gui.blit(head, x, y, size, size, 0f, 0f, 8, 8, 8, 8);
            } else {
                PlayerFaceRenderer.draw(gui, skin, x, y, size);
            }
        } finally {
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
            gui.setColor(1, 1, 1, 1);
        }
<% } %>
    }
}
