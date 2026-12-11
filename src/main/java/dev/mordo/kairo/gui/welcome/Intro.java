package dev.mordo.kairo.gui.welcome;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.sounds.SoundEvent;

import java.util.List;

/**
 * One edition's first-start intro, about 11 seconds. {@link IntroScreen} plays it: the clock, the sounds, the Skip
 * hint, and the line, button and 3-second bar at the end.
 */
public interface Intro {
	/** How it should play. {@code calm}: Fewer flashes. {@code still}: Reduce motion. {@code lite}: the PC can't keep up. */
	record Flags(boolean calm, boolean still, boolean lite) {
	}

	/** One of Minecraft's own sounds at a moment in the intro. Never louder than a totem pop. */
	record Cue(float at, SoundEvent sound, float pitch, float volume) {
	}

	/** Seconds in when the line, the Start setup button and the 3-second bar come in. */
	float ctaAt();

	/** The line over the button: "Let's make it yours". */
	String cta();

	/** Whether the menu panorama (or Kairo Void's own scene) is drawn behind it. */
	boolean panorama();

	List<Cue> cues();

	/** Loads what it needs, while the warning is up. */
	default void prepare() {
	}

	/** Drawn in GUI space over the panorama, before the intro itself (darkness, blur). */
	void background(GuiGraphicsExtractor g, float t, Flags flags);

	/** The intro, in reference units ({@code w} by {@code h}); {@code unit} GUI pixels each. */
	void draw(GuiGraphicsExtractor g, float t, float w, float h, float unit, Flags flags);

	/** 0..1 between {@code from} and {@code to}, eased in and out. */
	static float smooth(float from, float to, float t) {
		float k = Math.clamp((t - from) / (to - from), 0, 1);
		return k * k * (3 - 2 * k);
	}

	/** 0..1 between {@code from} and {@code to}, straight. */
	static float ramp(float from, float to, float t) {
		return Math.clamp((t - from) / (to - from), 0, 1);
	}

	static float outCubic(float k) {
		return 1 - (1 - k) * (1 - k) * (1 - k);
	}
}
