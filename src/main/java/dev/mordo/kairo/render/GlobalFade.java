package dev.mordo.kairo.render;

/**
 * A fade over everything Kairo draws with its shapes and fonts (1 = as drawn). The first-start intro sets it round
 * the HUD so the HUD can settle at a part of its strength; always set it back in a finally.
 */
public final class GlobalFade {
	public static float value = 1;

	private GlobalFade() {
	}

	public static int apply(int argb) {
		return value >= 1 ? argb : Colors.multiplyAlpha(argb, value);
	}
}
