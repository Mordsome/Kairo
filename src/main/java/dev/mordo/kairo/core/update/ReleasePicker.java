package dev.mordo.kairo.core.update;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Picks the release to offer from GitHub's list: the newest one with a jar for this edition <b>and</b> the Minecraft
 * version being played. Jar names are fixed (SPEC.md in KairoAddons, "Jar names"):
 *
 * <pre>
 * Minecraft 26.3   kairo-0.6.0.jar          kairo-void-0.6.0.jar          kairo-addon-music-2.6.0.jar
 * any newer one    kairo-mc26.4-0.6.0.jar   kairo-void-mc26.4-0.6.0.jar   kairo-addon-music-mc26.4-2.6.0.jar
 * </pre>
 *
 * Kairo 0.4.0's updater and Kairo Launcher 0.2.0 only know the first kind, so they never pick a jar for a newer
 * Minecraft. No Minecraft classes here, so the unit tests can run it on its own.
 */
public final class ReleasePicker {
	/** The Minecraft line whose jars have no Minecraft version in their name. */
	static final String PLAIN_LINE = "26.3";
	private static final Pattern JAR = Pattern.compile("kairo(-void)?(?:-mc(\\d+\\.\\d+))?-(\\d[0-9A-Za-z.+-]*)\\.jar");
	private static final Pattern PART = Pattern.compile("(kairo-addon-[a-z][a-z-]*?)(?:-mc(\\d+\\.\\d+))?-(\\d[0-9A-Za-z.+-]*)\\.jar");

	/** What a file name says: the mod ("kairo", "kairo-void", "kairo-addon-music"), the Minecraft line and the version. */
	public record Name(String what, String line, String version) {
	}

	/** What GitHub's list has for this player. */
	public record Pick(UpdateChecker.@Nullable Release update, @Nullable Elsewhere elsewhere) {
	}

	/** A newer Kairo that only exists for a newer Minecraft: shown as information, never offered as an update. */
	public record Elsewhere(String version, String line, String pageUrl) {
	}

	private ReleasePicker() {
	}

	/** "26.4.1" and "26.4" are both the 26.4 line. */
	public static String line(String minecraft) {
		Matcher m = Pattern.compile("^(\\d+\\.\\d+)").matcher(minecraft);
		return m.find() ? m.group(1) : minecraft;
	}

	/** Reads a Kairo or part jar's name; null if it's neither. */
	public static @Nullable Name name(String file) {
		Matcher m = PART.matcher(file);
		if (m.matches()) {
			return new Name(m.group(1), m.group(2) == null ? PLAIN_LINE : m.group(2), m.group(3));
		}
		m = JAR.matcher(file);
		if (m.matches()) {
			return new Name(m.group(1) == null ? "kairo" : "kairo-void", m.group(2) == null ? PLAIN_LINE : m.group(2), m.group(3));
		}
		return null;
	}

	/** The name of a Kairo jar. */
	public static String jarName(boolean voidEdition, String line, String version) {
		return (voidEdition ? "kairo-void-" : "kairo-") + (line.equals(PLAIN_LINE) ? "" : "mc" + line + "-") + version + ".jar";
	}

	/**
	 * Reads GitHub's release list. The update is the newest release above {@code current} with this edition's jar for
	 * {@code minecraft} and a SHA256SUMS.txt, all from this repository.
	 */
	public static Pick pick(String json, String current, boolean voidEdition, String minecraft) {
		String line = line(minecraft);
		UpdateChecker.Release best = null;
		Elsewhere elsewhere = null;
		for (JsonElement element : JsonParser.parseString(json).getAsJsonArray()) {
			JsonObject root = element.getAsJsonObject();
			if (flag(root, "draft") || flag(root, "prerelease")) {
				continue;
			}
			String tag = string(root, "tag_name");
			if (tag == null) {
				continue;
			}
			String version = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
			if (compare(version, current) <= 0) {
				continue;
			}
			String page = string(root, "html_url");
			if (page == null || !page.startsWith(UpdateChecker.RELEASE_PAGES)) {
				page = UpdateChecker.RELEASE_PAGES;
			}
			UpdateChecker.Release release = read(root, version, page, voidEdition, line);
			if (release != null) {
				if (best == null || compare(version, best.version()) > 0) {
					best = release;
				}
				continue;
			}
			String newer = newerLine(root, version, voidEdition, line);
			if (newer != null && (elsewhere == null || compare(version, elsewhere.version()) > 0)) {
				elsewhere = new Elsewhere(version, newer, page);
			}
		}
		if (elsewhere != null && best != null && compare(elsewhere.version(), best.version()) <= 0) {
			elsewhere = null;
		}
		return new Pick(best, elsewhere);
	}

	private static UpdateChecker.@Nullable Release read(JsonObject root, String version, String page, boolean voidEdition, String line) {
		String jarName = jarName(voidEdition, line, version);
		String jarUrl = null;
		long jarSize = -1;
		String sumsUrl = null;
		List<UpdateChecker.Asset> parts = new ArrayList<>();
		for (JsonElement element : assets(root)) {
			JsonObject asset = element.getAsJsonObject();
			String name = string(asset, "name");
			String url = string(asset, "browser_download_url");
			if (name == null || url == null || !url.startsWith(UpdateChecker.RELEASE_PAGES + "download/")) {
				continue;
			}
			long size = asset.has("size") ? asset.get("size").getAsLong() : -1;
			if (name.equals(jarName)) {
				jarUrl = url;
				jarSize = size;
			} else if (name.equals("SHA256SUMS.txt")) {
				sumsUrl = url;
			} else if (name(name) instanceof Name part && part.what().startsWith("kairo-addon-") && part.line().equals(line)) {
				parts.add(new UpdateChecker.Asset(name, url, size));
			}
		}
		if (jarUrl == null || sumsUrl == null) {
			return null;
		}
		String body = string(root, "body");
		return new UpdateChecker.Release(version, page, UpdateChecker.plainText(body == null ? "" : body), jarName, jarUrl, jarSize, sumsUrl, parts);
	}

	/** The newest Minecraft line above {@code line} this release has this edition's jar for. */
	private static @Nullable String newerLine(JsonObject root, String version, boolean voidEdition, String line) {
		String found = null;
		for (JsonElement element : assets(root)) {
			String file = string(element.getAsJsonObject(), "name");
			if (file != null && name(file) instanceof Name n && n.what().equals(voidEdition ? "kairo-void" : "kairo") && n.version().equals(version)
				&& compare(n.line(), found == null ? line : found) > 0) {
				found = n.line();
			}
		}
		return found;
	}

	/** Compares dotted versions number by number ("0.10.0" > "0.9.2"); anything after a - or + is ignored. */
	public static int compare(String a, String b) {
		int[] x = numbers(a);
		int[] y = numbers(b);
		for (int i = 0; i < Math.max(x.length, y.length); i++) {
			int xi = i < x.length ? x[i] : 0;
			int yi = i < y.length ? y[i] : 0;
			if (xi != yi) {
				return Integer.compare(xi, yi);
			}
		}
		return 0;
	}

	private static int[] numbers(String version) {
		String[] parts = version.trim().split("[-+ ]", 2)[0].split("\\.");
		int[] out = new int[parts.length];
		for (int i = 0; i < parts.length; i++) {
			String digits = parts[i].replaceAll("\\D", "");
			try {
				out[i] = digits.isEmpty() ? 0 : Integer.parseInt(digits);
			} catch (NumberFormatException e) {
				out[i] = 0;
			}
		}
		return out;
	}

	private static JsonArray assets(JsonObject root) {
		return root.has("assets") && root.get("assets").isJsonArray() ? root.getAsJsonArray("assets") : new JsonArray();
	}

	private static boolean flag(JsonObject obj, String key) {
		return obj.has(key) && obj.get(key).getAsBoolean();
	}

	private static @Nullable String string(JsonObject obj, String key) {
		JsonElement e = obj.get(key);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
	}
}
