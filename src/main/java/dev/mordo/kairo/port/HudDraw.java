package dev.mordo.kairo.port;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Draws a layer of the HUD, the same on every Minecraft version (see {@link Hud}). */
@FunctionalInterface
public interface HudDraw {
	void draw(GuiGraphicsExtractor g, DeltaTracker delta);
}
