package dev.mordo.kairo.core.update;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.OutputStream;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The updater without a game: which release it picks, what it accepts, and the swap. */
class UpdateTest {
	private static final List<String> NEW_NAMES = List.of("kairo-mc26.4-0.6.0.jar", "kairo-void-mc26.4-0.6.0.jar",
		"kairo-addon-animations-mc26.4-2.6.0.jar", "kairo-addon-combat-effects-mc26.4-2.6.0.jar", "kairo-addon-music-mc26.4-2.6.0.jar");

	private static String release(String version, String... files) {
		List<String> assets = new ArrayList<>();
		for (String f : files) {
			assets.add("{\"name\":\"" + f + "\",\"size\":5,\"browser_download_url\":\"https://github.com/Mordsome/Kairo/releases/download/v" + version + "/" + f + "\"}");
		}
		return "{\"tag_name\":\"v" + version + "\",\"draft\":false,\"prerelease\":false,\"html_url\":\"https://github.com/Mordsome/Kairo/releases/tag/v"
			+ version + "\",\"body\":\"# Notes\",\"assets\":[" + String.join(",", assets) + "]}";
	}

	private static final String V050 = release("0.5.0", "kairo-0.5.0.jar", "kairo-void-0.5.0.jar", "kairo-addon-music-2.5.0.jar", "SHA256SUMS.txt");
	/** Both Minecraft versions in one release. */
	private static final String V060 = release("0.6.0", "kairo-0.6.0.jar", "kairo-void-0.6.0.jar", "kairo-mc26.4-0.6.0.jar", "kairo-void-mc26.4-0.6.0.jar",
		"kairo-addon-music-2.6.0.jar", "kairo-addon-music-mc26.4-2.6.0.jar", "SHA256SUMS.txt");
	/** Only for the newer Minecraft. */
	private static final String V070 = release("0.7.0", "kairo-mc26.4-0.7.0.jar", "kairo-void-mc26.4-0.7.0.jar", "SHA256SUMS.txt");

	private static String list(String... releases) {
		return "[" + String.join(",", releases) + "]";
	}

	@Test
	void picksTheJarForThisEditionAndMinecraft() {
		String json = list(V060, V050);
		assertEquals("kairo-0.6.0.jar", ReleasePicker.pick(json, "0.5.0", false, "26.3").update().jarName());
		assertEquals("kairo-void-0.6.0.jar", ReleasePicker.pick(json, "0.5.0", true, "26.3.1").update().jarName());
		var newer = ReleasePicker.pick(json, "0.5.0", false, "26.4.1").update();
		assertEquals("kairo-mc26.4-0.6.0.jar", newer.jarName());
		assertEquals(List.of("kairo-addon-music-mc26.4-2.6.0.jar"), newer.parts().stream().map(UpdateChecker.Asset::name).toList());
		var older = ReleasePicker.pick(json, "0.5.0", false, "26.3").update();
		assertEquals(List.of("kairo-addon-music-2.6.0.jar"), older.parts().stream().map(UpdateChecker.Asset::name).toList());
	}

	@Test
	void aNewerKairoForANewerMinecraftIsOnlyInformation() {
		var both = ReleasePicker.pick(list(V070, V060, V050), "0.5.0", false, "26.3");
		assertEquals("0.6.0", both.update().version());
		assertEquals("0.7.0", both.elsewhere().version());
		assertEquals("26.4", both.elsewhere().line());
		var none = ReleasePicker.pick(list(V070, V060, V050), "0.6.0", true, "26.3");
		assertNull(none.update());
		assertEquals("0.7.0", none.elsewhere().version());
		assertNull(ReleasePicker.pick(list(V070, V060), "0.6.0", false, "26.4").elsewhere());
		assertEquals("0.7.0", ReleasePicker.pick(list(V070, V060), "0.6.0", false, "26.4").update().version());
		// Never an older Minecraft as "newer".
		assertNull(ReleasePicker.pick(list(V050), "0.4.0", false, "26.4").elsewhere());
	}

	@Test
	void skipsDraftsPrereleasesOtherSitesAndMissingSums() {
		assertNull(ReleasePicker.pick(list(V060.replace("\"draft\":false", "\"draft\":true")), "0.5.0", false, "26.3").update());
		assertNull(ReleasePicker.pick(list(V060.replace("\"prerelease\":false", "\"prerelease\":true")), "0.5.0", false, "26.3").update());
		assertNull(ReleasePicker.pick(list(V060.replace("https://github.com/Mordsome", "https://evil.example/Mordsome")), "0.5.0", false, "26.3").update());
		assertNull(ReleasePicker.pick(list(V060.replace("SHA256SUMS.txt", "SUMS.txt")), "0.5.0", false, "26.3").update());
		assertNull(ReleasePicker.pick(list(V050), "0.5.0", false, "26.3").update());
	}

	/** The rules inside the public Kairo 0.4.0 and Kairo Launcher 0.2.0, copied as they are there. */
	@Test
	void oldUpdatersNeverMatchTheNewNames() {
		Pattern client040 = Pattern.compile("kairo(-void)?-[0-9][0-9A-Za-z.+-]*\\.jar");
		Pattern launcher020 = Pattern.compile("^kairo-(\\d[\\w.+-]*)\\.jar$");
		Pattern launcher020void = Pattern.compile("^kairo-void-(\\d[\\w.+-]*)\\.jar$");
		for (String name : NEW_NAMES) {
			assertFalse(client040.matcher(name).matches(), name);
			assertFalse(launcher020.matcher(name).matches(), name);
			assertFalse(launcher020void.matcher(name).matches(), name);
			assertNotEquals("kairo-0.6.0.jar", name);
			assertNotEquals("kairo-void-0.6.0.jar", name);
			assertEquals("26.4", ReleasePicker.name(name).line(), name);
		}
		// The name that would have gone wrong.
		assertTrue(launcher020.matcher("kairo-0.6.0+26.4.jar").matches());
		assertEquals("26.3", ReleasePicker.name("kairo-0.6.0.jar").line());
		assertEquals("kairo-addon-combat-effects", ReleasePicker.name("kairo-addon-combat-effects-2.5.0.jar").what());
		assertEquals("kairo-addon-combat-effects", ReleasePicker.name("kairo-addon-combat-effects-mc26.4-2.6.0.jar").what());
	}

	private static final Function<String, String> HERE = Map.of("minecraft", "26.3", "java", "25", "fabricloader", "0.20.1",
		"fabric-api", "0.165.0+26.3", "sodium", "0.9.2+mc26.3")::get;

	private static Path jar(Path dir, String file, String json, String edition) throws Exception {
		Path jar = dir.resolve(file);
		try (OutputStream out = Files.newOutputStream(jar); ZipOutputStream zip = new ZipOutputStream(out)) {
			zip.putNextEntry(new ZipEntry("fabric.mod.json"));
			zip.write(json.getBytes());
			if (edition != null) {
				zip.putNextEntry(new ZipEntry("kairo-edition.txt"));
				zip.write(edition.getBytes());
			}
		}
		return jar;
	}

	private static String mod(String id, String version, String minecraft, String more) {
		return "{\"id\":\"" + id + "\",\"version\":\"" + version + "\",\"depends\":{\"minecraft\":" + minecraft + ",\"java\":\">=25\"}" + more + "}";
	}

	@Test
	void looksInsideTheJar(@TempDir Path dir) throws Exception {
		assertNull(JarCheck.kairo(jar(dir, "a.jar", mod("kairo", "0.6.0", "\"~26.3\"", ""), null), false, "0.6.0", HERE));
		assertNull(JarCheck.kairo(jar(dir, "b.jar", mod("kairo", "0.6.0", "[\"~26.2\",\"~26.3\"]", ""), "void"), true, "0.6.0", HERE));
		String wrong = JarCheck.kairo(jar(dir, "c.jar", mod("kairo", "0.6.0", "\"~26.4\"", ""), null), false, "0.6.0", HERE);
		assertTrue(wrong.contains("isn't for Minecraft 26.3"), wrong);
		assertNotNull(JarCheck.kairo(jar(dir, "d.jar", mod("kairo", "0.6.0", "\"~26.3\"", ""), "void"), false, "0.6.0", HERE));
		assertNotNull(JarCheck.kairo(jar(dir, "e.jar", mod("kairo", "0.6.1", "\"~26.3\"", ""), null), false, "0.6.0", HERE));
		assertNotNull(JarCheck.kairo(jar(dir, "f.jar", mod("other", "0.6.0", "\"~26.3\"", ""), null), false, "0.6.0", HERE));
		assertNotNull(JarCheck.kairo(jar(dir, "g.jar", mod("kairo", "0.6.0", "\"~26.3\",\"sodium\":\">=0.10.0\"", ""), null), false, "0.6.0", HERE));
		Path cut = dir.resolve("cut.jar");
		byte[] whole = Files.readAllBytes(dir.resolve("a.jar"));
		Files.write(cut, java.util.Arrays.copyOf(whole, whole.length / 2));
		assertNotNull(JarCheck.kairo(cut, false, "0.6.0", HERE));
		String part = ",\"custom\":{\"kairo:part\":{\"id\":\"music\",\"kairo\":\"0.6.0\"}}";
		Path music = jar(dir, "m.jar", mod("kairo-addon-music", "2.6.0", "\"~26.3\",\"kairo\":\"*\"", part), null);
		assertNull(JarCheck.part(music, "kairo-addon-music", "2.6.0", "0.6.0", HERE));
		assertNotNull(JarCheck.part(music, "kairo-addon-music", "2.6.0", "0.6.1", HERE));
	}

	/** mods with Kairo and Music 1, and the folder with the new ones. */
	private static List<JarSwap.Swap> folders(Path dir) throws Exception {
		Path mods = Files.createDirectories(dir.resolve("mods ąę"));
		Path update = Files.createDirectories(dir.resolve("update"));
		List<JarSwap.Swap> swaps = new ArrayList<>();
		for (String[] n : new String[][]{{"kairo-0.5.0.jar", "kairo-0.6.0.jar"}, {"kairo-addon-music-2.5.0.jar", "kairo-addon-music-2.6.0.jar"}}) {
			Files.writeString(mods.resolve(n[0]), "old");
			Files.writeString(update.resolve(n[1]), "new");
			swaps.add(new JarSwap.Swap(mods.resolve(n[0]), update.resolve(n[1])));
		}
		return swaps;
	}

	private static List<String> names(Path dir) throws Exception {
		try (Stream<Path> files = Files.list(dir)) {
			return files.map(f -> f.getFileName().toString()).sorted().toList();
		}
	}

	private static final List<String> OLD = List.of("kairo-0.5.0.jar", "kairo-addon-music-2.5.0.jar");
	private static final List<String> NEW = List.of("kairo-0.6.0.jar", "kairo-addon-music-2.6.0.jar");

	@Test
	void swapsAllOrNothing(@TempDir Path dir) throws Exception {
		var swaps = folders(dir);
		Path mods = swaps.getFirst().current().getParent();
		Path missing = swaps.get(1).next();
		Files.delete(missing);
		assertThrows(java.io.IOException.class, () -> JarSwap.now(swaps, mods));
		assertEquals(OLD, names(mods));
		// The last step fails: the first jar was already in place, and everything still goes back.
		Files.writeString(missing, "new");
		Path blocked = Files.createDirectories(mods.resolve("kairo-addon-music-2.6.0.jar"));
		assertThrows(java.io.IOException.class, () -> JarSwap.now(swaps, mods));
		Files.delete(blocked);
		assertEquals(OLD, names(mods));
		assertEquals("old", Files.readString(mods.resolve("kairo-0.5.0.jar")));
		JarSwap.now(swaps, mods);
		assertEquals(NEW, names(mods));
	}

	private static int helper(List<JarSwap.Swap> swaps, Path dir) throws Exception {
		List<String> command = new ArrayList<>(JarSwap.windowsHelper(swaps, swaps.getFirst().current().getParent(), dir, 999_999_996L % Integer.MAX_VALUE));
		command.addAll(List.of("-Tries", "2"));
		return new ProcessBuilder(command).inheritIO().start().waitFor();
	}

	@Test
	@EnabledOnOs(OS.WINDOWS)
	void windowsHelperSwapsAllOrNothing(@TempDir Path dir) throws Exception {
		var swaps = folders(dir);
		Path mods = swaps.getFirst().current().getParent();
		// The second jar is locked, as while Minecraft runs: the first one must not change either.
		try (FileChannel channel = FileChannel.open(swaps.get(1).current(), StandardOpenOption.READ, StandardOpenOption.WRITE,
			com.sun.nio.file.ExtendedOpenOption.NOSHARE_DELETE, com.sun.nio.file.ExtendedOpenOption.NOSHARE_WRITE, com.sun.nio.file.ExtendedOpenOption.NOSHARE_READ)) {
			assertEquals(1, helper(swaps, dir));
			assertEquals(OLD, names(mods));
		}
		assertEquals(0, helper(swaps, dir), () -> read(dir.resolve("update.log")));
		assertEquals(NEW, names(mods));
		assertEquals("new", Files.readString(mods.resolve("kairo-0.6.0.jar")));
	}

	private static String read(Path file) {
		try {
			return Files.readString(file);
		} catch (Exception e) {
			return e.toString();
		}
	}
}
