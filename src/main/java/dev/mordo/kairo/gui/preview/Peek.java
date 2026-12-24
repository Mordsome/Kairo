package dev.mordo.kairo.gui.preview;

import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.gui.widgets.Slider;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.Easing;
import net.minecraft.util.Util;

import java.util.Collection;
import java.util.List;

/**
 * Peek: while you hold a Peek button, or drag one of that effect's sliders, the menu fades out so you see the real
 * effect on the world. One for the whole menu.
 */
public final class Peek {
	private static final Animation SHOWN = new Animation(0);
	private static boolean held;
	private static long heldDrawnAt;
	private static Collection<? extends Setting<?>> watched = List.of();
	private static long watchedAt;
	private static boolean wanted;
	/** For the visual tours: peek as if the button were held. */
	public static boolean testHold;
	/** Runs every frame while peeking (an effect that only shows when something happens, say). */
	private static Runnable during = () -> {
	};

	/** Try it: peeks by itself for a moment and plays this once the menu is out of the way. */
	private static Runnable sample;
	private static long sampleUntil;

	private Peek() {
	}

	/** This frame shows a Peek for these settings: dragging one of their sliders peeks too. */
	public static void watch(Collection<? extends Setting<?>> settings, Runnable whilePeeking) {
		watched = settings;
		watchedAt = Util.getMillis();
		during = whilePeeking;
	}

	/** Plays {@code effect} on the world: the menu fades out, it plays, and after {@code seconds} the menu is back. */
	public static void play(Runnable effect, float seconds) {
		sample = effect;
		sampleUntil = Util.getMillis() + (long) (seconds * 1000) + 300;
	}

	public static void hold(boolean on) {
		held = on;
		heldDrawnAt = Util.getMillis();
	}

	/** The Peek button was drawn this frame (a press whose release never came stops when it isn't). */
	public static void buttonDrawn() {
		heldDrawnAt = Util.getMillis();
	}

	/** Once a frame, before the menu draws. */
	public static void update() {
		long now = Util.getMillis();
		var mc = net.minecraft.client.Minecraft.getInstance();
		// Let go (even outside the window, where the release may never reach the menu): stop.
		boolean buttonDown = dev.mordo.kairo.api.Pointer.down();
		boolean holding = held && buttonDown && now - heldDrawnAt < 250;
		if (!holding) {
			held = false;
		}
		boolean dragging = now - watchedAt < 250 && Slider.anyDragging() && watched.contains(Slider.draggedSetting());
		boolean playing = now < sampleUntil;
		boolean want = holding || dragging || playing || testHold;
		if (want != wanted) {
			wanted = want;
			SHOWN.animateTo(want ? 1 : 0, Animation.reduceMotion() ? 1 : want ? 260 : 200, Easing.UI);
		}
		if (SHOWN.value() > 0.5f && !playing) {
			during.run();
		}
		if (sample != null && SHOWN.value() > 0.9f) {
			Runnable effect = sample;
			sample = null;
			effect.run();
		}
	}

	/** 1 normally, down to 0 while peeking: multiplies the menu's opacity. */
	public static float menuAlpha() {
		return 1 - SHOWN.value();
	}

	public static boolean peeking() {
		return wanted;
	}
}
