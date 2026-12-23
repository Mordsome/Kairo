package dev.mordo.kairo.api;

import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

/**
 * Backgrounds on menus that normally show the world behind them (since Kairo 0.5.0): Kairo's own windows, the ring, and
 * Minecraft's menus while you play. Added with {@link AddonRegistrar#menuBackdrops}. Every method returns the id of one of
 * {@link AddonRegistrar#backgrounds()}, {@link #MAIN}, or null for nothing.
 */
public interface MenuBackdrops {
	/** The background the player picked for the main menu. */
	String MAIN = "main";

	/** For a page of Kairo's menu: ring, mods, cosmetics, look, visuals, settings, pvp, screenshots. */
	@Nullable String page(String page);

	/** For a menu of Minecraft's while you are in a world. */
	default @Nullable String inWorld(Screen screen) {
		return null;
	}

	/** Kairo's windows: false draws it on the window itself, true fills the screen behind it. */
	default boolean wholeScreen() {
		return false;
	}

	/** How clearly it shows through a window, from 0 to 1. */
	default float clearness() {
		return 0.5f;
	}
}
