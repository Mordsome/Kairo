package dev.mordo.kairo.gui.pictures;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Run by the build ({@code checkPictures}): fails if any choice has no picture. The argument is the project's
 * {@code src} folder. Shoot missing ones with the picture test (see CLAUDE.md).
 */
public final class PictureCheck {
	private PictureCheck() {
	}

	@SuppressWarnings("unchecked")
	public static void main(String[] args) throws Exception {
		Path src = Path.of(args[0]);
		Map<String, List<String>> required = new java.util.LinkedHashMap<>(PictureKeys.required());
		required.put("void", (List<String>) Class.forName("dev.mordo.kairo.gui.pictures.VoidPictures").getMethod("required").invoke(null));
		List<String> missing = new ArrayList<>();
		int found = 0;
		for (var entry : required.entrySet()) {
			for (String key : entry.getValue()) {
				Path file = src.resolve(entry.getKey()).resolve("resources/assets/kairo/pictures").resolve(key + ".jpg");
				if (Files.isRegularFile(file)) {
					found++;
				} else {
					missing.add(entry.getKey() + ": " + key);
				}
			}
		}
		if (!missing.isEmpty()) {
			System.err.println("Missing pictures (run the picture test, see CLAUDE.md):");
			missing.forEach(m -> System.err.println("  " + m));
			System.exit(1);
		}
		System.out.println("Pictures: all " + found + " there.");
	}
}
