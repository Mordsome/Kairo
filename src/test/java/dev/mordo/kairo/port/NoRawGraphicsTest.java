package dev.mordo.kairo.port;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Minecraft runs on OpenGL or Vulkan (26.4 takes Vulkan by itself). A direct call to either one closes the whole game
 * when it's running on the other, so Kairo and its parts only ever draw through Minecraft.
 */
class NoRawGraphicsTest {
	@Test
	void nothingCallsOpenGlOrVulkan() throws IOException {
		List<String> found = new ArrayList<>();
		for (String dir : System.getProperty("kairo.mixinclasses").split(Pattern.quote(java.io.File.pathSeparator))) {
			try (Stream<Path> walk = Files.walk(Path.of(dir))) {
				for (Path file : walk.filter(f -> f.toString().endsWith(".class")).toList()) {
					String bytes = new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1);
					if (bytes.contains("org/lwjgl/opengl/") || bytes.contains("org/lwjgl/vulkan/")) {
						found.add(file.getFileName().toString());
					}
				}
			}
		}
		assertEquals(List.of(), found);
	}
}
