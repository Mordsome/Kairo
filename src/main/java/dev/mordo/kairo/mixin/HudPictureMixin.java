package dev.mordo.kairo.mixin;

import dev.mordo.kairo.gui.pictures.Pictures;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The picture test ({@link Pictures#hideHud}): no crosshair, hotbar, chat or effects, but your hand stays (F1 hides both). */
@Mixin(Hud.class)
abstract class HudPictureMixin {
	@Inject(method = {"extractCrosshair", "extractHotbarAndDecorations", "extractChat", "extractEffects"}, at = @At("HEAD"), cancellable = true)
	private void kairo$hideForPictures(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		if (Pictures.hideHud) {
			ci.cancel();
		}
	}
}
