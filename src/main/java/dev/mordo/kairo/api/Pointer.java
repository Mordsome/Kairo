package dev.mordo.kairo.api;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/**
 * Where the mouse is and whether the left button is held (since Kairo 0.5.0), for a look that reacts to the cursor
 * (glass lit from under it, a held control stretching). GUI pixels (as GuiGraphicsExtractor's guiWidth/guiHeight),
 * on any screen: Kairo's and Minecraft's own. A look turns them into its own units with the inverse of g.pose().
 *
 * <p>Read-only: nothing here changes how clicks work. The button state comes from the game's own button events
 * (under SDL, Minecraft's isLeftPressed() isn't reliable).
 */
public final class Pointer {
	private static boolean down;
	private static float downX;
	private static float downY;
	private static long downNanos;

	private Pointer() {
	}

	/** The cursor's x, in GUI pixels. */
	public static float x() {
		Minecraft mc = Minecraft.getInstance();
		return (float) mc.mouseHandler.getScaledXPos(mc.getWindow());
	}

	/** The cursor's y, in GUI pixels. */
	public static float y() {
		Minecraft mc = Minecraft.getInstance();
		return (float) mc.mouseHandler.getScaledYPos(mc.getWindow());
	}

	/** True while the left button is held. */
	public static boolean down() {
		return down;
	}

	/** Where the left button went down (GUI pixels); meaningful while {@link #down()}. */
	public static float downX() {
		return downX;
	}

	public static float downY() {
		return downY;
	}

	/** {@link System#nanoTime()} when the left button went down. */
	public static long downNanos() {
		return downNanos;
	}

	/** From Kairo's mouse hook: a button went down or up. Not for addons. */
	public static void onButton(int button, boolean pressed) {
		if (button != InputConstants.MOUSE_BUTTON_LEFT) {
			return;
		}
		if (pressed && !down) {
			downX = x();
			downY = y();
			downNanos = System.nanoTime();
		}
		down = pressed;
	}
}
