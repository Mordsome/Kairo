package dev.mordo.kairo.voidfx.mixin;

import dev.mordo.kairo.render.VoidFx;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Kairo Void: an energy slash when you swing at the air or at something (not when you start mining). */
@Mixin(Minecraft.class)
abstract class VoidAttackMixin {
	@Shadow
	private int missTime;

	@Inject(method = "startAttack", at = @At("HEAD"))
	private void kairo$slash(CallbackInfoReturnable<Boolean> cir) {
		if (missTime <= 0) {
			VoidFx.onAttackKey((Minecraft) (Object) this);
		}
	}
}
