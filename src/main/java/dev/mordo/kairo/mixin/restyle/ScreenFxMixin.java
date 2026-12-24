package dev.mordo.kairo.mixin.restyle;

import com.llamalad7.mixinextras.sugar.Local;
import dev.mordo.kairo.gui.ButtonFx;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drawn after everything else on every screen: button click effects that fly over the screen (sparks, shockwave,
 * confetti).
 */
@Mixin(Screen.class)
abstract class ScreenFxMixin {
	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
	private void kairo$clickOverlay(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor graphics) {
		ButtonFx.drawOverlay(graphics);
	}
}
