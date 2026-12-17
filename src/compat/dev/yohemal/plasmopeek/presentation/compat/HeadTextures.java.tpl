<% def Id = mc >= 12111 ? 'Identifier' : 'ResourceLocation' %>
package dev.yohemal.plasmopeek.presentation.compat;

import com.mojang.blaze3d.platform.NativeImage;
import dev.yohemal.plasmopeek.presentation.hud.HeadPixels;
import net.minecraft.client.Minecraft;
<% if (mc >= 260400) { %>
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
<% } else { %>
import net.minecraft.client.renderer.texture.DynamicTexture;
<% } %>
import net.minecraft.resources.${Id};
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;

import static dev.yohemal.plasmopeek.presentation.hud.HeadPixels.SIZE;

public final class HeadTextures {
    private static final Map<${Id}, HeadTextures> HEADS = new HashMap<>();
    private static int tick;
    private static int nextId;
    private final Object source;
    private final CompletableFuture<int[]> pixels;
    private ${Id} icon;
    private int lastUsed;
<% if (mc >= 260400) { %>
    private TextureResources resources;
<% } %>
<% if (mc < 12104 || mc >= 260400) { %>
    // Keep only the face while Minecraft owns the original texture. Downloads can finish off-thread.
    private static final Map<Object, int[]> CAPTURED = new WeakHashMap<>();

    public static synchronized void capture(Object key, NativeImage image) {
        int[] face = compose(image);
        if (face != null) CAPTURED.put(key, face);
    }

    private static synchronized int[] captured(Object key) {
        return CAPTURED.get(key);
    }
<% } %>

    private static int[] compose(NativeImage image) {
        if (image.getWidth() != 64 || (image.getHeight() != 64 && image.getHeight() != 32)) return null;
        try {
            return HeadPixels.compose(image::${mc >= 12102 ? 'getPixel' : 'getPixelRGBA'});
        } catch (IllegalStateException | IllegalArgumentException unavailable) {
            // Other skin providers may release CPU pixels after upload. Use the normal face renderer.
            return null;
        }
    }

    private HeadTextures(Object source, ${Id} skin, ResourceManager manager) {
        this.source = source;
        if (source instanceof int[] face) {
            pixels = CompletableFuture.completedFuture(face);
        } else if (source instanceof NativeImage image) {
            pixels = CompletableFuture.completedFuture(compose(image));
        } else {
            // Default skins and resource packs aren't downloaded player textures.
            pixels = CompletableFuture.supplyAsync(() -> {
                try (var stream = manager.open(skin); var image = NativeImage.read(stream)) {
                    return compose(image);
                } catch (IOException | RuntimeException unavailable) {
                    return null;
                }
            });
        }
    }

    static ${Id} resolve(${Id} skin) {
        var client = Minecraft.getInstance();
        var texture = client.getTextureManager().getTexture(skin);
<% if (mc >= 260400) { %>
        Object source = captured(skin);
<% } else { %>
        Object source = texture instanceof DynamicTexture dynamic ? dynamic.getPixels() : null;
<% if (mc < 12104) { %>
        if (source == null) source = captured(texture);
<% } %>
<% } %>
        if (source == null) source = texture;
        var head = HEADS.get(skin);
        if (head == null || head.source != source) {
            if (head != null) head.release(client);
            head = new HeadTextures(source, skin, client.getResourceManager());
            HEADS.put(skin, head);
        }
        head.lastUsed = tick;
        if (head.icon == null) {
            int[] face = head.pixels.getNow(null);
            if (face != null) head.upload(client, face);
        }
        return head.icon;
    }

    private void upload(Minecraft client, int[] face) {
        var image = new NativeImage(SIZE, SIZE, false);
        for (int i = 0; i < face.length; i++) {
            image.${mc >= 12102 ? 'setPixel' : 'setPixelRGBA'}(i % SIZE, i / SIZE, face[i]);
        }
        icon = ${mc >= 12100 ? Id + '.fromNamespaceAndPath' : 'new ResourceLocation'}("plasmo_peek", "head/" + nextId++);
<% if (mc >= 260400) { %>
        try (image) {
            resources = TextureResources.from2dImage(icon::toString, image);
            client.getTextureManager().registerProvider(icon, new ExternalTextureProvider(resources));
        }
<% } else { %>
        client.getTextureManager().register(icon, new DynamicTexture(${mc >= 12105 ? 'icon::toString, ' : ''}image));
<% } %>
    }

    private void release(Minecraft client) {
        if (icon == null) return;
        client.getTextureManager().release(icon);
<% if (mc >= 260400) { %>
        resources.close();
<% } %>
    }

    public static void onStart(Minecraft client) {
        if (client.getResourceManager() instanceof ReloadableResourceManager manager) {
            manager.registerReloadListener((ResourceManagerReloadListener) ignored -> clear(client));
        }
    }

    public static void tick(Minecraft client) {
        if (++tick % 200 != 0) return;
        HEADS.values().removeIf(head -> {
            if (tick - head.lastUsed < 200) return false;
            head.release(client);
            return true;
        });
    }

    public static void clear(Minecraft client) {
        HEADS.values().forEach(head -> head.release(client));
        HEADS.clear();
    }
}
