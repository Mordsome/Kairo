package dev.mordo.kairo.gui.pictures;

import dev.mordo.kairo.core.VoidPresets;
import dev.mordo.kairo.core.VoidSettings;

import java.util.ArrayList;
import java.util.List;

/** Kairo Void's own pictures (only in its jar): presets, atmospheres, skies, crystals and the rows that change the world. */
public final class VoidPictures {
	/** Visuals rows shown as a real picture (with Hold to peek) because they change the whole picture. */
	public static final List<String> ROWS = List.of("light_particles", "ambient_lights", "explosions", "sky_wonders", "lens", "motion",
		"low_health");
	public static final List<String> SKIES = List.of("vanilla", "cosmic");

	private VoidPictures() {
	}

	public static String preset(VoidPresets.Preset p) {
		return Pictures.key("preset", p.name());
	}

	public static String row(String name) {
		return Pictures.key("row", name);
	}

	public static List<String> required() {
		List<String> out = new ArrayList<>();
		VoidPresets.ALL.forEach(p -> out.add(preset(p)));
		for (VoidSettings.Atmosphere a : VoidSettings.Atmosphere.values()) {
			out.add(Pictures.key("atmosphere", a));
		}
		for (VoidSettings.CrystalStyle c : VoidSettings.CrystalStyle.values()) {
			out.add(Pictures.key("crystal", c));
		}
		SKIES.forEach(s -> out.add("sky/" + s));
		ROWS.forEach(r -> out.add("row/" + r));
		return out;
	}
}
