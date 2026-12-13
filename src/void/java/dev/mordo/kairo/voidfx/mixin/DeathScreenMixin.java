package dev.mordo.kairo.voidfx.mixin;

import dev.mordo.kairo.render.DeathFx;
import net.minecraft.client.gui.screens.DeathScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Kairo Void's death: the shatter when the death screen opens. */
@Mixin(DeathScreen.class)
abstract class DeathScreenMixin {
	@Shadow
	private int delayTicker;

	@Inject(method = "init", at = @At("TAIL"))
	private void kairo$died(CallbackInfo ci) {
		DeathFx.died();
	}
}
