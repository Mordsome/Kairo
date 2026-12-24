package dev.mordo.kairo.animations.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.animations.HandAnimations;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.SwingAnimationType;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Our attack animations replace vanilla's whack swing, only in the plain holding branch (crossbows and bundles keep theirs). */
@Mixin(value = FirstPersonHandsAndItemsRenderer.class, priority = 900)
abstract class FirstPersonSwingMixin {
	/** The second applyItemSwingAnimation call: crossbow, anything else. It does stabs too, and those stay Minecraft's. */
	@WrapWithCondition(method = "submitArmWithItem", at = @At(value = "INVOKE", ordinal = 1,
		target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;applyItemSwingAnimation(Lnet/minecraft/world/InteractionHand;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/LivingEntity$SwingDescription;ILnet/minecraft/world/entity/HumanoidArm;)V"))
	private boolean kairo$swing(FirstPersonHandsAndItemsRenderer self, InteractionHand hand, float attack, PoseStack poseStack,
								LivingEntity.@Nullable SwingDescription swing, int invert, HumanoidArm arm) {
		return !HandAnimations.active() || swing == null || swing.animation().type() != SwingAnimationType.WHACK;
	}
}
