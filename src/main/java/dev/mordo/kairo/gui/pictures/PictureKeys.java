package dev.mordo.kairo.gui.pictures;

import dev.mordo.kairo.core.GameVisuals;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every picture Kairo needs, by the source set whose jar carries it. The picture test shoots them all; the build fails
 * ({@link PictureCheck}) if one is missing. Kairo Void's own are in {@code VoidPictures}.
 */
public final class PictureKeys {
	/** Main menu styles in setup and Visuals (Custom needs its editor, so it has no picture). */
	public static final List<String> MENUS = List.of("classic", "dock", "orbit", "vanilla");
	/** The HUD presets in setup. */
	public static final List<String> HUDS = List.of("clean", "pvp", "everything", "nothing");
	/** Mods that change the whole world. */
	public static final List<String> WORLD = List.of("fullbright", "time_changer", "weather_changer");

	private PictureKeys() {
	}

	public static String menu(String id) {
		return "menu/" + id;
	}

	public static String hud(String id) {
		return "hud/" + id;
	}

	/** Source set name → keys. */
	public static Map<String, List<String>> required() {
		Map<String, List<String>> out = new LinkedHashMap<>();
		List<String> main = new ArrayList<>();
		all(main, "filter", GameVisuals.Filter.values());
		all(main, "jump", GameVisuals.JumpEffect.values());
		all(main, "explosion", GameVisuals.ExplosionStyle.values());
		all(main, "projectile", GameVisuals.ProjectileTrail.values());
		MENUS.forEach(m -> main.add(menu(m)));
		HUDS.forEach(h -> main.add(hud(h)));
		WORLD.forEach(w -> main.add("world/" + w));
		main.add("theme/kairo");
		out.put("main", main);
		List<String> animations = new ArrayList<>();
		all(animations, "swing", GameVisuals.SwingStyle.values());
		all(animations, "mining", GameVisuals.MiningStyle.values());
		all(animations, "inspect", GameVisuals.InspectStyle.values());
		all(animations, "shine", GameVisuals.HeldShine.values());
		all(animations, "glint", GameVisuals.GlintColor.values());
		out.put("animations", animations);
		List<String> combat = new ArrayList<>();
		all(combat, "hit", GameVisuals.HitBurst.values());
		all(combat, "kill", GameVisuals.KillEffect.values());
		out.put("combatEffects", combat);
		return out;
	}

	private static void all(List<String> out, String kind, Enum<?>[] values) {
		for (Enum<?> v : values) {
			out.add(Pictures.key(kind, v));
		}
	}
}
