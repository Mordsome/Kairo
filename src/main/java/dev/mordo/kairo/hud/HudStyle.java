package dev.mordo.kairo.hud;

import dev.mordo.kairo.core.settings.EnumSetting;

/** Kairo Void's HUD styles (Visuals → Interface). Plain Kairo always draws Classic. */
public enum HudStyle implements EnumSetting.Labeled {
	CLASSIC("Classic"),
	GLOW("Glow"),
	NEON("Neon"),
	PULSE("Pulse");

	private final String label;

	HudStyle(String label) {
		this.label = label;
	}

	@Override
	public String label() {
		return label;
	}
}
