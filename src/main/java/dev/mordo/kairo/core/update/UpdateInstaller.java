package dev.mordo.kairo.core.update;

import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.ClientInfo;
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
import java.util.regex.Pattern;

/**
 * The Update button. Only ever on a click: downloads this edition's jar from the GitHub release over HTTPS, and the
 * part addons (Animations, Combat Effects, Music) that sit in the mods folder from the same release, checks each
 * against the release's SHA256SUMS.txt (a mismatch throws it away), and keeps them in {@code config/kairo/update}.
 * When the game closes, a small helper waits for the game to exit, removes the old jars from the mods folder and
 * moves the new ones in (Windows keeps running jars locked, and Fabric won't start with two jars of the same mod).
 * Nothing else is downloaded, run or touched.
 */
public final class UpdateInstaller {
	private static final long MAX_JAR = 64L * 1024 * 1024;
	private static final long MAX_SUMS = 64L * 1024;
	/** What a Kairo jar is called: kairo-0.2.0.jar or kairo-void-0.2.0.jar. */
	private static final Pattern JAR_NAME = Pattern.compile("kairo(-void)?-[0-9][0-9A-Za-z.+-]*\\.jar");
	/** What a part addon is called: kairo-addon-music-2.5.0.jar. */
	private static final Pattern PART_NAME = Pattern.compile("(kairo-addon-[a-z][a-z-]*)-([0-9][0-9A-Za-z.+-]*)\\.jar");

	/** One jar to replace when the game closes. */
	private record Swap(Path current, Path next) {
	}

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
	private static volatile List<Swap> staged = List.of();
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
		List<Swap> swaps = new java.util.ArrayList<>();
		Path current = currentJar();
		var parts = installedParts();
		try (var files = Files.list(dir)) {
			for (Path file : files.toList()) {
				String name = file.getFileName().toString();
				var part = PART_NAME.matcher(name);
				if (JAR_NAME.matcher(name).matches()) {
					String version = name.replaceFirst("^kairo(-void)?-", "").replaceFirst("\\.jar$", "");
					if (UpdateChecker.compare(version, ClientInfo.VERSION) > 0 && current != null) {
						swaps.add(new Swap(current, file));
						continue;
					}
				} else if (part.matches() && parts.containsKey(part.group(1)) && current != null) {
					String installed = FabricLoader.getInstance().getModContainer(part.group(1))
						.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("0");
					if (UpdateChecker.compare(part.group(2), installed) > 0) {
						swaps.add(new Swap(parts.get(part.group(1)), file));
						continue;
					}
				} else {
					continue;
				}
				Files.deleteIfExists(file); // already installed
			}
		} catch (IOException e) {
			Kairo.LOGGER.warn("Couldn't look at {}", dir, e);
		}
		if (swaps.stream().anyMatch(sw -> sw.current().equals(current))) {
			staged = List.copyOf(swaps);
			stage = Stage.READY;
		}
	}

	/** Downloads and verifies {@code release} (on its own thread). The swap happens when the game closes. */
	public static synchronized void install(UpdateChecker.Release release) {
		if (stage == Stage.DOWNLOADING || stage == Stage.READY) {
			return;
		}
		if (unavailableReason() != null || !JAR_NAME.matcher(release.jarName()).matches()) {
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
			List<Swap> swaps = new java.util.ArrayList<>();
			Path current = currentJar();
			swaps.add(new Swap(current, fetch(client, sums, dir, release.jarName(), release.jarUrl(), release.jarSize(), done)));
			// The part addons in the mods folder, from the same release (each only works with its own Kairo build).
			var parts = installedParts();
			for (UpdateChecker.Asset asset : release.parts()) {
				var name = PART_NAME.matcher(asset.name());
				if (name.matches() && parts.containsKey(name.group(1))) {
					swaps.add(new Swap(parts.get(name.group(1)), fetch(client, sums, dir, asset.name(), asset.url(), -1, done)));
				}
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
			message = e.getMessage() != null && e.getMessage().startsWith("checksum")
				? "The download didn't match its checksum, so it wasn't used"
				: "The download failed. Check your connection and try again";
			Kairo.LOGGER.warn("Update download failed: {}", e.toString());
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
		List<Swap> swaps = staged;
		if (stage != Stage.READY || swaps.isEmpty() || helperStarted || currentJar() == null) {
			return;
		}
		for (Swap swap : swaps) {
			String name = swap.next().getFileName().toString();
			if (!Files.isRegularFile(swap.next()) || !(JAR_NAME.matcher(name).matches() || PART_NAME.matcher(name).matches())) {
				return;
			}
		}
		helperStarted = true;
		Path mods = modsFolder();
		try {
			if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) {
				startWindowsHelper(swaps, mods);
			} else {
				// Other systems don't lock open files: swap right away.
				for (Swap swap : swaps) {
					swap(swap.current(), swap.next(), mods);
				}
			}
		} catch (Exception e) {
			Kairo.LOGGER.error("Couldn't apply the update; the new jars stay in {}", updateDir(), e);
		}
	}

	private static void swap(Path current, Path next, Path mods) throws IOException {
		Path target = mods.resolve(next.getFileName().toString());
		Path pending = mods.resolve(next.getFileName() + ".pending");
		Files.copy(next, pending, StandardCopyOption.REPLACE_EXISTING);
		Files.deleteIfExists(current);
		Files.move(pending, target, StandardCopyOption.REPLACE_EXISTING);
		Files.deleteIfExists(next);
		Kairo.LOGGER.info("Updated {} -> {}", current.getFileName(), target.getFileName());
	}

	/**
	 * Windows: a hidden PowerShell script (written by Kairo into config/kairo/update) that waits for this game process
	 * to end, then, for each jar: copies the new one into mods under a name Fabric ignores, removes the old one (giving
	 * up on that jar, and changing nothing, if it stays locked), and renames the new one into place. The jars to swap
	 * are listed in update-list.txt (old path, a tab, new path per line). It logs to update.log next to itself.
	 */
	private static void startWindowsHelper(List<Swap> swaps, Path mods) throws IOException {
		Path dir = updateDir();
		Path script = dir.resolve("apply-update.ps1");
		Path list = dir.resolve("update-list.txt");
		StringBuilder lines = new StringBuilder();
		for (Swap swap : swaps) {
			lines.append(swap.current()).append('\t').append(swap.next()).append('\n');
		}
		Files.writeString(list, lines.toString(), StandardCharsets.UTF_8);
		Files.writeString(script, HELPER, StandardCharsets.UTF_8);
		new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-WindowStyle", "Hidden",
			"-File", script.toString(),
			"-GamePid", Long.toString(ProcessHandle.current().pid()),
			"-List", list.toString(),
			"-ModsDir", mods.toString(),
			"-Log", dir.resolve("update.log").toString())
			.redirectOutput(ProcessBuilder.Redirect.DISCARD)
			.redirectError(ProcessBuilder.Redirect.DISCARD)
			.start();
		Kairo.LOGGER.info("Update helper started: {} jar(s) are replaced after the game closes", swaps.size());
	}

	private static final String HELPER = """
		# Kairo update helper. Written and started by Kairo when the game closed after you clicked Update.
		# Waits for the game to exit, then swaps each old jar in the mods folder (Kairo, and the part addons) for its new one.
		param([int]$GamePid, [string]$List, [string]$ModsDir, [string]$Log)
		function Write-Log([string]$Text) { Add-Content -LiteralPath $Log -Value ("[{0}] {1}" -f (Get-Date -Format s), $Text) }
		try {
		    $game = Get-Process -Id $GamePid -ErrorAction SilentlyContinue
		    if ($game) { [void]$game.WaitForExit(180000) }
		    foreach ($line in (Get-Content -LiteralPath $List -Encoding UTF8)) {
		        if (-not $line) { continue }
		        $OldJar, $NewJar = $line -split "`t", 2
		        $name = [IO.Path]::GetFileName($NewJar)
		        if ($name -notmatch '^kairo(-void|-addon-[a-z][a-z-]*)?-[0-9][0-9A-Za-z.+-]*\\.jar$') { Write-Log "Unexpected file name $name; skipped"; continue }
		        $target = Join-Path $ModsDir $name
		        $pending = "$target.pending"
		        Copy-Item -LiteralPath $NewJar -Destination $pending -Force
		        $removed = $false
		        for ($i = 0; $i -lt 30 -and -not $removed; $i++) {
		            try { if (Test-Path -LiteralPath $OldJar) { Remove-Item -LiteralPath $OldJar -Force -ErrorAction Stop }; $removed = $true }
		            catch { Start-Sleep -Seconds 1 }
		        }
		        if (-not $removed) { Remove-Item -LiteralPath $pending -Force; Write-Log "$OldJar stayed locked; it wasn't changed. Close Minecraft fully and update again."; continue }
		        Move-Item -LiteralPath $pending -Destination $target -Force
		        Remove-Item -LiteralPath $NewJar -Force -ErrorAction SilentlyContinue
		        Write-Log "Updated: $target"
		    }
		    Remove-Item -LiteralPath $List -Force -ErrorAction SilentlyContinue
		} catch {
		    Write-Log ("Update failed: " + $_)
		    exit 1
		}
		""";
}
