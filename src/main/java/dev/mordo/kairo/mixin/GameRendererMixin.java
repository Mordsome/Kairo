package dev.mordo.kairo.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.mods.HurtEffects;
import dev.mordo.kairo.mods.Zoom;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Game renderer hooks: hiding the hand while zoomed, hurt camera tilt strength. (Menu blur: GuiRendererMixin.) */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	/** The world's projection with the hurt tilt, bobbing and nausea in it, for skies drawn on their own (LevelProjection). */
	@org.spongepowered.asm.mixin.injection.ModifyArg(method = "renderLevel", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"))
	private org.joml.Matrix4f kairo$levelProjection(org.joml.Matrix4f projection) {
		dev.mordo.kairo.render.LevelProjection.capture(projection);
		return projection;
	}

	@Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
	private void kairo$hideHandWhileZoomed(CallbackInfo ci) {
		if (ModuleManager.get(Zoom.class).shouldHideHand()) {
			ci.cancel();
		}
	}

	/** Screen effects (filters, glow, motion blur...) on the world, after vanilla's post effects, before the GUI. */
	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;applyPostEffects()V", shift = At.Shift.AFTER))
	private void kairo$screenFx(CallbackInfo ci) {
		dev.mordo.kairo.render.ScreenFx.render();
		dev.mordo.kairo.part.PartHooks.run(dev.mordo.kairo.part.PartHooks.SCREEN_PASS);
	}

	/** Parts drawing over the finished world, before the hand (Kairo Void: the sky, the cinematic kill). */
	@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;render3dHud(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/OptionsRenderState;Z)V"))
	private void kairo$levelPass(CallbackInfo ci) {
		if (dev.mordo.kairo.part.PartHooks.LEVEL_PASS.isEmpty()) {
			return;
		}
		var level = ((GameRenderer) (Object) this).gameRenderState().levelRenderState;
		for (var hook : dev.mordo.kairo.part.PartHooks.LEVEL_PASS) {
			hook.accept(level.cameraRenderState, level.skyRenderState);
		}
	}

	/** PvP mode option: no walking sway for the camera or the hand. */
	@Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
	private void kairo$noBobInPvp(CallbackInfo ci) {
		if (dev.mordo.kairo.core.PvpSettings.active(dev.mordo.kairo.core.PvpSettings.INSTANCE.noViewBobbing)) {
			ci.cancel();
		}
	}

	/** Explosion camera shake (the view only; the player's rotation doesn't change). */
	@Inject(method = "bobHurt", at = @At("TAIL"))
	private void kairo$shake(net.minecraft.client.renderer.state.level.CameraRenderState cameraState, com.mojang.blaze3d.vertex.PoseStack poseStack, CallbackInfo ci) {
		dev.mordo.kairo.render.WorldFx.shake(poseStack);
	}

	/** Scales vanilla's damage tilt (which the player's own "Damage Tilt" option already controls). */
	@ModifyExpressionValue(method = "bobHurt", at = @At(value = "FIELD",
		target = "Lnet/minecraft/client/renderer/state/OptionsRenderState;damageTiltStrength:D"))
	private double kairo$hurtTilt(double strength) {
		HurtEffects effects = ModuleManager.get(HurtEffects.class);
		return effects.isEnabled() ? strength * effects.hurtTilt.value() : strength;
	}
}
