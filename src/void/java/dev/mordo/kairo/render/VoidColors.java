package dev.mordo.kairo.render;

import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.gui.Theme;

/** The colour choices of Void's effects (accent, rainbow, two-tone, your own). */
public final class VoidColors {
	private VoidColors() {
	}

	/** A colour for an effect: {@code t} is a position 0..1 along it (rainbow and two-tone use it). */
	public static int color(VoidSettings.FxColor mode, float t, float time) {
		int accent = Theme.accent() | 0xFF000000;
		return switch (mode) {
			case ACCENT -> accent;
			case RAINBOW -> Colors.hsv((t + time * 0.08f) % 1f, 0.7f, 1f);
			case DUO -> Colors.lerp(accent, 0xFFFFFFFF, 0.5f + 0.5f * (float) Math.sin(t * Math.PI * 2 + time * 1.5));
			case CUSTOM -> VoidSettings.INSTANCE.fxCustomColor.argb() | 0xFF000000;
		};
	}
}
