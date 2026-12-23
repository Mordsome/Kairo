package dev.mordo.kairo.core.update;

import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.ClientInfo;
import dev.mordo.kairo.core.Edition;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModOrigin;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

/**
 * The Update button. Only ever on a click: downloads this edition's jar from the GitHub release over HTTPS, and the
 * part addons (Animations, Combat Effects, Music) that sit in the mods folder from the same release, checks each
 * against the release's SHA256SUMS.txt and looks inside it ({@link JarCheck}), and keeps them in
 * {@code config/kairo/update}. Anything that doesn't fit throws the whole update away. When the game closes, a small
 * helper waits for the game to exit and swaps the jars in the mods folder, all or none ({@link JarSwap}; Windows keeps
 * running jars locked, and Fabric won't start with two jars of the same mod).
 * Nothing else is downloaded, run or touched.
 */
public final class UpdateInstaller {
	private static final long MAX_JAR = 64L * 1024 * 1024;
	private static final long MAX_SUMS = 64L * 1024;
	public enum Stage {
		NONE,
		DOWNLOADING,
		/** Downloaded and verified; swapped in when the game closes. */
		READY,
		FAILED
	}

	private static volatile Stage stage = Stage.NONE;
	private static volatile String message = "";
	private static volatile float progress;
	private static volatile List<JarSwap.Swap> staged = List.of();
	private static boolean helperStarted;

	private UpdateInstaller() {
	}

	public static Stage stage() {
		return stage;
	}

	/** A short line about the last failure, for the About page. */
	public static String message() {
		return message;
	}

	/** Download progress 0..1 (0 when the size is unknown). */
	public static float progress() {
		return progress;
	}

	/** This copy of Kairo's own jar in the mods folder, or null (a development run, or loaded from elsewhere). */
	public static @Nullable Path currentJar() {
		try {
			var container = FabricLoader.getInstance().getModContainer(ClientInfo.MOD_ID).orElse(null);
			if (container == null || container.getOrigin().getKind() != ModOrigin.Kind.PATH) {
				return null;
			}
			List<Path> paths = container.getOrigin().getPaths();
			if (paths.size() != 1) {
				return null;
			}
			Path jar = paths.getFirst().toAbsolutePath().normalize();
			Path mods = modsFolder();
			if (!Files.isRegularFile(jar) || !jar.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar")
				|| !jar.getParent().equals(mods)) {
				return null;
			}
			return jar;
		} catch (RuntimeException e) {
			return null;
		}
	}

	/** Part addons (Animations, Combat Effects, Music) installed as jars in the mods folder, by mod id. */
	private static java.util.Map<String, Path> installedParts() {
		java.util.Map<String, Path> parts = new java.util.LinkedHashMap<>();
		Path mods = modsFolder();
		for (var container : FabricLoader.getInstance().getAllMods()) {
			String id = container.getMetadata().getId();
			if (!id.startsWith("kairo-addon-") || !container.getMetadata().containsCustomValue("kairo:part")
				|| container.getContainingMod().isPresent() || container.getOrigin().getKind() != ModOrigin.Kind.PATH) {
				continue; // only part jars of their own (not the ones built into Kairo Void)
			}
			List<Path> paths = container.getOrigin().getPaths();
			if (paths.size() == 1) {
				Path jar = paths.getFirst().toAbsolutePath().normalize();
				if (Files.isRegularFile(jar) && mods.equals(jar.getParent())) {
					parts.put(id, jar);
				}
			}
		}
		return parts;
	}

	private static Path modsFolder() {
		return FabricLoader.getInstance().getGameDir().resolve("mods").toAbsolutePath().normalize();
	}

	/** Why Update can't work here, or null if it can. */
	public static @Nullable String unavailableReason() {
		return currentJar() == null ? "Updating works when Kairo runs from your mods folder (not in a development run)" : null;
	}

	private static Path updateDir() {
		return ClientInfo.configDir("update");
	}

	/** Start-up: an update downloaded last time but not yet applied (the game crashed?) is applied on this exit; an old one is cleared. */
	public static void init() {
		Path dir = updateDir();
		if (!Files.isDirectory(dir)) {
			return;
		}
		Path current = currentJar();
		var parts = installedParts();
		List<JarSwap.Swap> swaps = new java.util.ArrayList<>();
		List<Path> jars = new java.util.ArrayList<>();
		try (var files = Files.list(dir)) {
			for (Path file : files.toList()) {
				if (file.getFileName().toString().endsWith(".jar.part")) {
					Files.deleteIfExists(file); // a download that was cut off
				} else if (ReleasePicker.name(file.getFileName().toString()) != null) {
					jars.add(file);
				}
			}
			// Still a whole update for the game as it is now? (Another Minecraft or another part since then: no.)
			String version = null;
			for (Path jar : jars) {
				ReleasePicker.Name name = ReleasePicker.name(jar.getFileName().toString());
				if (current != null && name.what().equals(Edition.isVoid() ? "kairo-void" : "kairo") && UpdateChecker.compare(name.version(), ClientInfo.VERSION) > 0
					&& JarCheck.kairo(jar, Edition.isVoid(), name.version(), UpdateInstaller::installed) == null) {
					version = name.version();
					swaps.add(new JarSwap.Swap(current, jar));
				}
			}
			for (Path jar : version == null ? List.<Path>of() : jars) {
				ReleasePicker.Name name = ReleasePicker.name(jar.getFileName().toString());
				if (parts.containsKey(name.what()) && JarCheck.part(jar, name.what(), name.version(), version, UpdateInstaller::installed) == null) {
					swaps.add(new JarSwap.Swap(parts.get(name.what()), jar));
				}
			}
			if (version != null && swaps.size() == parts.size() + 1) {
				staged = List.copyOf(swaps);
				stage = Stage.READY;
				return;
			}
			for (Path jar : jars) {
				Files.deleteIfExists(jar); // already installed, or it no longer fits
			}
		} catch (IOException e) {
			Kairo.LOGGER.warn("Couldn't look at {}", dir, e);
		}
	}

	/** The version of a mod that's here ("minecraft", "java", "sodium"...), or null. */
	private static @Nullable String installed(String id) {
		return FabricLoader.getInstance().getModContainer(id).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse(null);
	}

	/** An update that can't be used, with the reason in words for the player. */
	private static final class NotUsable extends IOException {
		NotUsable(String message) {
			super(message);
		}
	}

	/** Downloads and verifies {@code release} (on its own thread). The swap happens when the game closes. */
	public static synchronized void install(UpdateChecker.Release release) {
		if (stage == Stage.DOWNLOADING || stage == Stage.READY) {
			return;
		}
		if (unavailableReason() != null || ReleasePicker.name(release.jarName()) == null) {
			stage = Stage.FAILED;
			message = unavailableReason() != null ? unavailableReason() : "That release has an unexpected file name";
			return;
		}
		stage = Stage.DOWNLOADING;
		progress = 0;
		message = "";
		Thread thread = new Thread(() -> download(release), "Kairo update download");
		thread.setDaemon(true);
		thread.start();
	}

	private static void download(UpdateChecker.Release release) {
		Path dir = updateDir();
		List<Path> done = new java.util.ArrayList<>();
		try {
			Files.createDirectories(dir);
			HttpClient client = HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(10))
				.followRedirects(HttpClient.Redirect.NORMAL)
				.build();
			String sums = new String(get(client, release.sumsUrl(), MAX_SUMS, null, -1), StandardCharsets.UTF_8);
			List<JarSwap.Swap> swaps = new java.util.ArrayList<>();
			Path current = currentJar();
			// The part addons in the mods folder come from the same release: each only works with its own Kairo build.
			var parts = installedParts();
			java.util.Map<String, UpdateChecker.Asset> offered = new java.util.HashMap<>();
			for (UpdateChecker.Asset asset : release.parts()) {
				offered.put(ReleasePicker.name(asset.name()).what(), asset);
			}
			for (String id : parts.keySet()) {
				if (!offered.containsKey(id)) {
					throw new NotUsable("This release doesn't have your " + FabricLoader.getInstance().getModContainer(id)
						.map(c -> c.getMetadata().getName()).orElse(id) + " in it, so nothing was changed");
				}
			}
			Path jar = fetch(client, sums, dir, release.jarName(), release.jarUrl(), release.jarSize(), done);
			usable(JarCheck.kairo(jar, Edition.isVoid(), release.version(), UpdateInstaller::installed));
			swaps.add(new JarSwap.Swap(current, jar));
			for (var part : parts.entrySet()) {
				UpdateChecker.Asset asset = offered.get(part.getKey());
				Path file = fetch(client, sums, dir, asset.name(), asset.url(), -1, done);
				usable(JarCheck.part(file, part.getKey(), ReleasePicker.name(asset.name()).version(), release.version(), UpdateInstaller::installed));
				swaps.add(new JarSwap.Swap(part.getValue(), file));
			}
			staged = List.copyOf(swaps);
			stage = Stage.READY;
			Kairo.LOGGER.info("Update {} downloaded and verified ({} jar{}); it goes in when the game closes", release.version(), swaps.size(),
				swaps.size() == 1 ? "" : "s");
		} catch (Exception e) {
			for (Path file : done) {
				try {
					Files.deleteIfExists(file);
				} catch (IOException ignored) {
					// nothing to clean up
				}
			}
			stage = Stage.FAILED;
			message = e instanceof NotUsable ? e.getMessage() : e.getMessage() != null && e.getMessage().startsWith("checksum")
				? "The download didn't match its checksum, so it wasn't used"
				: "The download failed. Check your connection and try again";
			Kairo.LOGGER.warn("Update download failed: {}", e.toString());
		}
	}

	private static void usable(@Nullable String problem) throws NotUsable {
		if (problem != null) {
			throw new NotUsable(problem);
		}
	}

	/** Downloads one jar of the release and checks it against SHA256SUMS.txt. */
	private static Path fetch(HttpClient client, String sums, Path dir, String fileName, String url, long size, List<Path> done) throws Exception {
		String expected = expectedHash(sums, fileName);
		if (expected == null) {
			throw new IOException("SHA256SUMS.txt has no line for " + fileName);
		}
		Path part = dir.resolve(fileName + ".part");
		done.add(part);
		MessageDigest sha = MessageDigest.getInstance("SHA-256");
		try (OutputStream out = Files.newOutputStream(part)) {
			get(client, url, MAX_JAR, new OutputStream() {
				@Override
				public void write(int b) throws IOException {
					out.write(b);
					sha.update((byte) b);
				}

				@Override
				public void write(byte[] b, int off, int len) throws IOException {
					out.write(b, off, len);
					sha.update(b, off, len);
				}
			}, size);
		}
		String actual = UpdateChecker.hex(sha.digest());
		if (!actual.equalsIgnoreCase(expected)) {
			throw new IOException("checksum mismatch for " + fileName + " (expected " + expected + ", got " + actual + ")");
		}
		Path jar = dir.resolve(fileName);
		Files.move(part, jar, StandardCopyOption.REPLACE_EXISTING);
		done.add(jar);
		return jar;
	}

	/**
	 * GETs {@code url} (HTTPS only, at most {@code limit} bytes). With {@code sink} the body is streamed into it and
	 * null returned; otherwise the body is returned.
	 */
	private static byte @Nullable [] get(HttpClient client, String url, long limit, @Nullable OutputStream sink, long size) throws Exception {
		if (!url.startsWith("https://")) {
			throw new IOException("not HTTPS: " + url);
		}
		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
			.timeout(Duration.ofSeconds(60))
			.header("User-Agent", UpdateChecker.USER_AGENT)
			.GET()
			.build();
		HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
		if (response.statusCode() != 200) {
			throw new IOException("HTTP " + response.statusCode() + " for " + url);
		}
		if (!response.uri().getScheme().equals("https")) {
			throw new IOException("redirected off HTTPS");
		}
		try (InputStream in = response.body()) {
			java.io.ByteArrayOutputStream memory = sink == null ? new java.io.ByteArrayOutputStream() : null;
			OutputStream out = sink != null ? sink : memory;
			byte[] buffer = new byte[16384];
			long total = 0;
			int n;
			while ((n = in.read(buffer)) > 0) {
				total += n;
				if (total > limit) {
					throw new IOException("download too large");
				}
				out.write(buffer, 0, n);
				if (size > 0) {
					progress = Math.min(1f, total / (float) size);
				}
			}
			return memory == null ? null : memory.toByteArray();
		}
	}

	/** The hash for {@code fileName} in a sha256sum-style file ("hash  name" per line). */
	static @Nullable String expectedHash(String sums, String fileName) {
		for (String line : sums.split("\\R")) {
			String[] parts = line.trim().split("\\s+\\*?", 2);
			if (parts.length == 2 && parts[1].trim().equals(fileName) && parts[0].matches("(?i)[0-9a-f]{64}")) {
				return parts[0].toLowerCase(Locale.ROOT);
			}
		}
		return null;
	}

	// ---- swapping the jar when the game closes ----

	/** Called as the game closes: if an update is ready, hands it to the helper that swaps the jars once the game is gone. */
	public static synchronized void onExit() {
		List<JarSwap.Swap> swaps = staged;
		if (stage != Stage.READY || swaps.isEmpty() || helperStarted || currentJar() == null) {
			return;
		}
		for (JarSwap.Swap swap : swaps) {
			String name = swap.next().getFileName().toString();
			if (!Files.isRegularFile(swap.next()) || ReleasePicker.name(name) == null) {
				return;
			}
		}
		helperStarted = true;
		Path mods = modsFolder();
		try {
			if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) {
				Process helper = new ProcessBuilder(JarSwap.windowsHelper(swaps, mods, updateDir(), ProcessHandle.current().pid()))
					.redirectOutput(ProcessBuilder.Redirect.DISCARD)
					.redirectError(ProcessBuilder.Redirect.DISCARD)
					.start();
				Kairo.LOGGER.info("Update helper {} started: {} jar(s) are replaced after the game closes", helper.pid(), swaps.size());
			} else {
				// Other systems don't lock open files: swap right away.
				JarSwap.now(swaps, mods);
				Kairo.LOGGER.info("Updated {} jar(s)", swaps.size());
			}
		} catch (Exception e) {
			Kairo.LOGGER.error("Couldn't apply the update; the new jars stay in {}", updateDir(), e);
		}
	}
}
