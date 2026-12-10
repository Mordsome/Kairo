package dev.mordo.kairo.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.mods.ItemScale;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Item Scale: moves each hand's item, and scales it around its own centre right before it's drawn. The hand animations
 * (Animations part) and Void's weapon aura hook in after this, with their own mixins.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class FirstPersonItemMixin {
	/** Position offset, in view space, right after the hand's pose is pushed (so it moves with the swing). */
	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER, ordinal = 0))
	private void kairo$offset(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partialTicks, float pitch,
								InteractionHand hand, float attack, ItemStack stack, float inverseArmHeight, PoseStack poseStack,
								SubmitNodeCollector collector, int lightCoords, CallbackInfo ci) {
		ItemScale mod = ModuleManager.get(ItemScale.class);
		if (mod.isEnabled() && !stack.isEmpty()) {
			poseStack.translate(mod.sideways.floatValue() * ItemScale.side(hand), mod.height.floatValue(), -mod.depth.floatValue());
		}
	}

	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
	private void kairo$scale(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partialTicks, float pitch,
							   InteractionHand hand, float attack, ItemStack stack, float inverseArmHeight, PoseStack poseStack,
							   SubmitNodeCollector collector, int lightCoords, CallbackInfo ci) {
		ItemScale mod = ModuleManager.get(ItemScale.class);
		if (mod.isEnabled()) {
			float s = mod.scaleFor(hand);
			poseStack.scale(s, s, s);
		}
	}
}
