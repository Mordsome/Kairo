package dev.mordo.kairo.gui.pictures;

import dev.mordo.kairo.core.VoidPresets;
import dev.mordo.kairo.core.VoidSettings;

import java.util.ArrayList;
import java.util.List;

/** Kairo Void's own pictures (only in its jar): presets, atmospheres, skies, crystals and the rows that change the world. */
public final class VoidPictures {
	/** Visuals rows shown as a real picture (with Hold to peek) because they change the whole picture. */
	public static final List<String> ROWS = List.of("light_particles", "ambient_lights", "explosions", "sky_wonders", "lens", "motion",
		"low_health", "nether_portal", "end_portal", "reactive_sky", "death_screen", "death_shatter");
	public static final List<String> SKIES = List.of("vanilla", "cosmic");
	/**
	 * Pictures the first start shows over the whole screen (the intro's atmosphere cuts, the setup's backdrops): these
	 * also come at 1920 x 1080, under full/, so they stay sharp.
	 */
	public static final List<String> FULL = List.of("atmosphere/blizzard", "atmosphere/inferno", "atmosphere/sakura",
		"atmosphere/synthwave", "atmosphere/blood_moon", "sky/vanilla", "sky/cosmic",
		"row/sky_wonders", "row/ambient_lights");

	private VoidPictures() {
	}

	public static String preset(VoidPresets.Preset p) {
		return Pictures.key("preset", p.name());
	}

	/** The full-size picture for a whole-screen use, or the small one if there is none. */
	public static String full(String key) {
		String big = "full/" + key;
		return Pictures.exists(big) ? big : key;
	}

	public static String row(String name) {
		return Pictures.key("row", name);
	}

	private static void styles(List<String> out, String kind, Enum<?>[] values) {
		for (Enum<?> value : values) {
			if (!value.name().equals("NONE")) {
				out.add(Pictures.key(kind, value));
			}
		}
	}

	/** A mood's card in Visuals → Presets (no HUD). */
	public static String mood(VoidPresets.Preset p) {
		return Pictures.key("mood", p.name());
	}

	/** An effect level's card in Visuals → Presets (no HUD, at night). */
	public static String level(VoidSettings.Quality q) {
		return Pictures.key("level", q);
	}

	public static List<String> required() {
		List<String> out = new ArrayList<>();
		VoidPresets.ALL.forEach(p -> out.add(preset(p)));
		VoidPresets.ALL.forEach(p -> out.add(mood(p)));
		VoidPresets.ALL.forEach(p -> out.add("theme/" + VoidPresets.themeId(p)));
		dev.mordo.kairo.core.VoidLevels.LEVELS.forEach(q -> out.add(level(q)));
		for (VoidSettings.Atmosphere a : VoidSettings.Atmosphere.values()) {
			out.add(Pictures.key("atmosphere", a));
		}
		for (VoidSettings.CrystalStyle c : VoidSettings.CrystalStyle.values()) {
			out.add(Pictures.key("crystal", c));
		}
		styles(out, "moon", VoidSettings.MoonStyle.values());
		styles(out, "cloud", VoidSettings.CloudStyle.values());
		styles(out, "xp", VoidSettings.XpStyle.values());
		styles(out, "trail", VoidSettings.TrailStyle.values());
		styles(out, "elytra", VoidSettings.ElytraTrail.values());
		styles(out, "companion", VoidSettings.CompanionStyle.values());
		SKIES.forEach(s -> out.add("sky/" + s));
		ROWS.forEach(r -> out.add("row/" + r));
		FULL.forEach(k -> out.add("full/" + k));
		return out;
	}
}
