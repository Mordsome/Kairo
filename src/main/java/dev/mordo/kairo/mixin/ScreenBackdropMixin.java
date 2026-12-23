package dev.mordo.kairo.mixin;

import dev.mordo.kairo.render.background.MenuBackdrop;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An addon's background behind Minecraft's menus while you are in a world (the pause menu, options, inventories). */
@Mixin(Screen.class)
abstract class ScreenBackdropMixin {
	@Inject(method = "extractBlurredBackground", at = @At("HEAD"), cancellable = true)
	private void kairo$backdropNotBlur(GuiGraphicsExtractor g, CallbackInfo ci) {
		String id = MenuBackdrop.inWorld((Screen) (Object) this);
		if (id != null) {
			MenuBackdrop.whole(g, id, 1);
			ci.cancel();
		}
	}

	@Inject(method = "extractTransparentBackground", at = @At("HEAD"))
	private void kairo$backdropUnder(GuiGraphicsExtractor g, CallbackInfo ci) {
		String id = MenuBackdrop.inWorld((Screen) (Object) this);
		if (id != null) {
			MenuBackdrop.whole(g, id, 1);
		}
	}
}
