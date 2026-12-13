package dev.mordo.kairo.voidfx.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.render.PortalGlow;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.blockentity.state.EndPortalRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Portal glow: End portals drawn as a deeper starfield. */
@Mixin(TheEndPortalRenderer.class)
abstract class EndPortalMixin {
	@Inject(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/EndPortalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
		at = @At("HEAD"), cancellable = true)
	private void kairo$glow(EndPortalRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
		if (PortalGlow.end()) {
			PortalGlow.end(state.facesToShow, state.blockPos, 0.375f, 0.75f, pose, collector);
			ci.cancel();
		}
	}
}
