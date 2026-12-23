package dev.mordo.kairo.gui;

import java.util.function.Consumer;

/** Opens Kairo's own pages in the system browser, only when a button is clicked. Never any other address. */
public final class Links {
	private static final String HOME = "https://github.com/Mordsome/";
	public static final String ADDONS = HOME + "KairoAddons";

	/** What opens an address; the game tests put their own here, so no browser pops up. */
	public static Consumer<String> opener = org.lwjgl.sdl.SDLMisc::SDL_OpenURL;

	private Links() {
	}

	public static void open(String url) {
		if (!url.startsWith(HOME)) {
			return;
		}
		try {
			opener.accept(url);
		} catch (Throwable t) {
			Toasts.show(url, Theme.accent()); // no browser: at least the address
		}
	}
}
