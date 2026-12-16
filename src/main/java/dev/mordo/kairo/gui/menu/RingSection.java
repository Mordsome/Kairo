package dev.mordo.kairo.gui.menu;

import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.PvpMode;
import dev.mordo.kairo.gui.Icon;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Everything the ring screen can show. Each section has one spot (see {@link RingCorners}): on the ring (in this
 * order, clockwise from the top), in a corner of the ring screen, or hidden. Chosen in Look → Ring and corners.
 */
public enum RingSection {
	MODS("Mods", Icon.GRID, "OPEN", "Toggle features and tune each one"),
	SETTINGS("Settings", Icon.SLIDERS, "OPEN", "Keybinds, profiles and client options"),
	PVP("PvP Mode", Icon.SWORD, "CLICK TO TOGGLE", null),
	VISUALS("Visuals", Icon.SPARKLE, "OPEN", "Effects, animations, theme and glass"),
	LAYOUT("Layout", Icon.LAYOUT, "EDIT", "Drag your HUD around, snaps to edges"),
	COSMETICS("Cosmetics", Icon.HANGER, "WARDROBE", "Capes, wings, hats, trails and emotes"),
	WAYPOINTS("Waypoints", Icon.PIN, "OPEN", "Your saved places, with beams and distance"),
	EMOTES("Emotes", Icon.SMILE, "PICK ONE", "Backflips, sitting, dancing and more"),
	PVP_OPTIONS("PvP options", Icon.SHIELD, "OPEN", "What changes when PvP mode is on"),
	SCREENSHOTS("Screenshots", Icon.CAMERA, "OPEN", "Your screenshots, with favourites"),
	/** Kairo Void only: every visual on or off at once. */
	EFFECTS("Effects", Icon.EYE, "CLICK TO TOGGLE", null),
	/** 0.5.0: how Kairo looks (themes, colours, the ring, menus and the HUD). */
	LOOK("Look", Icon.PALETTE, "OPEN", "Themes, colours, ring, menus and HUD"),
	/** 0.5.0: Settings, on its Profiles tab. */
	PROFILES("Profiles", Icon.USER, "OPEN", "Save and load whole setups");

	/** The ring a new player gets (0.5.0): Look takes Settings' place, which moves to a corner. */
	public static final String DEFAULT = dev.mordo.kairo.core.Edition.isVoid()
		? "MODS,LOOK,PVP,EFFECTS,VISUALS,LAYOUT,COSMETICS" : "MODS,LOOK,PVP,VISUALS,LAYOUT,COSMETICS";
	/** The default ring before 0.5.0: a profile that still has it gets the new default (see ConfigMigrator). */
	public static final String OLD_DEFAULT = dev.mordo.kairo.core.Edition.isVoid()
		? "MODS,SETTINGS,PVP,EFFECTS,VISUALS,LAYOUT,COSMETICS" : "MODS,SETTINGS,PVP,VISUALS,LAYOUT,COSMETICS";

	/** Whether this edition has the section at all. */
	public boolean available() {
		return this != EFFECTS || dev.mordo.kairo.core.Edition.isVoid();
	}
	public static final int MIN = 3;
	public static final int MAX = 8;

	public final String title;
	public final Icon icon;
	final String kicker;
	private final String description;

	private static String cachedFrom = "";
	private static RingSection[] cached = values();

	RingSection(String title, Icon icon, String kicker, String description) {
		this.title = title;
		this.icon = icon;
		this.kicker = kicker;
		this.description = description;
	}

	public String description() {
		if (this == EFFECTS) {
			return dev.mordo.kairo.render.Visuals.on()
				? "Every visual is on. Click for plain Minecraft."
				: "Visuals are off. Click to bring them all back.";
		}
		if (this == PVP) {
			return PvpMode.isActive()
				? "Calmer visuals for fighting. Right-click for PvP options."
				: "Normal visuals. Click to go PvP, right-click for options.";
		}
		if (this == VISUALS) {
			return dev.mordo.kairo.core.Edition.isVoid() ? "Combat effects, sky, animations and quality" : "Effects and animations in your world";
		}
		return description;
	}

	/** The segments the ring shows now, in order (from the saved list; unknown names are skipped). */
	public static RingSection[] active() {
		String saved = ClientSettings.INSTANCE.ringSegments.get();
		if (!saved.equals(cachedFrom)) {
			List<RingSection> list = new ArrayList<>();
			for (String name : saved.split(",")) {
				try {
					RingSection s = valueOf(name.trim().toUpperCase(Locale.ROOT));
					if (!list.contains(s) && s.available()) {
						list.add(s);
					}
				} catch (IllegalArgumentException ignored) {
					// a removed section
				}
			}
			if (list.size() < MIN) {
				list.clear();
				for (String name : DEFAULT.split(",")) {
					list.add(valueOf(name));
				}
			}
			cached = list.toArray(new RingSection[0]);
			cachedFrom = saved;
		}
		return cached;
	}

	public static boolean isShown(RingSection section) {
		for (RingSection s : active()) {
			if (s == section) {
				return true;
			}
		}
		return false;
	}

	/** Saves {@code list} as the ring's order. */
	static void save(List<RingSection> list) {
		StringBuilder sb = new StringBuilder();
		for (RingSection s : list) {
			if (!sb.isEmpty()) {
				sb.append(',');
			}
			sb.append(s.name());
		}
		ClientSettings.INSTANCE.ringSegments.set(sb.toString());
	}

	/** True for the sections that switch something instead of opening a page (PvP mode, Kairo Void's Effects). */
	public boolean isAction() {
		return this == PVP || this == EFFECTS;
	}

	/** For an action: whether it is on now. */
	public boolean isOn() {
		return this == PVP ? PvpMode.isActive() : this == EFFECTS && dev.mordo.kairo.render.Visuals.on();
	}

	/** Does what the section does, from {@code menu}: opens its page, switches its action, or leaves for its screen. */
	public void open(MenuScreen menu) {
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		switch (this) {
			case PVP -> PvpMode.toggle();
			case EFFECTS -> dev.mordo.kairo.render.Visuals.toggle();
			case MODS -> menu.navigate(menu.mods());
			case SETTINGS -> menu.navigate(menu.settings());
			case VISUALS -> menu.navigate(menu.visualsPage());
			case COSMETICS -> menu.navigate(menu.cosmetics());
			case PVP_OPTIONS -> menu.navigate(menu.pvp());
			case SCREENSHOTS -> menu.navigate(menu.screenshots());
			case LOOK -> menu.navigate(menu.look());
			case PROFILES -> {
				menu.settings().showProfiles();
				menu.navigate(menu.settings());
			}
			case LAYOUT -> {
				if (mc.player == null) {
					dev.mordo.kairo.gui.Toasts.show("Join a world to edit the HUD layout", dev.mordo.kairo.gui.Theme.accent());
				} else {
					menu.close(new dev.mordo.kairo.gui.layout.LayoutScreen());
				}
			}
			case WAYPOINTS -> {
				if (mc.player == null) {
					dev.mordo.kairo.gui.Toasts.show("Join a world to see your waypoints", dev.mordo.kairo.gui.Theme.accent());
				} else {
					menu.close(new dev.mordo.kairo.mods.waypoints.WaypointsScreen(null));
				}
			}
			case EMOTES -> {
				if (mc.player == null) {
					dev.mordo.kairo.gui.Toasts.show("Join a world to emote", dev.mordo.kairo.gui.Theme.accent());
				} else {
					menu.close(new dev.mordo.kairo.cosmetics.EmoteWheelScreen());
				}
			}
		}
	}
}
