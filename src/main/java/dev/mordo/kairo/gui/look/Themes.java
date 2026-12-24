package dev.mordo.kairo.gui.look;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.api.Addons;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.core.SettingHolder;
import dev.mordo.kairo.core.settings.ColorSetting;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.gui.widgets.ThemePicker;
import dev.mordo.kairo.hud.HudElement;
import dev.mordo.kairo.hud.HudManager;
import dev.mordo.kairo.hud.SharedHudStyle;
import dev.mordo.kairo.part.PartHooks;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Look → Themes (0.5.0). A theme is a set of look values: the menu look and HUD look, the colour, the ring style, the
 * Menus page's look (panels, glass, corners, borders, buttons, font) and the HUD style. It never touches sizes, Reduce
 * motion, Fewer flashes, animation speed, the ring's layout, the corner buttons, menu sounds or the main menu.
 *
 * <p>Changing one of a theme's values afterwards makes it "edited". Those changes are kept per theme in
 * {@code theme_edits}, so switching away and back brings them back; Reset drops them.
 */
public final class Themes {
	/**
	 * One theme.
	 *
	 * @param id      saved in {@code look_theme}: "kairo", "void-frostbite", "addon:glass"...
	 * @param source  where it comes from: "Built in", "Themes addon"
	 * @param values  what it sets: key ("client:accent", "hud:corners") to the value as JSON
	 * @param picture the key of its real screenshot (built in), or null
	 * @param entry   for an addon's theme, its looks (it draws its own live scene until it ships a picture)
	 */
	public record Theme(String id, String name, String source, Map<String, String> values, @Nullable String picture,
						ThemePicker.@Nullable Entry entry) {
		/** Its colours, for the three dots on its card: the accent, its panels and its text. */
		public int[] dots() {
			int accent = colour(values.get("client:accent"), Themes.colourNow());
			return new int[]{accent | 0xFF000000, 0xFFFFFFFF, dev.mordo.kairo.render.Colors.lerp(accent | 0xFF000000, 0xFF000000, 0.55f)};
		}
	}

	/** The client settings every theme sets. */
	private static final List<String> CLIENT_KEYS = List.of("accent", "accent_on", "menu_look", "hud_look", "ring_style", "panel_style", "glass_tint",
		"blur_strength", "background_dim", "panel_radius", "panel_border", "panel_edge_light", "menu_fx", "button_radius", "button_pill",
		"button_outline", "button_glow", "button_color", "button_animations", "button_click", "menu_font");
	/** The HUD's corners (through the shared HUD style when it's on, else every HUD mod). */
	public static final String HUD_CORNERS = "hud:corners";

	private static @Nullable Snapshot undo;

	private Themes() {
	}

	/** Every key a theme sets, in this edition. */
	public static List<String> keys() {
		List<String> keys = new ArrayList<>();
		for (String k : CLIENT_KEYS) {
			keys.add("client:" + k);
		}
		keys.addAll(PartHooks.style.themeKeys());
		return keys;
	}

	// ---- the themes ----

	/** The built-in themes, then one per addon menu look and HUD look pair. */
	public static List<Theme> all() {
		List<Theme> all = new ArrayList<>(PartHooks.style.builtInThemes());
		for (ThemePicker.Entry entry : ThemePicker.entries()) {
			if (entry.id().equals(Addons.DEFAULT_LOOK)) {
				continue;
			}
			Map<String, String> values = defaults();
			// An addon look has no colour of its own: picking it keeps yours.
			values.remove("client:accent");
			values.remove("client:accent_on");
			values.put("client:menu_look", json(new JsonPrimitive(entry.menu() != null ? entry.id() : Addons.DEFAULT_LOOK)));
			values.put("client:hud_look", json(new JsonPrimitive(entry.hud() != null ? entry.id() : Addons.DEFAULT_LOOK)));
			all.add(new Theme("addon:" + entry.id(), entry.name(), Addons.sourceOf(entry.id()), values, null, entry));
		}
		return all;
	}

	/** A built-in theme: this edition's defaults with {@code changes} on top. */
	public static Theme builtIn(String id, String name, Map<String, String> changes, @Nullable String picture) {
		Map<String, String> values = defaults();
		values.putAll(changes);
		return new Theme(id, name, "Built in", values, picture, null);
	}

	/** Every key at its default (the colour as a plain colour). */
	public static Map<String, String> defaults() {
		Map<String, String> values = new LinkedHashMap<>();
		for (String key : keys()) {
			if (key.equals(HUD_CORNERS)) {
				values.put(key, json(new JsonPrimitive(0.0)));
				continue;
			}
			Setting<?> s = setting(key);
			if (s != null) {
				values.put(key, defaultJson(s));
			}
		}
		return values;
	}

	private static <T> String defaultJson(Setting<T> s) {
		if (s instanceof ColorSetting color) {
			return json(new JsonPrimitive(ColorSetting.toHex(color.getDefault(), true)));
		}
		return json(s.toJson(s.getDefault()));
	}

	public static @Nullable Theme byId(String id) {
		for (Theme t : all()) {
			if (t.id().equals(id)) {
				return t;
			}
		}
		return null;
	}

	/** The theme in use (worked out from your settings if it was never saved). */
	public static Theme current() {
		String id = ClientSettings.INSTANCE.lookTheme.get();
		Theme t = byId(id);
		if (t == null) {
			workOut();
			t = byId(ClientSettings.INSTANCE.lookTheme.get());
		}
		return t != null ? t : all().getFirst();
	}

	/** True when your settings differ from what {@code theme} sets. */
	public static boolean edited(Theme theme) {
		for (Map.Entry<String, String> e : theme.values().entrySet()) {
			String now = read(e.getKey());
			if (now != null && !same(e.getKey(), now, e.getValue())) {
				return true;
			}
		}
		return false;
	}

	/** "Frostbite", or "Frostbite (edited)". */
	public static String label(Theme theme) {
		return theme.id().equals(current().id()) && edited(theme) ? theme.name() + " (edited)" : theme.name();
	}

	/** Whether {@code theme} has changes kept from before (shown as edited even while another is in use). */
	public static boolean hasEdits(Theme theme) {
		return theme.id().equals(current().id()) ? edited(theme) : edits().has(theme.id());
	}

	// ---- using one ----

	/** Wears {@code theme} (with your earlier changes to it). Returns false if it was already in use. */
	public static boolean use(Theme theme) {
		Theme now = current();
		if (now.id().equals(theme.id())) {
			return false;
		}
		undo = Snapshot.take();
		keepEdits(now);
		apply(theme.values());
		JsonObject edits = edits();
		if (edits.get(theme.id()) instanceof JsonObject mine) {
			Map<String, String> changes = new LinkedHashMap<>();
			for (Map.Entry<String, JsonElement> e : mine.entrySet()) {
				changes.put(e.getKey(), e.getValue().getAsString());
			}
			apply(changes);
		}
		ClientSettings.INSTANCE.lookTheme.set(theme.id());
		return true;
	}

	/** Drops your changes to {@code theme}; if it's in use, its own values come back. */
	public static void reset(Theme theme) {
		JsonObject edits = edits();
		edits.remove(theme.id());
		saveEdits(edits);
		if (theme.id().equals(current().id())) {
			undo = Snapshot.take();
			apply(theme.values());
		}
	}

	/** Puts back what you had before the last pick or reset (the toast's Undo). */
	public static boolean undo() {
		if (undo == null) {
			return false;
		}
		Snapshot s = undo;
		undo = null;
		s.restore();
		return true;
	}

	/** Remembers how your settings differ from {@code theme}, so coming back to it brings that back. */
	private static void keepEdits(Theme theme) {
		JsonObject edits = edits();
		JsonObject mine = new JsonObject();
		for (Map.Entry<String, String> e : theme.values().entrySet()) {
			String now = read(e.getKey());
			if (now != null && !same(e.getKey(), now, e.getValue())) {
				mine.addProperty(e.getKey(), now);
			}
		}
		if (mine.isEmpty()) {
			edits.remove(theme.id());
		} else {
			edits.add(theme.id(), mine);
		}
		saveEdits(edits);
	}

	/**
	 * The first start of 0.5.0 (or a profile that never had a theme): the theme whose values match your settings, else
	 * the closest one, which then counts as edited. Nothing changes. A new player (nothing set up or changed
	 * yet) gets the default theme instead.
	 */
	public static void workOut() {
		List<Theme> themes = all();
		if (dev.mordo.kairo.core.config.ConfigManager.isNewPlayer() && !themes.isEmpty()) {
			// A new player starts on the edition's default theme (Kairo Void's Void has its glowing HUD), as it comes.
			Theme first = themes.getFirst();
			apply(first.values());
			ClientSettings.INSTANCE.lookTheme.set(first.id());
			return;
		}
		Theme best = null;
		int bestScore = -1;
		String menuLook = ClientSettings.INSTANCE.menuLook.get();
		for (Theme t : themes) {
			int score = 0;
			for (Map.Entry<String, String> e : t.values().entrySet()) {
				String now = read(e.getKey());
				if (now != null && same(e.getKey(), now, e.getValue())) {
					score++;
				}
			}
			// The look you wear matters most: Kairo's own look never becomes an addon's theme, nor the other way round.
			String wants = t.values().get("client:menu_look");
			if (wants != null && same("client:menu_look", json(new JsonPrimitive(menuLook)), wants)) {
				score += 1000;
			}
			if (score > bestScore) {
				best = t;
				bestScore = score;
			}
		}
		if (best != null) {
			ClientSettings.INSTANCE.lookTheme.set(best.id());
			Kairo.LOGGER.info("Look: your theme is {}{}", best.name(), edited(best) ? " (edited)" : "");
		}
	}

	// ---- reading and writing values ----

	private static @Nullable Setting<?> setting(String key) {
		int at = key.indexOf(':');
		if (at < 0) {
			return null;
		}
		String holderId = key.substring(0, at);
		String id = key.substring(at + 1);
		for (SettingHolder holder : ModuleManager.allHolders()) {
			if (holder.id().equals(holderId)) {
				return holder.setting(id);
			}
		}
		return null;
	}

	/** The value you have now, as JSON (null if this Kairo doesn't have it). */
	public static @Nullable String read(String key) {
		if (key.equals(HUD_CORNERS)) {
			return json(new JsonPrimitive(hudCorners()));
		}
		Setting<?> s = setting(key);
		return s == null ? null : json(s.normalJson());
	}

	private static double hudCorners() {
		SharedHudStyle shared = SharedHudStyle.get();
		if (shared != null && SharedHudStyle.on()) {
			return shared.cornerRadius.getNormal();
		}
		for (HudElement element : HudManager.elements()) {
			if (!element.designedApart()) {
				return element.cornerRadius.getNormal();
			}
		}
		return 0;
	}

	private static void apply(Map<String, String> values) {
		for (Map.Entry<String, String> e : values.entrySet()) {
			write(e.getKey(), e.getValue());
		}
	}

	private static void write(String key, String json) {
		try {
			JsonElement value = JsonParser.parseString(json);
			if (key.equals(HUD_CORNERS)) {
				double r = value.getAsDouble();
				SharedHudStyle shared = SharedHudStyle.get();
				if (shared != null && SharedHudStyle.on()) {
					shared.cornerRadius.set(r);
				} else {
					for (HudElement element : HudManager.elements()) {
						element.cornerRadius.set(r);
					}
				}
				return;
			}
			Setting<?> s = setting(key);
			if (s != null) {
				load(s, value);
			}
		} catch (RuntimeException e) {
			Kairo.LOGGER.debug("Theme value {} skipped: {}", key, e.getMessage());
		}
	}

	private static <T> void load(Setting<T> s, JsonElement json) {
		if (s instanceof ColorSetting color) {
			color.setMode(ColorSetting.Mode.STATIC);
		}
		s.set(s.fromJson(json));
	}

	private static boolean same(String key, String a, String b) {
		if (a.equals(b)) {
			return true;
		}
		try {
			JsonElement x = JsonParser.parseString(a);
			JsonElement y = JsonParser.parseString(b);
			if (x.isJsonPrimitive() && y.isJsonPrimitive() && x.getAsJsonPrimitive().isNumber() && y.getAsJsonPrimitive().isNumber()) {
				return Math.abs(x.getAsDouble() - y.getAsDouble()) < 1e-6;
			}
			if (key.equals("client:accent") || x.isJsonPrimitive() && y.isJsonPrimitive()) {
				return x.getAsString().equalsIgnoreCase(y.getAsString());
			}
		} catch (RuntimeException ignored) {
			// not JSON: compared as text above
		}
		return false;
	}

	private static String json(JsonElement e) {
		return e.toString();
	}

	private static JsonObject edits() {
		try {
			JsonElement e = JsonParser.parseString(ClientSettings.INSTANCE.themeEdits.get());
			return e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
		} catch (RuntimeException e) {
			return new JsonObject();
		}
	}

	private static void saveEdits(JsonObject edits) {
		ClientSettings.INSTANCE.themeEdits.set(edits.isEmpty() ? "" : edits.toString());
	}

	public static int colour(@Nullable String json, int fallback) {
		if (json == null) {
			return fallback;
		}
		try {
			Integer c = ColorSetting.parseHex(JsonParser.parseString(json).getAsString().split(";")[0]);
			return c != null ? c : fallback;
		} catch (RuntimeException e) {
			return fallback;
		}
	}

	static int colourNow() {
		return ClientSettings.INSTANCE.accent.getNormal();
	}

	/** Every theme value, the theme in use and the kept edits, as they were: for Undo. */
	private record Snapshot(Map<String, String> values, String theme, String edits) {
		static Snapshot take() {
			Map<String, String> values = new LinkedHashMap<>();
			for (String key : keys()) {
				String v = read(key);
				if (v != null) {
					values.put(key, v);
				}
			}
			return new Snapshot(values, ClientSettings.INSTANCE.lookTheme.get(), ClientSettings.INSTANCE.themeEdits.get());
		}

		void restore() {
			apply(values);
			ClientSettings.INSTANCE.lookTheme.set(theme);
			ClientSettings.INSTANCE.themeEdits.set(edits);
		}
	}
}
