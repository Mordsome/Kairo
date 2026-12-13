package dev.mordo.kairo.voidfx.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.render.BowCharge;
import dev.mordo.kairo.render.ShieldFlare;
import dev.mordo.kairo.render.WeaponAura;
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

/** Kairo Void: the weapon aura, the shield flare and the bow charge, in the same space as the held item (after Item Scale and the held outline). */
@Mixin(value = FirstPersonHandsAndItemsRenderer.class, priority = 1200)
abstract class VoidHeldMixin {
	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
	private void kairo$aura(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partialTicks, float pitch,
							InteractionHand hand, float attack, ItemStack stack, float inverseArmHeight, PoseStack poseStack,
							SubmitNodeCollector collector, int lightCoords, CallbackInfo ci) {
		var item = hand == InteractionHand.MAIN_HAND ? state.mainHandRenderState : state.offHandRenderState;
		if (hand == InteractionHand.MAIN_HAND && WeaponAura.wanted(stack)) {
			WeaponAura.draw(poseStack, collector, item);
		}
		if (stack.getItem() instanceof net.minecraft.world.item.ShieldItem && ShieldFlare.wanted()) {
			var you = net.minecraft.client.Minecraft.getInstance().player;
			ShieldFlare.draw(poseStack, collector, item, ShieldFlare.YOURS, you != null && you.isUsingItem() && you.getUsedItemHand() == hand);
		}
		if (BowCharge.wanted(stack)) {
			BowCharge.draw(poseStack, collector, item, stack, hand, partialTicks);
		}
	}
}
