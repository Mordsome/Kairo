package dev.mordo.kairo.core.update;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Swaps old jars in the mods folder for new ones, all of them or none: Kairo and its parts only work in matching
 * versions. The new jars are first copied in under names Fabric ignores, then the old ones are renamed away, then the
 * new ones get their real names. If any step fails, everything goes back to how it was.
 */
public final class JarSwap {
	/** One jar to replace. */
	public record Swap(Path current, Path next) {
	}

	private JarSwap() {
	}

	/** For systems that don't lock running jars (Linux): swaps right away. */
	public static void now(List<Swap> swaps, Path mods) throws IOException {
		List<Path> pending = new ArrayList<>();
		List<Path[]> away = new ArrayList<>();
		List<Path> placed = new ArrayList<>();
		try {
			for (Swap swap : swaps) {
				Path p = mods.resolve(swap.next().getFileName() + ".pending");
				pending.add(p);
				Files.copy(swap.next(), p, StandardCopyOption.REPLACE_EXISTING);
			}
			for (Swap swap : swaps) {
				Path old = swap.current().resolveSibling(swap.current().getFileName() + ".old");
				Files.move(swap.current(), old, StandardCopyOption.REPLACE_EXISTING);
				away.add(new Path[]{old, swap.current()});
			}
			for (int i = 0; i < swaps.size(); i++) {
				Path target = mods.resolve(swaps.get(i).next().getFileName().toString());
				Files.move(pending.get(i), target);
				placed.add(target);
			}
		} catch (IOException | RuntimeException e) {
			for (Path p : placed) {
				Files.deleteIfExists(p);
			}
			for (Path[] a : away) {
				Files.move(a[0], a[1], StandardCopyOption.REPLACE_EXISTING);
			}
			for (Path p : pending) {
				Files.deleteIfExists(p);
			}
			throw e;
		}
		for (Path[] a : away) {
			Files.deleteIfExists(a[0]);
		}
		for (Swap swap : swaps) {
			Files.deleteIfExists(swap.next());
		}
	}

	/** Writes the Windows helper and its list into {@code dir}; returns the command that runs it. */
	public static List<String> windowsHelper(List<Swap> swaps, Path mods, Path dir, long gamePid) throws IOException {
		Path script = dir.resolve("apply-update.ps1");
		Path list = dir.resolve("update-list.txt");
		StringBuilder lines = new StringBuilder();
		for (Swap swap : swaps) {
			lines.append(swap.current()).append('\t').append(swap.next()).append('\n');
		}
		Files.writeString(list, lines.toString(), StandardCharsets.UTF_8);
		Files.writeString(script, HELPER, StandardCharsets.UTF_8);
		return List.of("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-WindowStyle", "Hidden",
			"-File", script.toString(),
			"-GamePid", Long.toString(gamePid),
			"-List", list.toString(),
			"-ModsDir", mods.toString(),
			"-Log", dir.resolve("update.log").toString());
	}

	private static final String HELPER = """
		# Kairo update helper. Written and started by Kairo when the game closed after you clicked Update.
		# Waits for the game to exit, then swaps the old jars in the mods folder (Kairo, and its part addons) for the new
		# ones: all of them, or none.
		param([int]$GamePid, [string]$List, [string]$ModsDir, [string]$Log, [int]$Tries = 30)
		$ErrorActionPreference = 'Stop'
		function Write-Log([string]$Text) { Add-Content -LiteralPath $Log -Value ("[{0}] {1}" -f (Get-Date -Format s), $Text) }
		$jars = @(); $away = @(); $placed = @()
		try {
		    $game = Get-Process -Id $GamePid -ErrorAction SilentlyContinue
		    if ($game) { [void]$game.WaitForExit(180000) }
		    foreach ($line in (Get-Content -LiteralPath $List -Encoding UTF8)) {
		        if (-not $line) { continue }
		        $old, $new = $line -split "`t", 2
		        $name = [IO.Path]::GetFileName($new)
		        if ($name -notmatch '^kairo(-void|-addon-[a-z][a-z-]*?)?(-mc[0-9]+\\.[0-9]+)?-[0-9][0-9A-Za-z.+-]*\\.jar$') { throw "Unexpected file name $name" }
		        $target = Join-Path $ModsDir $name
		        $jars += [pscustomobject]@{ Old = $old; New = $new; Target = $target; Pending = "$target.pending"; Away = "$old.old" }
		    }
		    foreach ($j in $jars) { Copy-Item -LiteralPath $j.New -Destination $j.Pending -Force }
		    # Every old jar has to be free before any is touched.
		    foreach ($j in $jars) {
		        for ($i = 1; ; $i++) {
		            try { [IO.File]::Open($j.Old, 'Open', 'ReadWrite', 'None').Close(); break }
		            catch { if ($i -ge $Tries) { throw "$($j.Old) stayed locked. Close Minecraft fully and update again." }; Start-Sleep -Seconds 1 }
		        }
		    }
		    foreach ($j in $jars) { Move-Item -LiteralPath $j.Old -Destination $j.Away -Force; $away += $j }
		    foreach ($j in $jars) { Move-Item -LiteralPath $j.Pending -Destination $j.Target; $placed += $j }
		} catch {
		    $why = "$_"
		    foreach ($j in $placed) { Remove-Item -LiteralPath $j.Target -Force -ErrorAction SilentlyContinue }
		    foreach ($j in $away) { Move-Item -LiteralPath $j.Away -Destination $j.Old -Force -ErrorAction SilentlyContinue }
		    foreach ($j in $jars) { Remove-Item -LiteralPath $j.Pending -Force -ErrorAction SilentlyContinue }
		    Write-Log "Nothing was changed: $why"
		    exit 1
		}
		foreach ($j in $jars) {
		    Remove-Item -LiteralPath $j.Away -Force -ErrorAction SilentlyContinue
		    Remove-Item -LiteralPath $j.New -Force -ErrorAction SilentlyContinue
		    Write-Log "Updated: $($j.Target)"
		}
		Remove-Item -LiteralPath $List -Force -ErrorAction SilentlyContinue
		""";
}
