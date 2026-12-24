package dev.mordo.kairo.port;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;

/** Minecraft's own widgets (buttons, sliders...). */
public final class Widgets {

	private Widgets() {
	}

	/** Under the mouse, or picked with the keyboard. */
	public static boolean highlighted(AbstractWidget widget) {
		return widget.isHighlighted();
	}

	/** Draws a widget as its screen would. */
	public static void draw(GuiGraphicsExtractor g, Renderable renderable) {
		renderable.extractRenderState(g);
	}

	public static boolean visible(AbstractWidget widget) {
		return widget.isVisible();
	}
}
