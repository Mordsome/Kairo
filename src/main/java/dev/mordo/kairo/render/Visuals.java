package dev.mordo.kairo.render;

import dev.mordo.kairo.part.PartHooks;

/**
 * Kairo Void's master switch: one toggle (ring segment, key, Visuals page) that turns every visual off and on again
 * without touching the choices underneath, for when you just want plain Minecraft for a while.
 */
public final class Visuals {
	private Visuals() {
	}

	/** True when Void's visuals should draw (always false in the main Kairo jar). */
	public static boolean on() {
		return PartHooks.style.visualsOn();
	}

	/** Whether the shared in-game visuals (filters, hand animations, hit effects...) run: always in Kairo, unless switched off in Void. */
	public static boolean live() {
		return PartHooks.style.visualsLive();
	}

	public static void toggle() {
		PartHooks.style.toggleVisuals();
	}
}
