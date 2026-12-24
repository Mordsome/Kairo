package dev.mordo.kairo.animations.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.animations.HandAnimations;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Our attack animations replace vanilla's whack swing, only in the plain holding branch (crossbows and bundles keep theirs). */
@Mixin(value = FirstPersonHandsAndItemsRenderer.class, priority = 900)
abstract class FirstPersonSwingMixin {
	/** The third swingArm call: crossbow, bundle, whack. */
	@WrapWithCondition(method = "submitArmWithItem", at = @At(value = "INVOKE", ordinal = 2,
		target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;swingArm(FLcom/mojang/blaze3d/vertex/PoseStack;ILnet/minecraft/world/entity/HumanoidArm;)V"))
	private boolean kairo$swing(FirstPersonHandsAndItemsRenderer self, float animation, PoseStack poseStack, int invert, HumanoidArm arm) {
		return !HandAnimations.active();
	}
}
