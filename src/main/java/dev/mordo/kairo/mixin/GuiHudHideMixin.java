package dev.mordo.kairo.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.mordo.kairo.core.Edition;
import dev.mordo.kairo.gui.menu.MenuScreen;
import dev.mordo.kairo.gui.preview.Peek;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Kairo Void: no HUD behind the ring and Kairo's pages (the flat grey backdrop would show it through as clutter).
 * It comes back while you Peek, so screen effects show as in game.
 */
@Mixin(Gui.class)
abstract class GuiHudHideMixin {
	@WrapWithCondition(method = "extractRenderState", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/Hud;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
	private boolean kairo$hideBehindMenu(Hud hud, GuiGraphicsExtractor graphics, DeltaTracker delta) {
		return !(Edition.isVoid() && Minecraft.getInstance().gui.screen() instanceof MenuScreen && Peek.menuAlpha() > 0.5f);
	}
}
