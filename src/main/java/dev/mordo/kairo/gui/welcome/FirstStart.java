package dev.mordo.kairo.gui.welcome;

import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.gui.KairoScreen;
import dev.mordo.kairo.gui.main.MainScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.jspecify.annotations.Nullable;

/**
 * The first start: "Before we start", then the intro (unless it's skipped), then setup and its finish. It shows the
 * first time Kairo opens, in place of Minecraft's own first screen, and again from Settings → About.
 */
public final class FirstStart {
	private static boolean running;
	private static boolean introSkipped;
	private static @Nullable Runnable vanillaNext;
	private static @Nullable Screen after;

	private FirstStart() {
	}

	/**
	 * Starts it. {@code vanillaNext}: what Minecraft's own first screen would have done next (null when it wasn't
	 * showing). {@code after}: where to go at the end (null: the game, or the main menu if there's no world).
	 */
	public static Screen begin(@Nullable Runnable vanillaNext, @Nullable Screen after) {
		running = true;
		introSkipped = false;
		FirstStart.vanillaNext = vanillaNext;
		FirstStart.after = after;
		return new BeforeWeStartScreen();
	}

	/** While it shows, addon menu looks stay off (everything after it follows them). */
	public static boolean isRunning() {
		if (!running) {
			return false;
		}
		// Only while one of its screens (or Minecraft's language or accessibility screen opened from it) is up.
		Screen screen = Minecraft.getInstance().gui.screen();
		return screen instanceof BeforeWeStartScreen || screen instanceof IntroScreen || screen instanceof SetupScreen
			|| screen instanceof net.minecraft.client.gui.screens.options.LanguageSelectScreen
			|| screen instanceof net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
	}

	public static boolean introSkipped() {
		return introSkipped;
	}

	/** From the warning: play the intro, or skip straight to a calm setup (Fewer flashes on; setup can switch it off). */
	static Screen afterWarning(boolean play) {
		if (!play) {
			introSkipped = true;
			ClientSettings.INSTANCE.reduceFlashing.set(true);
			return new SetupScreen();
		}
		return new IntroScreen();
	}

	/** The end: setup is done; Minecraft's own first screen never shows. Returns where to go. */
	static @Nullable Screen finish() {
		running = false;
		ClientSettings.INSTANCE.onboarded.set(true);
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.onboardAccessibility) {
			mc.options.onboardingAccessibilityFinished();
		}
		mc.options.onboardAccessibility = false;
		mc.options.save();
		Runnable next = vanillaNext;
		vanillaNext = null;
		if (next != null) {
			// Minecraft carries on with whatever came after its first screen (a notice, then the title screen).
			mc.schedule(next);
			return null;
		}
		Screen target = after;
		after = null;
		if (target != null && !(target instanceof KairoScreen)) {
			return target;
		}
		return mc.level != null ? null : MainScreens.replace(new TitleScreen());
	}

	/** Whether {@link #finish} handed over to Minecraft (then closing must not open anything itself). */
	static boolean handsOver() {
		return vanillaNext != null;
	}
}
