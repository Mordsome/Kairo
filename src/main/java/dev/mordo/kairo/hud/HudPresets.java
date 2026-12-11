package dev.mordo.kairo.hud;

import java.util.List;
import java.util.Set;

/** The HUD presets of setup: which HUD elements are on. */
public final class HudPresets {
	public record Preset(String id, String name, String line, Set<String> on) {
	}

	/** {@code on} = null: every element (the compass too). */
	public static final List<Preset> ALL = List.of(
		new Preset("clean", "Clean", "FPS and ping in a corner", Set.of("fps", "ping")),
		new Preset("pvp", "PvP", "Keystrokes, CPS, armour, ping and FPS", Set.of("keystrokes", "cps", "armor_status", "ping", "fps")),
		new Preset("everything", "Everything", "Every HUD element, ready to arrange", null),
		new Preset("nothing", "Nothing", "A clear screen; add things later", Set.of()));

	private HudPresets() {
	}

	public static void apply(Preset preset) {
		for (HudElement element : HudManager.elements()) {
			element.enabled.set(preset.on() == null || preset.on().contains(element.id()));
		}
	}

	/** The preset the HUD matches now, or null. */
	public static Preset current() {
		for (Preset preset : ALL) {
			boolean match = true;
			for (HudElement element : HudManager.elements()) {
				boolean want = preset.on() == null || preset.on().contains(element.id());
				if (element.enabled.isOn() != want) {
					match = false;
					break;
				}
			}
			if (match) {
				return preset;
			}
		}
		return null;
	}
}
