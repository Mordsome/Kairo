package dev.mordo.kairo.core.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.mordo.kairo.Kairo;

/**
 * Upgrades old profile JSON step by step using the "configVersion" field.
 * To change the format: bump {@link ConfigManager#CONFIG_VERSION} and add a case that turns version N-1 into N.
 * Every step only adds or copies values; nothing a player set is ever dropped.
 */
final class ConfigMigrator {
	private ConfigMigrator() {
	}

	static JsonObject migrate(JsonObject root, int from, int to) {
		if (from > to) {
			Kairo.LOGGER.warn("Profile was written by a newer version (config v{} > v{}); reading what we understand", from, to);
			return root;
		}
		int version = from;
		while (version < to) {
			switch (version) {
				// v0 = files written before the version field existed; same shape as v1.
				case 0 -> {
				}
				// v1 (0.1.0) -> v2 (0.2.0): keep the look a profile had.
				case 1 -> toV2(root);
				// v2 (0.2.0 - 0.4.x, early 0.5.0) -> v3 (0.5.0): Look, corner buttons, the font picker.
				case 2 -> toV3(root);
				default -> Kairo.LOGGER.warn("No migration step from config v{}", version);
			}
			version++;
		}
		root.addProperty("configVersion", to);
		return root;
	}

	/**
	 * 0.2.0 adds theme tints (on for new players) and splits "Panel edge light" off "Living menus". A 0.1.0 profile keeps
	 * exactly the look it had: tints start off (one switch in Visuals → Theme turns them on), and the panel light stays
	 * off if Living menus was off.
	 */
	private static void toV2(JsonObject root) {
		JsonObject client = settings(root, "client");
		if (client == null) {
			return;
		}
		setIfMissing(client, "tint_backgrounds", new JsonPrimitive(false));
		setIfMissing(client, "tint_text", new JsonPrimitive(false));
		JsonElement menuFx = client.get("menu_fx");
		if (menuFx != null && menuFx.isJsonPrimitive()) {
			setIfMissing(client, "panel_edge_light", menuFx);
		}
		Kairo.LOGGER.info("Profile upgraded to the 0.2.0 format (your look is unchanged)");
	}

	/**
	 * 0.5.0 adds Look and the ring screen's corner buttons. A ring still on the old default gets the new one (Look in
	 * Settings' place, Settings in the top left corner). A ring the player made stays exactly as it is: Look goes first
	 * in the top left corner and every section not on the ring goes to its default corner, so nothing is lost and
	 * Settings can always be reached. "Client fonts" off becomes the Minecraft font in the new font picker.
	 */
	private static void toV3(JsonObject root) {
		JsonObject client = settings(root, "client");
		if (client == null) {
			return;
		}
		JsonElement ring = client.get("ring_segments");
		String saved = ring != null && ring.isJsonPrimitive() ? ring.getAsString().replace(" ", "").toUpperCase(java.util.Locale.ROOT) : "";
		if (saved.isEmpty() || saved.equals(dev.mordo.kairo.gui.menu.RingSection.OLD_DEFAULT)) {
			client.remove("ring_segments");
			client.remove("ring_corners");
		} else {
			setIfMissing(client, "ring_corners", new JsonPrimitive(dev.mordo.kairo.gui.menu.RingCorners.forOwnRing(saved)));
		}
		// Visuals tells them once that the theme, glass, menus and the ring moved to Look.
		client.addProperty("look_notice_shown", false);
		JsonElement fonts = client.get("custom_fonts");
		if (fonts != null && fonts.isJsonPrimitive() && !fonts.getAsBoolean()) {
			setIfMissing(client, "menu_font", new JsonPrimitive("MINECRAFT"));
		}
		Kairo.LOGGER.info("Profile upgraded to the 0.5.0 format (Look and corner buttons; your ring and look are unchanged)");
	}

	/** holders.&lt;id&gt;.settings, or null if the profile doesn't have it. */
	private static JsonObject settings(JsonObject root, String holder) {
		if (!(root.get("holders") instanceof JsonObject holders) || !(holders.get(holder) instanceof JsonObject obj)) {
			return null;
		}
		return obj.get("settings") instanceof JsonObject s ? s : null;
	}

	private static void setIfMissing(JsonObject obj, String key, JsonElement value) {
		if (!obj.has(key)) {
			obj.add(key, value.deepCopy());
		}
	}
}
