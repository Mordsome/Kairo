package dev.mordo.kairo.animations.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.animations.HeldOutline;
import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.render.Visuals;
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

/** Held item look: the outline. Applied after Item Scale (priority), so it lines up with the item. */
@Mixin(value = FirstPersonHandsAndItemsRenderer.class, priority = 1100)
abstract class HeldOutlineMixin {
	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
	private void kairo$outline(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partialTicks, float pitch,
							   InteractionHand hand, float attack, ItemStack stack, float inverseArmHeight, PoseStack poseStack,
							   SubmitNodeCollector collector, int lightCoords, CallbackInfo ci) {
		var shine = Visuals.live() ? GameVisuals.INSTANCE.heldShine.get() : GameVisuals.HeldShine.NONE;
		if (shine == GameVisuals.HeldShine.OUTLINE || shine == GameVisuals.HeldShine.BOTH) {
			HeldOutline.draw(poseStack, collector, hand == InteractionHand.MAIN_HAND ? state.mainHandRenderState : state.offHandRenderState);
		}
	}
}
