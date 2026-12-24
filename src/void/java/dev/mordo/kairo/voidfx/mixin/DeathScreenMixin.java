package dev.mordo.kairo.voidfx.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.mordo.kairo.api.Pointer;
import dev.mordo.kairo.gui.DeathLook;
import dev.mordo.kairo.render.DeathFx;
import dev.mordo.kairo.port.Widgets;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Kairo Void's death: the shatter when the death screen opens, and the restyled screen. The message, the score and the
 * buttons stay Minecraft's (and where they were), so links in the message and other mods' buttons work as always.
 */
@Mixin(DeathScreen.class)
abstract class DeathScreenMixin extends Screen {
	@Shadow
	@Final
	private @Nullable Component causeOfDeath;
	@Shadow
	@Final
	private Component deathScore;
	@Shadow
	@Final
	private List<Button> exitButtons;
	@Unique
	private boolean kairo$opened;

	private DeathScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void kairo$died(CallbackInfo ci) {
		if (!kairo$opened) { // not again when the window changes size
			kairo$opened = true;
			DeathLook.open();
			DeathFx.died();
		}
	}

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void kairo$background(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
		if (DeathLook.on()) {
			DeathLook.background(g, width, height);
			ci.cancel();
		}
	}

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void kairo$look(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
		// A draft chat report puts a mark on the Title screen button: leave that one to Minecraft.
		if (!DeathLook.on() || minecraft.getReportingContext().hasDraftReport()) {
			return;
		}
		ci.cancel();
		DeathLook.title(g, width, getTitle().getString());
		ActiveTextCollector text = g.textRenderer(GuiGraphicsExtractor.HoveredTextEffects.TOOLTIP_AND_CURSOR);
		if (causeOfDeath != null) {
			text.accept(TextAlignment.CENTER, width / 2, 85, causeOfDeath);
		}
		text.accept(TextAlignment.CENTER, width / 2, 100, deathScore);
		DeathLook.buttons(g, exitButtons, Pointer.x(), Pointer.y());
		for (var child : children()) {
			// Anything another mod added keeps its own look.
			if (child instanceof net.minecraft.client.gui.components.Renderable extra && !(child instanceof Button b && exitButtons.contains(b))) {
				Widgets.draw(g, extra);
			}
		}
	}
}
