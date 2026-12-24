package dev.mordo.kairo.mixin.mc;

import com.mojang.blaze3d.platform.NativeImage;
import dev.mordo.kairo.render.SkinPixels;
import net.minecraft.client.renderer.texture.SkinTextureDownloader;
import net.minecraft.core.ClientAsset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

/** 26.4 throws a downloaded skin's image away once it's on the graphics card. 3D skin layers are built from it. */
@Mixin(SkinTextureDownloader.class)
public class SkinPixelsMixin {
	@Inject(method = "registerTextureInManager", at = @At("HEAD"))
	private void kairo$keepPixels(ClientAsset.Texture texture, NativeImage contents, CallbackInfoReturnable<CompletableFuture<ClientAsset.Texture>> cir) {
		SkinPixels.keep(texture.texturePath(), contents);
	}
}
