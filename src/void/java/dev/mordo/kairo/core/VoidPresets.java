package dev.mordo.kairo.core;

import dev.mordo.kairo.core.VoidSettings.Atmosphere;
import dev.mordo.kairo.core.VoidSettings.CrystalStyle;
import dev.mordo.kairo.hud.HudStyle;
import dev.mordo.kairo.core.settings.ColorSetting;
import dev.mordo.kairo.hud.HudElement;

import java.util.List;

/**
 * Kairo Void presets: a whole look in one click (accent colour, atmosphere, HUD style, how round the HUD and buttons
 * are, crystal style). Everything a preset sets can still be changed afterwards.
 */
public final class VoidPresets {
	public record Preset(String name, String description, int accent, Atmosphere atmosphere, HudStyle hud, float radius,
						 CrystalStyle crystal) {
	}

	public static final List<Preset> ALL = List.of(
		new Preset("Void", "Violet glow, clear skies, softly rounded", 0xFFB07BFF, Atmosphere.NONE, HudStyle.GLOW, 4, CrystalStyle.PRISM),
		new Preset("Frostbite", "Ice blue neon in a white-out blizzard", 0xFF7FD8FF, Atmosphere.BLIZZARD, HudStyle.NEON, 6, CrystalStyle.HOLO),
		new Preset("Hellfire", "Burning orange under an ash-filled sky", 0xFFFF5A1F, Atmosphere.INFERNO, HudStyle.GLOW, 2, CrystalStyle.PLASMA),
		new Preset("Nebula", "Magenta light under an open galaxy", 0xFFE04CFF, Atmosphere.GALAXY, HudStyle.PULSE, 8, CrystalStyle.VOID),
		new Preset("Sakura", "Soft pink, round corners, falling petals", 0xFFFF8FC8, Atmosphere.SAKURA, HudStyle.GLOW, 8, CrystalStyle.PRISM),
		new Preset("Retrowave", "Hot pink neon, sharp corners, a striped sun", 0xFFFF2E97, Atmosphere.SYNTHWAVE, HudStyle.NEON, 0, CrystalStyle.HOLO),
		new Preset("Abyssal", "Deep-sea cyan with light rippling below", 0xFF22D3EE, Atmosphere.ABYSS, HudStyle.PULSE, 6, CrystalStyle.VOID),
		new Preset("Venom", "Acid green in a toxic haze", 0xFF84F23A, Atmosphere.TOXIC, HudStyle.NEON, 3, CrystalStyle.PLASMA),
		new Preset("Bloodline", "Crimson under a blood moon", 0xFFE11D48, Atmosphere.BLOOD_MOON, HudStyle.GLOW, 2, CrystalStyle.VOID),
		new Preset("Thunder", "Electric blue-white in a lightning storm", 0xFFB8C6FF, Atmosphere.STORM, HudStyle.PULSE, 4, CrystalStyle.PLASMA),
		new Preset("Clean", "Plain and calm: white accent, no atmosphere", 0xFFE6EEF6, Atmosphere.NONE, HudStyle.CLASSIC, 3, CrystalStyle.VANILLA));

	private VoidPresets() {
	}

	/**
	 * The whole look (the first start's "Pick a look"): the theme of the same name in Look (colour, HUD style, corners)
	 * and the mood (atmosphere, crystals).
	 */
	public static void apply(Preset p) {
		dev.mordo.kairo.gui.look.Themes.Theme theme = dev.mordo.kairo.gui.look.Themes.byId(themeId(p));
		if (theme == null || !dev.mordo.kairo.gui.look.Themes.use(theme)) {
			applyColours(p);
		}
		applyMood(p);
	}

	/** The mood half (Visuals → Presets → Moods): the atmosphere and crystal style, and the visuals on. */
	public static void applyMood(Preset p) {
		VoidSettings s = VoidSettings.INSTANCE;
		s.atmosphere.set(p.atmosphere());
		s.crystalStyle.set(p.crystal());
		s.master.set(true);
	}

	/** Whether your atmosphere and crystals are this mood's, with the visuals on. */
	public static boolean moodActive(Preset p) {
		VoidSettings s = VoidSettings.INSTANCE;
		return s.master.isOn() && s.atmosphere.get() == p.atmosphere() && s.crystalStyle.get() == p.crystal();
	}

	/** The mood's card line: its atmosphere and crystal style ("Blizzard · Holo"). */
	public static String moodLine(Preset p) {
		return p.atmosphere().label() + " · " + p.crystal().label();
	}

	/** The colour half without Look's theme (only if the theme is missing): what apply set before 0.5.0. */
	private static void applyColours(Preset p) {
		ColorSetting accent = ClientSettings.INSTANCE.accent;
		accent.setMode(ColorSetting.Mode.STATIC);
		accent.set(p.accent());
		ClientSettings.INSTANCE.accentOn.set(true);
		VoidSettings s = VoidSettings.INSTANCE;
		s.hudStyle.set(p.hud());
		ClientSettings.INSTANCE.buttonRadius.set((double) Math.min(10, p.radius() + 1));
		for (Module module : ModuleManager.modules()) {
			if (module instanceof HudElement hud) {
				hud.cornerRadius.set((double) p.radius());
			}
		}
	}

	/** The id of this preset's theme in Look ("void", "void-frostbite"...). */
	public static String themeId(Preset p) {
		return p == ALL.getFirst() ? "void" : "void-" + p.name().toLowerCase(java.util.Locale.ROOT);
	}

	/** What its theme sets on top of Kairo Void's defaults: the colour, the HUD style, the HUD's and buttons' corners. */
	public static java.util.Map<String, String> themeValues(Preset p) {
		java.util.Map<String, String> v = new java.util.LinkedHashMap<>();
		v.put("client:accent", new com.google.gson.JsonPrimitive(ColorSetting.toHex(p.accent(), true)).toString());
		v.put("void_visuals:hud_style", new com.google.gson.JsonPrimitive(p.hud().name()).toString());
		v.put(dev.mordo.kairo.gui.look.Themes.HUD_CORNERS, new com.google.gson.JsonPrimitive((double) p.radius()).toString());
		v.put("client:button_radius", new com.google.gson.JsonPrimitive((double) Math.min(10, p.radius() + 1)).toString());
		return v;
	}

	/** True when this whole look's colour, atmosphere and HUD style are what you have now (the first start's cards). */
	public static boolean active(Preset p) {
		ColorSetting accent = ClientSettings.INSTANCE.accent;
		return accent.mode() == ColorSetting.Mode.STATIC && (accent.getNormal() & 0xFFFFFF) == (p.accent() & 0xFFFFFF)
			&& VoidSettings.INSTANCE.atmosphere.get() == p.atmosphere() && VoidSettings.INSTANCE.hudStyle.get() == p.hud();
	}
}
