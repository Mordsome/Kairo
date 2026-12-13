package dev.mordo.kairo.render;

import dev.mordo.kairo.core.PvpMode;
import dev.mordo.kairo.core.VoidSettings;

/** How much of an effect to draw: the quality level, Fewer flashes, Reduce motion and PvP mode. */
public final class VoidComfort {
	private VoidComfort() {
	}

	/** Fewer flashes: soft fades instead. */
	public static boolean calm() {
		return WorldFx.calm();
	}

	/** Reduce motion: no warps, shakes or rolling waves. */
	public static boolean still() {
		return Animation.reduceMotion();
	}

	/** PvP mode, for effects that calm down or hide there (a menu preview always shows them in full). */
	public static boolean pvp() {
		return !Visuals.previewing && PvpMode.isActive();
	}

	/** Particle counts follow the quality level. */
	public static float amount() {
		return switch (VoidSettings.INSTANCE.quality.get()) {
			case LOW -> 0.5f;
			case MEDIUM -> 0.75f;
			case HIGH, CUSTOM -> 1f;
			case INSANE -> 1.35f;
		};
	}

	public static int count(int n) {
		return Math.max(1, Math.round(n * amount()));
	}
}
