package dev.yohemal.plasmopeek.presentation.mixin.skin;

import com.mojang.blaze3d.platform.NativeImage;
import dev.yohemal.plasmopeek.presentation.compat.HeadTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
<% if (mc < 12104) { %>
import net.minecraft.client.renderer.texture.HttpTexture;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HttpTexture.class)
abstract class SkinUploadMixin {
    @Inject(method = "upload", at = @At("HEAD"))
    private void plasmoPeekCapture(NativeImage image, CallbackInfo ci) {
        HeadTextures.capture(this, image);
    }
}
<% } else { %>
import net.minecraft.client.renderer.texture.SkinTextureDownloader;
import net.minecraft.core.ClientAsset;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

@Mixin(SkinTextureDownloader.class)
abstract class SkinUploadMixin {
    @Inject(method = "registerTextureInManager", at = @At("HEAD"))
    private void plasmoPeekCapture(ClientAsset.Texture skin, NativeImage image,
                                   CallbackInfoReturnable<CompletableFuture<ClientAsset.Texture>> cir) {
        HeadTextures.capture(skin.texturePath(), image);
    }
}
<% } %>
