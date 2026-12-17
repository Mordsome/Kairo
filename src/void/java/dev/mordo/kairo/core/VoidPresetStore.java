package dev.mordo.kairo.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.settings.ColorSetting;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.core.settings.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.jspecify.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/**
 * Your own Kairo Void presets (Visuals → Presets → Yours): every Visuals setting as it was when you saved it, by
 * setting id, in config/kairo-void/presets.json with a picture each in config/kairo-void/presets. A file of its own,
 * so presets stay through updates and profile switches. Also the preset codes, Hold to try's safety file, and which
 * preset you used last.
 */
public final class VoidPresetStore {
	/** Preset codes start with this; look codes with TLOOK1-, so the two can't be mixed up. */
	public static final String PREFIX = "KPRESET1-";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final int PICTURE_W = 480;
	private static final int PICTURE_H = 270;

	/** One of yours. {@code picture}: a file in the presets folder, or empty for the live sky (made from the main menu). */
	public static final class Mine {
		public String name;
		public Map<String, JsonElement> values;
		public String picture;
		private @Nullable DynamicTexture texture;
		private boolean textureTried;

		Mine(String name, Map<String, JsonElement> values, String picture) {
			this.name = name;
			this.values = values;
			this.picture = picture;
		}

		/** How many visuals it has on (its switches that are on). */
		public int onCount(Collection<? extends Setting<Boolean>> switches) {
			int n = 0;
			for (Setting<Boolean> s : switches) {
				JsonElement v = values.get(key(s));
				if (v != null && v.isJsonPrimitive() && v.getAsJsonPrimitive().isBoolean() && v.getAsBoolean()) {
					n++;
				}
			}
			return n;
		}

		/** Its picture as a texture, or null (none yet, or a sky one). */
		public @Nullable DynamicTexture texture() {
			if (!textureTried && !picture.isEmpty()) {
				textureTried = true;
				Path file = pictures().resolve(picture);
				if (Files.isRegularFile(file)) {
					try (var in = Files.newInputStream(file)) {
						texture = new DynamicTexture(() -> "Kairo preset " + name, NativeImage.read(in));
					} catch (Exception e) {
						Kairo.LOGGER.warn("Couldn't read the picture of preset '{}'", name, e);
					}
				}
			}
			return texture;
		}

		void dropTexture() {
			if (texture != null) {
				texture.close();
				texture = null;
			}
			textureTried = false;
		}
	}

	private static final List<Mine> MINE = new ArrayList<>();
	private static boolean loaded;
	private static String lastKind = "";
	private static String lastName = "";
	private static @Nullable Mine waitingForPicture;
	private static boolean recovered;
	private static boolean warned;

	private VoidPresetStore() {
	}

	private static Path file() {
		return ClientInfo.configDir("presets.json");
	}

	private static Path pictures() {
		return ClientInfo.configDir("presets");
	}

	private static Path tryingFile() {
		return ClientInfo.configDir("presets-trying.json");
	}

	// ---- setting ids ----

	/** A setting's id with its holder ("void_visuals:aurora"), the way presets keep them. */
	public static String key(Setting<?> setting) {
		for (SettingHolder holder : ModuleManager.allHolders()) {
			if (holder.setting(setting.id()) == setting) {
				return holder.id() + ":" + setting.id();
			}
		}
		return setting.id();
	}

	private static @Nullable Setting<?> find(String key) {
		int at = key.indexOf(':');
		if (at < 0) {
			return null;
		}
		String holderId = key.substring(0, at);
		for (SettingHolder holder : ModuleManager.allHolders()) {
			if (holder.id().equals(holderId)) {
				return holder.setting(key.substring(at + 1));
			}
		}
		return null;
	}

	/** Every one of these settings as it is now. */
	public static Map<String, JsonElement> capture(Collection<? extends Setting<?>> settings) {
		Map<String, JsonElement> values = new LinkedHashMap<>();
		for (Setting<?> s : settings) {
			values.put(key(s), s.normalJson());
		}
		return values;
	}

	/** Sets every value it knows; unknown ids are skipped and numbers kept in range. */
	public static void apply(Map<String, JsonElement> values) {
		int unknown = 0;
		for (Map.Entry<String, JsonElement> e : values.entrySet()) {
			Setting<?> s = find(e.getKey());
			if (s != null) {
				setFrom(s, e.getValue());
			} else {
				unknown++;
			}
		}
		if (unknown > 0) {
			Kairo.LOGGER.info("Preset: {} of {} settings not known here, skipped", unknown, values.size());
		}
	}

	private static <T> void setFrom(Setting<T> s, JsonElement json) {
		try {
			if (s instanceof ColorSetting color) {
				color.setMode(ColorSetting.Mode.STATIC);
			}
			T value = s.fromJson(json);
			if (s instanceof SliderSetting slider && value instanceof Double d) {
				@SuppressWarnings("unchecked")
				T clamped = (T) Double.valueOf(Math.clamp(d, slider.min(), slider.max()));
				value = clamped;
			}
			s.set(value);
		} catch (RuntimeException e) {
			// A value this Kairo can't read (an older or newer one): left as it is.
			if (!warned) {
				warned = true;
				Kairo.LOGGER.info("Preset value for '{}' skipped: {}", s.id(), e.toString());
			}
		}
	}

	/** Whether your settings are exactly these values. */
	public static boolean matches(Map<String, JsonElement> values) {
		for (Map.Entry<String, JsonElement> e : values.entrySet()) {
			Setting<?> s = find(e.getKey());
			if (s != null && !same(s.normalJson(), e.getValue())) {
				return false;
			}
		}
		return true;
	}

	private static boolean same(JsonElement a, JsonElement b) {
		if (a.isJsonPrimitive() && b.isJsonPrimitive() && a.getAsJsonPrimitive().isNumber() && b.getAsJsonPrimitive().isNumber()) {
			return Math.abs(a.getAsDouble() - b.getAsDouble()) < 0.001;
		}
		return a.equals(b);
	}

	// ---- yours ----

	public static List<Mine> mine() {
		load();
		return MINE;
	}

	/** "My preset 1", or the next number not taken. */
	public static String nextName() {
		load();
		for (int i = 1; ; i++) {
			String name = "My preset " + i;
			if (MINE.stream().noneMatch(m -> m.name.equalsIgnoreCase(name))) {
				return name;
			}
		}
	}

	/** Saves a new preset of these settings as they are now, and takes its picture. */
	public static Mine add(String name, Collection<? extends Setting<?>> settings) {
		load();
		Mine m = new Mine(name, capture(settings), "");
		MINE.add(m);
		takePicture(m);
		save();
		return m;
	}

	public static Mine add(String name, Map<String, JsonElement> values) {
		load();
		Mine m = new Mine(name, new LinkedHashMap<>(values), "");
		MINE.add(m);
		save();
		return m;
	}

	public static void update(Mine m, Collection<? extends Setting<?>> settings) {
		m.values = capture(settings);
		save();
	}

	public static void rename(Mine m, String name) {
		String n = name.strip();
		if (!n.isEmpty()) {
			if (lastKind.equals("mine") && lastName.equals(m.name)) {
				lastName = n;
			}
			m.name = n;
			save();
		}
	}

	public static void delete(Mine m) {
		MINE.remove(m);
		m.dropTexture();
		if (!m.picture.isEmpty()) {
			try {
				Files.deleteIfExists(pictures().resolve(m.picture));
			} catch (Exception ignored) {
			}
		}
		save();
	}

	// ---- the picture ----

	/**
	 * Takes the preset's picture from your game without the menus and HUD: the next frame, right after the world is
	 * drawn. From the main menu (no world) it keeps no picture: the page shows the live sky for it.
	 */
	public static void takePicture(Mine m) {
		if (Minecraft.getInstance().level == null) {
			m.dropTexture();
			m.picture = "";
			return;
		}
		waitingForPicture = m;
	}

	/** Before the GUI each frame (after the world): takes a picture someone asked for. */
	public static void beforeGui() {
		Mine m = waitingForPicture;
		if (m == null) {
			return;
		}
		waitingForPicture = null;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			return;
		}
		try {
			net.minecraft.client.Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), image -> {
				try (image) {
					// The middle, at 16:9, shrunk.
					int w = image.getWidth();
					int h = image.getHeight();
					int cw = Math.min(w, h * 16 / 9);
					int ch = cw * 9 / 16;
					try (NativeImage small = new NativeImage(PICTURE_W, PICTURE_H, false)) {
						image.resizeSubRectTo((w - cw) / 2, (h - ch) / 2, cw, ch, small);
						Files.createDirectories(pictures());
						String name = "preset-" + Long.toString(System.currentTimeMillis(), 36) + ".png";
						small.writeToFile(pictures().resolve(name));
						String old = m.picture;
						m.dropTexture();
						m.picture = name;
						if (!old.isEmpty()) {
							Files.deleteIfExists(pictures().resolve(old));
						}
						save();
					}
				} catch (Exception e) {
					Kairo.LOGGER.warn("Couldn't take the picture of preset '{}'", m.name, e);
				}
			});
		} catch (RuntimeException e) {
			Kairo.LOGGER.warn("Couldn't take the picture of preset '{}'", m.name, e);
		}
	}

	// ---- codes ----

	/** A code for this preset: its name and values, packed. */
	public static String code(String name, Map<String, JsonElement> values) {
		JsonObject root = new JsonObject();
		root.addProperty("name", name);
		JsonObject v = new JsonObject();
		values.forEach(v::add);
		root.add("values", v);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (DeflaterOutputStream deflate = new DeflaterOutputStream(out, new Deflater(Deflater.BEST_COMPRESSION))) {
			deflate.write(root.toString().getBytes(StandardCharsets.UTF_8));
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
		return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
	}

	/** What a pasted text is. */
	public sealed interface Pasted {
	}

	public record Code(String name, Map<String, JsonElement> values) implements Pasted {
	}

	/** A look code: it goes in Look → Share look. */
	public record LookCode() implements Pasted {
	}

	public record NotACode() implements Pasted {
	}

	/** Reads a pasted text: a preset code (only Visuals ids are kept, the rest skipped), a look code, or neither. */
	public static Pasted parse(@Nullable String text, Collection<? extends Setting<?>> visuals) {
		if (text == null) {
			return new NotACode();
		}
		int at = text.indexOf(PREFIX);
		if (at < 0) {
			return text.contains("TLOOK1-") ? new LookCode() : new NotACode();
		}
		try {
			String packed = text.substring(at + PREFIX.length()).strip().split("\\s+")[0];
			byte[] raw = Base64.getUrlDecoder().decode(packed);
			if (raw.length > 64 * 1024) {
				return new NotACode();
			}
			byte[] json;
			try (InflaterInputStream in = new InflaterInputStream(new java.io.ByteArrayInputStream(raw))) {
				json = in.readNBytes(512 * 1024);
			}
			JsonObject root = JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
			java.util.Set<String> allowed = new java.util.HashSet<>();
			for (Setting<?> s : visuals) {
				allowed.add(key(s));
			}
			Map<String, JsonElement> values = new LinkedHashMap<>();
			if (root.has("values") && root.get("values").isJsonObject()) {
				for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("values").entrySet()) {
					if (allowed.contains(e.getKey())) {
						values.put(e.getKey(), e.getValue());
					}
				}
			}
			String name = root.has("name") && root.get("name").isJsonPrimitive() ? root.get("name").getAsString().strip() : "";
			if (name.isEmpty() || name.length() > 40) {
				name = nextName();
			}
			return values.isEmpty() ? new NotACode() : new Code(name, values);
		} catch (Exception e) {
			Kairo.LOGGER.info("Not a preset code: {}", e.getMessage());
			return new NotACode();
		}
	}

	// ---- which one you used last ----

	/** You used this preset ({@code kind}: level, mood or mine). */
	public static void used(String kind, String name) {
		load();
		lastKind = kind;
		lastName = name;
		save();
	}

	public static String lastKind() {
		load();
		return lastKind;
	}

	public static String lastName() {
		load();
		return lastName;
	}

	// ---- Hold to try ----

	/** Hold to try begins: your values are kept in a file too, so a game closed while holding puts them back next time. */
	public static void beginTrying(Map<String, JsonElement> yours) {
		try {
			Files.createDirectories(tryingFile().getParent());
			JsonObject v = new JsonObject();
			yours.forEach(v::add);
			Files.writeString(tryingFile(), GSON.toJson(v));
		} catch (Exception e) {
			Kairo.LOGGER.warn("Couldn't keep your visuals while trying a preset", e);
		}
	}

	/** Hold to try ends: your values back, the file gone. */
	public static void endTrying(Map<String, JsonElement> yours) {
		apply(yours);
		try {
			Files.deleteIfExists(tryingFile());
		} catch (Exception ignored) {
		}
	}

	/** Once, early: the game closed while you were trying a preset, so your values go back. */
	public static void recover() {
		if (recovered) {
			return;
		}
		recovered = true;
		Path file = tryingFile();
		if (!Files.isRegularFile(file)) {
			return;
		}
		try {
			JsonObject v = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			Map<String, JsonElement> values = new LinkedHashMap<>();
			v.entrySet().forEach(e -> values.put(e.getKey(), e.getValue()));
			apply(values);
			Kairo.LOGGER.info("Put your visuals back: the game closed while you were trying a preset");
		} catch (Exception e) {
			Kairo.LOGGER.warn("Couldn't put your visuals back after trying a preset", e);
		}
		try {
			Files.deleteIfExists(file);
		} catch (Exception ignored) {
		}
	}

	// ---- the file ----

	private static void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		Path file = file();
		if (!Files.isRegularFile(file)) {
			return;
		}
		try {
			JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			if (root.has("last") && root.get("last").isJsonObject()) {
				JsonObject last = root.getAsJsonObject("last");
				lastKind = last.has("kind") ? last.get("kind").getAsString() : "";
				lastName = last.has("name") ? last.get("name").getAsString() : "";
			}
			if (root.has("presets") && root.get("presets").isJsonArray()) {
				for (JsonElement e : root.getAsJsonArray("presets")) {
					JsonObject o = e.getAsJsonObject();
					Map<String, JsonElement> values = new LinkedHashMap<>();
					o.getAsJsonObject("values").entrySet().forEach(v -> values.put(v.getKey(), v.getValue()));
					String picture = o.has("picture") ? o.get("picture").getAsString() : "";
					// Only a plain file name in the presets folder.
					if (picture.contains("/") || picture.contains("\\") || picture.contains("..")) {
						picture = "";
					}
					MINE.add(new Mine(o.get("name").getAsString(), values, picture));
				}
			}
		} catch (Exception e) {
			Kairo.LOGGER.warn("Couldn't read your presets ({}); they're kept as they are", file.getFileName(), e);
		}
	}

	private static void save() {
		JsonObject root = new JsonObject();
		root.addProperty("version", 1);
		JsonObject last = new JsonObject();
		last.addProperty("kind", lastKind);
		last.addProperty("name", lastName);
		root.add("last", last);
		JsonArray list = new JsonArray();
		for (Mine m : MINE) {
			JsonObject o = new JsonObject();
			o.addProperty("name", m.name);
			o.addProperty("picture", m.picture);
			JsonObject v = new JsonObject();
			m.values.forEach(v::add);
			o.add("values", v);
			list.add(o);
		}
		root.add("presets", list);
		try {
			Path file = file();
			Files.createDirectories(file.getParent());
			Path tmp = file.resolveSibling("presets.json.tmp");
			Files.writeString(tmp, GSON.toJson(root));
			Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
		} catch (Exception e) {
			Kairo.LOGGER.warn("Couldn't save your presets", e);
		}
	}
}
