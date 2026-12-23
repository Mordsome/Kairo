package dev.mordo.kairo.core.update;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import org.jspecify.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Looks inside a downloaded jar before it may replace anything: is it the right mod, the version it was offered as,
 * and will it start with the Minecraft, Java, Fabric and Sodium that are here? Each answer is null (fine) or a
 * sentence for the player.
 */
public final class JarCheck {
	private static final Map<String, String> NAMES = Map.of("minecraft", "Minecraft", "java", "Java", "fabricloader", "Fabric Loader",
		"fabric-api", "Fabric API", "sodium", "Sodium");

	private JarCheck() {
	}

	/** Checks a Kairo jar. {@code installed}: the version of a mod here (minecraft, java, sodium...), or null. */
	public static @Nullable String kairo(Path jar, boolean voidEdition, String version, Function<String, @Nullable String> installed) {
		try (ZipFile zip = new ZipFile(jar.toFile())) {
			JsonObject mod = json(zip);
			if (mod == null || !"kairo".equals(string(mod, "id"))) {
				return "The download isn't a Kairo jar, so it wasn't used";
			}
			String marker = text(zip, "kairo-edition.txt");
			if ((marker != null && marker.trim().equalsIgnoreCase("void")) != voidEdition) {
				return "The download is the other edition of Kairo, so it wasn't used";
			}
			return fits(mod, "Kairo " + version, version, installed);
		} catch (Exception e) {
			return "The download is damaged, so it wasn't used";
		}
	}

	/** Checks a part addon's jar: the same, and that it was made for exactly this Kairo. */
	public static @Nullable String part(Path jar, String id, String version, String kairoVersion, Function<String, @Nullable String> installed) {
		try (ZipFile zip = new ZipFile(jar.toFile())) {
			JsonObject mod = json(zip);
			if (mod == null || !id.equals(string(mod, "id"))) {
				return "One of the addons in the download isn't the right one, so nothing was changed";
			}
			String name = string(mod, "name") == null ? id : string(mod, "name");
			JsonObject custom = mod.has("custom") ? mod.getAsJsonObject("custom") : new JsonObject();
			if (!custom.has("kairo:part") || !kairoVersion.equals(string(custom.getAsJsonObject("kairo:part"), "kairo"))) {
				return name + " in the download isn't made for Kairo " + kairoVersion + ", so nothing was changed";
			}
			// Its "kairo" range is about the Kairo being installed, not the one running now.
			return fits(mod, name, version, dep -> dep.equals("kairo") ? kairoVersion : installed.apply(dep));
		} catch (Exception e) {
			return "The download is damaged, so it wasn't used";
		}
	}

	private static @Nullable String fits(JsonObject mod, String name, String version, Function<String, @Nullable String> installed) throws Exception {
		String inside = string(mod, "version");
		if (inside == null || !inside.split("\\+")[0].equals(version.split("\\+")[0])) {
			return "The download isn't the version it says it is, so it wasn't used";
		}
		JsonObject depends = mod.has("depends") ? mod.getAsJsonObject("depends") : new JsonObject();
		if (!depends.has("minecraft")) {
			return "The download doesn't say which Minecraft it's for, so it wasn't used";
		}
		for (Map.Entry<String, JsonElement> need : depends.entrySet()) {
			String what = NAMES.getOrDefault(need.getKey(), need.getKey());
			String have = installed.apply(need.getKey());
			if (have == null) {
				return name + " needs " + what + ", which isn't installed, so your version was kept";
			}
			if (!matches(have, need.getValue())) {
				return need.getKey().equals("minecraft") ? name + " isn't for Minecraft " + have + ", so your version was kept"
					: name + " needs a different " + what + " than you have (" + have + "), so your version was kept";
			}
		}
		return null;
	}

	/** Fabric's own reading of a range: one string, or a list where any may match. */
	private static boolean matches(String version, JsonElement range) throws Exception {
		JsonArray any = new JsonArray();
		if (range.isJsonArray()) {
			any = range.getAsJsonArray();
		} else {
			any.add(range);
		}
		Version have = Version.parse(version);
		for (JsonElement one : any) {
			if (VersionPredicate.parse(one.getAsString()).test(have)) {
				return true;
			}
		}
		return false;
	}

	private static @Nullable JsonObject json(ZipFile zip) throws Exception {
		String text = text(zip, "fabric.mod.json");
		return text == null ? null : JsonParser.parseString(text).getAsJsonObject();
	}

	private static @Nullable String text(ZipFile zip, String name) throws Exception {
		ZipEntry entry = zip.getEntry(name);
		if (entry == null) {
			return null;
		}
		try (var in = zip.getInputStream(entry)) {
			return new String(in.readNBytes(1 << 20), StandardCharsets.UTF_8);
		}
	}

	private static @Nullable String string(JsonObject obj, String key) {
		JsonElement e = obj.get(key);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
	}
}
