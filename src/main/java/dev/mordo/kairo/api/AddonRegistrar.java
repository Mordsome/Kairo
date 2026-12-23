package dev.mordo.kairo.api;

import dev.mordo.kairo.core.Module;
import dev.mordo.kairo.core.settings.Setting;

/**
 * The sockets an addon can plug into (version {@link Addons#API_VERSION}). Everything here only adds: an addon gets
 * its own entry next to Kairo's and next to other addons', so any set of addons works together.
 */
public interface AddonRegistrar {
	/** The version of these sockets this Kairo has. */
	int apiVersion();

	/** True in Kairo Void, false in Kairo. */
	boolean isVoid();

	/**
	 * Adds a look for the menus (panels, the ring's segments, the backdrop). The player picks one look at a time in
	 * Visuals; a look that has just been installed is picked for them once.
	 */
	void menuLook(MenuLook look);

	/**
	 * Adds a look for the HUD (the boxes behind HUD mods and Keystrokes' keys; since Kairo 0.4.0). A menu look and a
	 * HUD look with the same id are one theme in Look → Themes; a look that has just been installed is picked once.
	 */
	void hudLook(HudLook look);

	/**
	 * Adds a home menu: something Right Shift can open instead of the ring (since Kairo 0.4.0). The player picks it in
	 * Look → Ring and corners; one that has just been installed is picked for them once.
	 */
	void homeMenu(HomeMenu home);

	/**
	 * Adds a page of the addon's own (since Kairo 0.4.0): its name, its icon and the options in it. Since Kairo 0.5.0
	 * it is a page of Look, in both editions (the method keeps its name). Kairo saves the options with the player's
	 * settings.
	 */
	void visualsTab(String name, dev.mordo.kairo.gui.Icon icon, java.util.List<Setting<?>> settings);

	/**
	 * Adds a mod to the Mods list (a {@link Module}, or a {@link dev.mordo.kairo.hud.HudElement} for something on the
	 * HUD). Its id must be unique: start it with your addon's own id.
	 */
	void mod(Module mod);

	/**
	 * Gives one of your mods, or one of your Visuals tabs, a live 2D preview at the top of its settings (since Kairo
	 * 0.5.0; optional). {@code id} is the mod's id or the tab's name; the preview draws centred on (cx, cy), at most
	 * maxW × maxH. Kairo shows one preview at a time, only while it's on screen.
	 */
	default void preview(String id, dev.mordo.kairo.gui.Previewable preview) {
	}

	/**
	 * Gives one of your mods, or one of your Visuals tabs, a real picture as its preview (since Kairo 0.5.0; optional):
	 * {@code assets/kairo/pictures/addon/<your addon's id>/<id>.jpg} in your jar (a tab's name lower-cased, spaces as
	 * {@code _}), a 16:9 in-game JPEG, 1280 x 720 or
	 * 1920 x 1080, taken with the HUD hidden. This is the preview to give anything that changes the world or the screen;
	 * use {@link #scene} only for 3D things (a block, an item, the player). Does nothing if the picture isn't there.
	 */
	default void picture(String id) {
	}

	/**
	 * Gives one of your mods a live 3D preview (since Kairo 0.5.0; optional): a {@link dev.mordo.kairo.gui.preview.PreviewScene}
	 * on Kairo's turning stage, drawn by your own code. Made when first shown.
	 */
	default void scene(String modId, java.util.function.Supplier<? extends dev.mordo.kairo.gui.preview.PreviewScene> scene) {
	}

	/**
	 * Adds a background for the menus without a world (since Kairo 0.5.0; see {@link Backdrop}). The first one of an
	 * addon that has just been installed is picked once, if the player still has Kairo's own background.
	 */
	default void backdrop(Backdrop backdrop) {
	}

	/**
	 * Gives menus a background of their own (since Kairo 0.5.0): called with the menu on screen, returns the id of one
	 * of {@link #backgrounds()}, or null for the main menu's. One addon can do this at a time (the first one).
	 */
	default void backgroundFor(java.util.function.Function<net.minecraft.client.gui.screens.Screen, String> chooser) {
	}

	/** Puts backgrounds on Kairo's windows, the ring and Minecraft's in-world menus (since Kairo 0.5.0; the first addon that does). */
	default void menuBackdrops(MenuBackdrops backdrops) {
	}

	/** Every background there is now, for a chooser: Minecraft's (or Void's), the player's pictures and GIFs, addons'. */
	default java.util.List<dev.mordo.kairo.core.settings.Choice> backgrounds() {
		return java.util.List.of();
	}

	/**
	 * Kairo 0.4 only: turned on a part of plain Kairo that came with an addon ("animations" or "combat-effects"). Since
	 * 0.5.0 the code lives in the addon itself, so this does nothing but ask the player to update the old addon.
	 */
	@Deprecated
	void unlock(String feature);
}
