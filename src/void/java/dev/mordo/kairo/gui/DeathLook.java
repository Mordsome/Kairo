package dev.mordo.kairo.gui;

import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.VoidColors;
import dev.mordo.kairo.render.VoidComfort;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;

import java.util.List;

/**
 * The death screen in Kairo Void's style. Only how it looks: the words, the buttons and what they do, and the second
 * Minecraft makes you wait, are Minecraft's own.
 */
public final class DeathLook {
	private static long opened;

	private DeathLook() {
	}

	public static boolean on() {
		return dev.mordo.kairo.render.Visuals.on() && VoidSettings.INSTANCE.deathScreen.isOn();
	}

	public static void open() {
		opened = System.nanoTime();
	}

	/** The death shatter covers the screen at first: what's under it is simply there when the shards fall. */
	private static float shown(float from, float length) {
		float age = (System.nanoTime() - opened) / 1e9f;
		if (VoidComfort.still()) {
			return 1;
		}
		float k = Math.clamp((age - from) / length, 0, 1);
		return 1 - (1 - k) * (1 - k) * (1 - k);
	}

	private static int color() {
		return VoidColors.color(VoidSettings.INSTANCE.deathColor.get(), 0.3f, (System.nanoTime() / 1_000_000L % 3_600_000L) / 1000f);
	}

	/** A light colour takes dark words. */
	private static boolean light(int c) {
		return ((c >> 16) & 0xFF) * 0.299 + ((c >> 8) & 0xFF) * 0.587 + (c & 0xFF) * 0.114 > 150;
	}

	public static void background(GuiGraphicsExtractor g, int width, int height) {
		int col = color();
		float a = shown(0, 0.4f);
		Shapes.gradientRect(g, 0, 0, width, height, 0, Colors.argb(0.66f * a, 0x08080B), Colors.argb(0.86f * a, 0x050507));
		// Your colour rising from below, and a line of light under the words.
		Shapes.gradientRect(g, 0, height * 0.55f, width, height * 0.45f, 0, Colors.withAlpha(col, 0), Colors.withAlpha(col, 0.2f * a));
		float w = Math.min(220, width * 0.6f) * shown(0.1f, 0.6f);
		float y = 72;
		Shapes.gradientRectH(g, width / 2f - w / 2, y, w / 2, 1, 0, Colors.withAlpha(col, 0), Colors.withAlpha(col, 0.95f));
		Shapes.gradientRectH(g, width / 2f, y, w / 2, 1, 0, Colors.withAlpha(col, 0.95f), Colors.withAlpha(col, 0));
	}

	public static void title(GuiGraphicsExtractor g, int width, String title) {
		float a = shown(0.05f, 0.5f);
		float size = 30;
		float wide = Fonts.width(Typeface.OUTFIT_BOLD, title, size, 2);
		if (wide > width - 24) {
			size *= (width - 24) / wide;
		}
		int col = color();
		Fonts.draw(g, Typeface.OUTFIT_BOLD, title, width / 2f, 50, size, Colors.withAlpha(Colors.lerp(col, 0xFFFFFFFF, 0.82f), a), Fonts.Align.CENTER, 2, false);
	}

	/** Minecraft's own buttons, drawn our way: grey until they can be pressed. */
	public static void buttons(GuiGraphicsExtractor g, List<Button> buttons, float mouseX, float mouseY) {
		int col = color();
		float a = shown(0.15f, 0.5f);
		for (int i = 0; i < buttons.size(); i++) {
			Button b = buttons.get(i);
			if (!dev.mordo.kairo.port.Widgets.visible(b)) {
				continue;
			}
			boolean lit = b.active && (b.isMouseOver(mouseX, mouseY) || b.isFocused());
			boolean main = i == 0;
			float x = b.getX();
			float y = b.getY();
			float w = b.getWidth();
			float h = b.getHeight();
			int fill = !b.active ? Colors.argb(0.05f * a, 0xFFFFFF) : main ? Colors.withAlpha(col, (lit ? 0.95f : 0.8f) * a)
				: Colors.argb((lit ? 0.16f : 0.08f) * a, 0xFFFFFF);
			int stroke = !b.active ? Colors.argb(0.1f * a, 0xFFFFFF) : lit ? Colors.withAlpha(Colors.lerp(col, 0xFFFFFFFF, 0.4f), a) : Colors.argb(0.18f * a, 0xFFFFFF);
			Shapes.rect(g, x, y, w, h, h / 2, fill, stroke, 1);
			int ink = !b.active ? Colors.argb(0.4f * a, 0xF4F8FB) : main && light(col) ? Colors.withAlpha(0xFF0C1018, a)
				: Colors.argb(a, 0xF4F8FB);
			Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, b.getMessage().getString(), x + w / 2, y + h / 2, 9.5f, ink, Fonts.Align.CENTER, 0, false);
		}
	}
}
