package dev.mordo.kairo.api;

import dev.mordo.kairo.core.settings.Setting;
import org.jspecify.annotations.Nullable;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;

/**
 * A background for the menus without a world (since Kairo 0.5.0): drawn over the whole screen by a fragment shader of
 * yours, in place of Minecraft's panorama. The player picks one where they pick a picture (main menu settings).
 *
 * <p>The shader is {@code assets/<your addon's mod id>/shaders/backdrop/<shader()>.fsh}. It starts with
 * {@code #include <kairo:backdrop.glsl>}, which has everything Kairo hands over (time, mouse, clicks, music, your
 * numbers, pictures) and a {@code finish(colour)} that every shader ends with: it applies the player's Darken.
 * A picture for the picker goes in {@code assets/<mod id>/backdrops/<id()>.jpg} (16:9, a real one from the game).
 *
 * <p>Places are in scene units: x from 0 to {@link Frame#aspect()}, y from 0 (top) to 1 (bottom).
 *
 * <p>With Reduce motion Kairo stops the time and leaves out the mouse, clicks and music, so the shader must look good
 * standing still. With Fewer flashes ({@link Frame#fewerFlashes()}, {@code Pictures.w}) keep sudden light away.
 */
public interface Backdrop {
	/** Room for your own numbers: {@link Frame#data} takes places 0 to 95. */
	int DATA = 96;

	/** A short id, unique in your addon, lower case with dashes: "water". */
	String id();

	/** The name under its picture: "Water". */
	String name();

	/** The shader's file name, without folder and ending. */
	default String shader() {
		return id().replace('-', '_');
	}

	/** Its options, shown under the picker while it is in use and saved with the player's settings. */
	default List<Setting<?>> settings() {
		return List.of();
	}

	/** Two to six colours (0xRRGGBB) for "Use wallpaper colours", best first. */
	default List<Integer> colours() {
		return List.of();
	}

	/** A picture or GIF to draw with ({@code PictureA} in the shader); a new one fades in. Asked every frame. */
	default @Nullable Path picture() {
		return null;
	}

	/**
	 * A picture made in code instead (used if {@link #picture} is null), made off the render thread when the backdrop
	 * comes up. Null: not ready yet, asked again.
	 */
	default @Nullable BufferedImage image() {
		return null;
	}

	/** Every frame it is shown, before the shader runs: move things and hand over numbers. */
	default void frame(Frame frame) {
	}

	/** What Kairo gives a backdrop each frame. */
	interface Frame {
		/** Seconds it has been showing (stands still with Reduce motion). */
		float time();

		/** Seconds since the last frame, at most 0.1 (0 with Reduce motion). */
		float delta();

		/** The screen's width divided by its height. */
		float aspect();

		float mouseX();

		float mouseY();

		/** The clicks since the last frame, as x, y pairs in scene units. */
		List<float[]> clicks();

		boolean reduceMotion();

		boolean fewerFlashes();

		/** 32 sound levels (0 to 1, low notes first) from the Music addon, or null without it. Asking switches it on. */
		float @Nullable [] music();

		/** Four numbers for the shader's {@code Options}. */
		void options(float x, float y, float z, float w);

		/** Four numbers for {@code Data[index]} (0 to 95). Everything starts at zero each frame. */
		void data(int index, float x, float y, float z, float w);
	}
}
