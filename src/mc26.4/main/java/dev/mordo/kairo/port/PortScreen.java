package dev.mordo.kairo.port;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A screen that draws everything itself: Minecraft's own background (blur and gradient) is left out. */
public abstract class PortScreen extends Screen {
	protected PortScreen(Component title) {
		super(title);
	}

	/** Draws the whole screen, in GUI pixels. */
	protected abstract void drawScreen(GuiGraphicsExtractor g, float partialTick);

	/** Minecraft's title panorama. */
	protected final void drawPanorama(GuiGraphicsExtractor g, float partialTick) {
		extractPanorama(g);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
	}

	@Override
	public final void extractRenderState(GuiGraphicsExtractor g) {
		drawScreen(g, g.deltaTracker().getGameTimeDeltaTicks());
	}
}
