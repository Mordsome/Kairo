package dev.mordo.kairo.voidfx.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.render.XpGlow;
import dev.mordo.kairo.render.XpMotionState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ExperienceOrbRenderer;
import net.minecraft.client.renderer.entity.state.ExperienceOrbRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** XP glow: draws experience orbs Kairo Void's way. */
@Mixin(ExperienceOrbRenderer.class)
abstract class XpOrbMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/ExperienceOrb;Lnet/minecraft/client/renderer/entity/state/ExperienceOrbRenderState;F)V",
		at = @At("TAIL"))
	private void kairo$motion(ExperienceOrb orb, ExperienceOrbRenderState state, float partial, CallbackInfo ci) {
		((XpMotionState) state).kairo$setMotion(new Vec3(orb.getX() - orb.xo, orb.getY() - orb.yo, orb.getZ() - orb.zo));
	}

	@Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ExperienceOrbRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
		at = @At("HEAD"), cancellable = true)
	private void kairo$glow(ExperienceOrbRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
		if (XpGlow.on()) {
			XpGlow.submit(state.icon, state.ageInTicks, ((XpMotionState) state).kairo$motion(), pose, collector, camera);
			ci.cancel();
		}
	}
}
