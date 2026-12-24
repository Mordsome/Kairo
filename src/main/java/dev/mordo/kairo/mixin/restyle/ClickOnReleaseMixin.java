package dev.mordo.kairo.mixin.restyle;

import dev.mordo.kairo.port.Widgets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While the menu look asks for clicks on release (MenuLook.clickOnRelease) and Kairo restyles Minecraft's menus:
 * Minecraft's buttons (plain, checkbox, cycle and image buttons) are only held when the left button goes down, and act
 * when it is let go over them, with the same sound and action as a click. Let go anywhere else: nothing. Sliders and
 * text fields aren't buttons, so they keep acting on press.
 */
@Mixin(AbstractWidget.class)
abstract class ClickOnReleaseMixin {
	/** The button held down right now, waiting for the release. */
	@Unique
	private static AbstractWidget kairo$armed;

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void kairo$armOnPress(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		AbstractWidget self = (AbstractWidget) (Object) this;
		kairo$armed = null;
		if (!(self instanceof AbstractButton) || event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT
			|| !dev.mordo.kairo.gui.VanillaStyle.enabled() || !dev.mordo.kairo.api.Addons.clickOnRelease()) {
			return;
		}
		if (self.active && Widgets.visible(self) && self.isMouseOver(event.x(), event.y())) {
			kairo$armed = self;
			cir.setReturnValue(true); // taken (the screen focuses it and sends it the release), but not clicked yet
		}
	}

	@Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
	private void kairo$clickOnRelease(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
		AbstractWidget self = (AbstractWidget) (Object) this;
		if (kairo$armed != self || event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
			return;
		}
		kairo$armed = null;
		if (self.active && Widgets.visible(self) && self.isMouseOver(event.x(), event.y())) {
			self.playDownSound(Minecraft.getInstance().getSoundManager());
			self.onClick(event, false);
		}
		cir.setReturnValue(true);
	}
}
