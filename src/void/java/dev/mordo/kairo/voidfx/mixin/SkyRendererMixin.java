package dev.mordo.kairo.voidfx.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.commands.RenderPass;
import dev.mordo.kairo.render.VoidSky;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.world.level.MoonPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Kairo Void's moon styles: Minecraft's moon isn't drawn, the sky pass draws yours in its place. */
@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
	@Inject(method = "renderMoon", at = @At("HEAD"), cancellable = true)
	private void kairo$ownMoon(RenderPass pass, MoonPhase phase, float alpha, PoseStack poseStack, CallbackInfo ci) {
		if (VoidSky.ownMoon()) {
			ci.cancel();
		}
	}
}
