package dev.mordo.kairo.voidfx.mixin;

import dev.mordo.kairo.render.VoidFx;
import net.minecraft.client.player.ItemActivation;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Kairo Void: the totem pop blast (golden rays and a slow ripple). */
@Mixin(ItemActivation.class)
abstract class VoidTotemMixin {
	@Inject(method = "activate", at = @At("HEAD"))
	private void kairo$blast(ItemStack stack, RandomSource random, CallbackInfo ci) {
		if (stack.has(DataComponents.DEATH_PROTECTION)) {
			VoidFx.onTotemPop();
			dev.mordo.kairo.render.SkyReact.totem();
			dev.mordo.kairo.render.VoidActionFx.WORLD.companion.gold();
		}
	}
}
