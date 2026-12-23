package dev.mordo.kairo.api;

import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Edition;
import dev.mordo.kairo.core.Module;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.core.SettingHolder;
import dev.mordo.kairo.core.settings.Choice;
import dev.mordo.kairo.core.settings.Setting;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModMetadata;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Loads Kairo addons (see {@link KairoAddon}) and keeps what they registered. An addon made for newer sockets than
 * this Kairo has, or not made for this edition, is skipped with a line in the log; one that throws while registering
 * is skipped too. Nothing an addon does here can stop Kairo from starting.
 */
public final class Addons {
	/** The version of the sockets in {@link AddonRegistrar}. Raised only when an addon made for the old one could break. */
	public static final int API_VERSION = 1;
	public static final String ENTRYPOINT = "kairo:addon";
	/** The chooser's value for "Kairo's own look". */
	public static final String DEFAULT_LOOK = "default";

	/** An addon that was loaded: for the About page and the log. */
	public record Loaded(String id, String name, String version) {
	}

	/** The saved options of one menu or HUD look. */
	private static final class LookSettings extends SettingHolder {
		LookSettings(String holderId, List<Setting<?>> settings) {
			super(holderId);
			for (Setting<?> setting : settings) {
				add(setting);
			}
		}
	}

	private static final List<Loaded> LOADED = new ArrayList<>();
	private static final Map<String, MenuLook> LOOKS = new LinkedHashMap<>();
	private static final Set<String> BROKEN = new LinkedHashSet<>();
	private static final Map<String, HudLook> HUD_LOOKS = new LinkedHashMap<>();
	/** Which addon (mod id) added each menu look and HUD look. */
	private static final Map<String, String> LOOK_OWNERS = new LinkedHashMap<>();
	private static final Set<String> BROKEN_HUD = new LinkedHashSet<>();
	private static final Map<String, HomeMenu> HOMES = new LinkedHashMap<>();
	private static final List<Tab> TABS = new ArrayList<>();

	/** A tab an addon added to Visuals. */
	public record Tab(String addon, String name, dev.mordo.kairo.gui.Icon icon, List<Setting<?>> settings) {
	}
	private static final Set<String> BROKEN_HOME = new LinkedHashSet<>();
	/** The chooser's value for "Kairo's ring". */
	public static final String RING = "ring";

	private Addons() {
	}

	/** Called once while Kairo starts: after its own mods are registered, before the settings are loaded. */
	public static void load() {
		List<EntrypointContainer<KairoAddon>> all = FabricLoader.getInstance().getEntrypointContainers(ENTRYPOINT, KairoAddon.class);
		// Addons that don't go together: one that lists another in "conflicts" wins, and the other stays off.
		Set<String> present = new LinkedHashSet<>();
		for (EntrypointContainer<KairoAddon> container : all) {
			present.add(addonId(container.getProvider().getMetadata().getId()));
		}
		java.util.Map<String, String> pushedOut = new java.util.LinkedHashMap<>();
		for (EntrypointContainer<KairoAddon> container : all) {
			ModMetadata meta = container.getProvider().getMetadata();
			CustomValue custom = meta.getCustomValue(ENTRYPOINT);
			if (custom != null && custom.getType() == CustomValue.CvType.OBJECT && custom.getAsObject().containsKey("conflicts")) {
				for (CustomValue other : custom.getAsObject().get("conflicts").getAsArray()) {
					String otherId = other.getAsString();
					if (present.contains(otherId) && !pushedOut.containsKey(addonId(meta.getId()))) {
						pushedOut.put(otherId, meta.getName());
					}
				}
			}
		}
		for (EntrypointContainer<KairoAddon> container : all) {
			ModMetadata meta = container.getProvider().getMetadata();
			String id = meta.getId();
			if (meta.containsCustomValue(dev.mordo.kairo.part.Parts.ENTRYPOINT)) {
				continue; // a part of Kairo (Animations, Combat Effects, Music): started by Parts, listed with the addons there
			}
			String winner = pushedOut.get(addonId(id));
			if (winner != null) {
				Kairo.LOGGER.warn("Addon {} doesn't go together with {}: not loaded (turn one of them off in the launcher)", meta.getName(), winner);
				continue;
			}
			try {
				int api = 1;
				List<String> editions = List.of("kairo", "void");
				CustomValue custom = meta.getCustomValue(ENTRYPOINT);
				if (custom != null && custom.getType() == CustomValue.CvType.OBJECT) {
					CustomValue.CvObject object = custom.getAsObject();
					if (object.containsKey("api")) {
						api = object.get("api").getAsNumber().intValue();
					}
					if (object.containsKey("editions")) {
						List<String> named = new ArrayList<>();
						for (CustomValue edition : object.get("editions").getAsArray()) {
							named.add(edition.getAsString());
						}
						editions = named;
					}
				}
				if (api > API_VERSION) {
					Kairo.LOGGER.warn("Addon {} needs a newer Kairo (addon sockets {}, this Kairo has {}): not loaded", id, api, API_VERSION);
					continue;
				}
				if (!editions.contains(Edition.isVoid() ? "void" : "kairo")) {
					Kairo.LOGGER.info("Addon {} isn't made for {}: not loaded", id, Edition.isVoid() ? "Kairo Void" : "Kairo");
					continue;
				}
				container.getEntrypoint().register(new Registrar(id));
				LOADED.add(new Loaded(id, meta.getName(), meta.getVersion().getFriendlyString()));
				Kairo.LOGGER.info("Addon loaded: {} {}", meta.getName(), meta.getVersion().getFriendlyString());
			} catch (Throwable t) {
				Kairo.LOGGER.error("Addon {} failed to load and was skipped", id, t);
			}
		}
	}

	/** Where a look comes from, for Look → Themes: "Themes addon", "Kairo 98 addon". */
	public static String sourceOf(String lookId) {
		String owner = LOOK_OWNERS.get(lookId);
		if (owner == null) {
			return "Addon";
		}
		for (Loaded loaded : LOADED) {
			if (loaded.id().equals(owner)) {
				String name = loaded.name().replaceFirst("(?i)^kairo addon:?\\s*", "").trim();
				return (name.isEmpty() ? addonId(owner) : name) + " addon";
			}
		}
		return addonId(owner) + " addon";
	}

	/** The mod id of the addon that added a look (for its picture), or null. */
	public static @org.jspecify.annotations.Nullable String ownerOf(String lookId) {
		return LOOK_OWNERS.get(lookId);
	}

	/** An addon's own id from its mod id ("kairo-addon-themes" is "themes"). */
	private static String addonId(String modId) {
		return modId.startsWith("kairo-addon-") ? modId.substring("kairo-addon-".length()) : modId;
	}

	/** Background ids from addons: "addon:custom-backgrounds/water". */
	public static final String BACKDROP = "addon:";

	private record OwnedBackdrop(String owner, Backdrop backdrop) {
	}

	private static final Map<String, OwnedBackdrop> BACKDROPS = new LinkedHashMap<>();
	private static final Set<String> BROKEN_BACKDROPS = new LinkedHashSet<>();
	private static java.util.function.@Nullable Function<net.minecraft.client.gui.screens.Screen, String> backgroundChooser;

	/** The backdrop with this background id, or null (its addon is gone, or it broke). */
	public static @Nullable Backdrop backdrop(String id) {
		OwnedBackdrop owned = BACKDROPS.get(id);
		return owned == null || BROKEN_BACKDROPS.contains(id) ? null : owned.backdrop();
	}

	/** The mod id of the addon a backdrop came with (its shader and picture are in that jar). */
	public static String backdropOwner(String id) {
		return BACKDROPS.get(id).owner();
	}

	/** Where a backdrop's picture for the picker is, in its addon's jar. */
	public static String backdropPicture(String id) {
		OwnedBackdrop owned = BACKDROPS.get(id);
		return owned == null ? "/none" : "/assets/" + owned.owner() + "/backdrops/" + owned.backdrop().id() + ".jpg";
	}

	/** A backdrop's colours for "Use wallpaper colours" (empty if it has none). */
	public static List<Integer> backdropColours(String id) {
		Backdrop backdrop = backdrop(id);
		List<Integer> colours = new ArrayList<>();
		if (backdrop != null) {
			try {
				for (int colour : backdrop.colours()) {
					colours.add(colour | 0xFF000000);
				}
			} catch (Throwable t) {
				backdropFailed(id, t);
			}
		}
		return colours;
	}

	/** A backdrop threw or couldn't be drawn: Kairo's own background takes over until the game is restarted. */
	public static void backdropFailed(String id, Throwable error) {
		if (BROKEN_BACKDROPS.add(id)) {
			Kairo.LOGGER.error("Background '{}' failed; using Kairo's own for now", id, error);
		}
	}

	/** What addons add to the background picker. */
	public static List<dev.mordo.kairo.render.background.Backgrounds.Entry> backdropEntries() {
		List<dev.mordo.kairo.render.background.Backgrounds.Entry> entries = new ArrayList<>();
		BACKDROPS.forEach((id, owned) -> {
			if (!BROKEN_BACKDROPS.contains(id)) {
				entries.add(new dev.mordo.kairo.render.background.Backgrounds.Entry(id, owned.backdrop().name(),
					dev.mordo.kairo.render.background.Backgrounds.Kind.ADDON, null));
			}
		});
		return entries;
	}

	/** The background an addon gives this menu, or null for the main menu's. */
	public static @Nullable String backgroundFor(net.minecraft.client.gui.screens.Screen screen) {
		var chooser = backgroundChooser;
		if (chooser == null) {
			return null;
		}
		try {
			return chooser.apply(screen);
		} catch (Throwable t) {
			backgroundChooser = null;
			Kairo.LOGGER.error("Choosing a menu's background failed; every menu has the main menu's now", t);
			return null;
		}
	}

	private static @Nullable MenuBackdrops menuBackdrops;

	/** Asks the addon that puts backgrounds on menus; null without one (or once it has failed). */
	public static <T> @Nullable T menuBackdrop(java.util.function.Function<MenuBackdrops, @Nullable T> question) {
		if (menuBackdrops == null) {
			return null;
		}
		try {
			return question.apply(menuBackdrops);
		} catch (Throwable t) {
			menuBackdrops = null;
			Kairo.LOGGER.error("Backgrounds on menus failed; the menus show the world again", t);
			return null;
		}
	}

	/** An addon with backgrounds was just installed: show its first one, if the player still has Kairo's own. */
	private static void pickNewBackdrop() {
		dev.mordo.kairo.core.settings.TextSetting setting = ClientSettings.INSTANCE.knownBackdrops;
		Set<String> known = new LinkedHashSet<>(Arrays.asList(setting.get().split(",")));
		known.remove("");
		var background = dev.mordo.kairo.core.MainMenuSettings.INSTANCE.background;
		for (Map.Entry<String, OwnedBackdrop> entry : BACKDROPS.entrySet()) {
			if (known.add(entry.getValue().owner()) && background.get().equals(background.getDefault())) {
				background.set(entry.getKey());
				Kairo.LOGGER.info("New background '{}' is now in use (change it in the main menu's settings)", entry.getKey());
			}
		}
		String now = String.join(",", known);
		if (!now.equals(setting.get())) {
			setting.set(now);
		}
	}

	private record Registrar(String addon) implements AddonRegistrar {
		@Override
		public void backdrop(Backdrop backdrop) {
			String id = backdrop.id();
			if (!id.matches("[a-z0-9][a-z0-9-]{0,39}") || !backdrop.shader().matches("[a-z0-9_]{1,60}")) {
				throw new IllegalArgumentException("Bad background id '" + id + "' from " + addon);
			}
			String key = BACKDROP + addonId(addon) + "/" + id;
			if (BACKDROPS.putIfAbsent(key, new OwnedBackdrop(addon, backdrop)) != null) {
				throw new IllegalStateException("Background '" + id + "' is already registered (" + addon + ")");
			}
			if (!backdrop.settings().isEmpty()) {
				ModuleManager.registerHolder(new LookSettings("addon_backdrop_" + addonId(addon) + "_" + id, backdrop.settings()));
			}
		}

		@Override
		public void backgroundFor(java.util.function.Function<net.minecraft.client.gui.screens.Screen, String> chooser) {
			if (backgroundChooser == null) {
				backgroundChooser = chooser;
			} else {
				Kairo.LOGGER.warn("Addon {}: another addon already chooses the menus' backgrounds", addon);
			}
		}

		@Override
		public void menuBackdrops(MenuBackdrops backdrops) {
			if (menuBackdrops == null) {
				menuBackdrops = backdrops;
			} else {
				Kairo.LOGGER.warn("Addon {}: another addon already puts backgrounds on menus", addon);
			}
		}

		@Override
		public List<Choice> backgrounds() {
			List<Choice> choices = new ArrayList<>();
			for (var entry : dev.mordo.kairo.render.background.Backgrounds.list()) {
				if (entry.kind() != dev.mordo.kairo.render.background.Backgrounds.Kind.CUBE) {
					choices.add(new Choice(entry.id(), entry.label(), entry.path() != null ? "Your pictures" : entry.id().startsWith(BACKDROP) ? "Addons" : ""));
				}
			}
			return choices;
		}

		@Override
		public int apiVersion() {
			return API_VERSION;
		}

		@Override
		public boolean isVoid() {
			return Edition.isVoid();
		}

		@Override
		public void menuLook(MenuLook look) {
			String id = look.id();
			if (!id.matches("[a-z0-9][a-z0-9-]{0,39}") || id.equals(DEFAULT_LOOK)) {
				throw new IllegalArgumentException("Bad menu look id '" + id + "' from " + addon);
			}
			if (LOOKS.putIfAbsent(id, look) != null) {
				throw new IllegalStateException("Menu look '" + id + "' is already registered (" + addon + ")");
			}
			LOOK_OWNERS.putIfAbsent(id, addon);
			// One theme can be both a menu look and a HUD look (the same object): its options are saved once.
			if (!look.settings().isEmpty() && HUD_LOOKS.get(id) != look) {
				ModuleManager.registerHolder(new LookSettings("addon_look_" + id, look.settings()));
			}
		}

		@Override
		public void hudLook(HudLook look) {
			String id = look.id();
			if (!id.matches("[a-z0-9][a-z0-9-]{0,39}") || id.equals(DEFAULT_LOOK)) {
				throw new IllegalArgumentException("Bad HUD look id '" + id + "' from " + addon);
			}
			if (HUD_LOOKS.putIfAbsent(id, look) != null) {
				throw new IllegalStateException("HUD look '" + id + "' is already registered (" + addon + ")");
			}
			LOOK_OWNERS.putIfAbsent(id, addon);
			if (!look.settings().isEmpty() && LOOKS.get(id) != look) {
				ModuleManager.registerHolder(new LookSettings("addon_hud_look_" + id, look.settings()));
			}
		}

		@Override
		public void homeMenu(HomeMenu home) {
			String id = home.id();
			if (!id.matches("[a-z0-9][a-z0-9-]{0,39}") || id.equals(RING)) {
				throw new IllegalArgumentException("Bad home menu id '" + id + "' from " + addon);
			}
			if (HOMES.putIfAbsent(id, home) != null) {
				throw new IllegalStateException("Home menu '" + id + "' is already registered (" + addon + ")");
			}
			if (!home.settings().isEmpty()) {
				ModuleManager.registerHolder(new LookSettings("addon_home_" + id, home.settings()));
			}
		}

		@Override
		public void visualsTab(String name, dev.mordo.kairo.gui.Icon icon, List<Setting<?>> settings) {
			if (name == null || name.isBlank() || name.length() > 30) {
				throw new IllegalArgumentException("Bad Visuals tab name from " + addon);
			}
			List<Setting<?>> copy = List.copyOf(settings);
			TABS.add(new Tab(addon, name, icon == null ? dev.mordo.kairo.gui.Icon.SPARKLE : icon, copy));
			ModuleManager.registerHolder(new LookSettings("addon_tab_" + addonId(addon) + "_" + TABS.size(), copy));
		}

		@Override
		public void mod(Module mod) {
			ModuleManager.register(mod);
		}

		@Override
		public void preview(String id, dev.mordo.kairo.gui.Previewable preview) {
			if (id == null || preview == null) {
				throw new IllegalArgumentException("Bad preview from " + addon);
			}
			PREVIEWS.put(id, new Guarded(addon, preview));
			dev.mordo.kairo.gui.preview.ModPreviews.registerFlat(id, PREVIEWS.get(id));
		}

		@Override
		public void picture(String id) {
			if (id == null || id.isBlank() || id.length() > 60 || id.contains("/") || id.contains("\\") || id.contains("..")) {
				throw new IllegalArgumentException("Bad picture id from " + addon);
			}
			// A tab's name is lower-cased with _ for spaces: "My Tab" → my_tab.jpg.
			String key = dev.mordo.kairo.gui.pictures.Pictures.key("addon/" + addonId(addon), id);
			if (!dev.mordo.kairo.gui.pictures.Pictures.exists(key)) {
				Kairo.LOGGER.warn("Addon {} gave {} a picture, but assets/kairo/pictures/{}.jpg isn't in its jar", addon, id, key);
				return;
			}
			preview(id, new dev.mordo.kairo.gui.pictures.PicturePreview(key));
		}

		@Override
		public void scene(String modId, java.util.function.Supplier<? extends dev.mordo.kairo.gui.preview.PreviewScene> scene) {
			if (modId == null || scene == null) {
				throw new IllegalArgumentException("Bad preview scene from " + addon);
			}
			dev.mordo.kairo.gui.preview.ModPreviews.register(modId, scene::get);
		}

		@Override
		public void unlock(String feature) {
			Features.unlock(feature);
		}
	}

	/**
	 * Called once the settings are loaded: a look seen for the first time (its addon was just installed) becomes the
	 * menu look (or HUD look), unless the player already picked another one. After that the choice is theirs.
	 */
	public static void afterSettingsLoaded() {
		ClientSettings settings = ClientSettings.INSTANCE;
		pickNew(LOOKS.keySet(), settings.knownMenuLooks, settings.menuLook, "menu look");
		pickNew(HUD_LOOKS.keySet(), settings.knownHudLooks, settings.hudLook, "HUD look");
		pickNew(HOMES.keySet(), settings.knownHomeMenus, settings.homeMenu, "home menu");
		pickNewBackdrop();
	}

	private static void pickNew(Set<String> ids, dev.mordo.kairo.core.settings.TextSetting knownSetting,
								dev.mordo.kairo.core.settings.ChoiceSetting chosen, String what) {
		Set<String> known = new LinkedHashSet<>(Arrays.asList(knownSetting.get().split(",")));
		known.remove("");
		boolean changed = false;
		for (String id : ids) {
			if (known.add(id)) {
				changed = true;
				// Picked once, unless the player chose something else that is still there.
				if (chosen.get().equals(chosen.getDefault()) || !ids.contains(chosen.get())) {
					chosen.set(id);
					Kairo.LOGGER.info("New {} '{}' is now in use (change it in Look)", what, id);
				}
			}
		}
		if (changed) {
			knownSetting.set(String.join(",", known));
		}
	}

	public static List<Loaded> loaded() {
		return Collections.unmodifiableList(LOADED);
	}

	public static boolean hasMenuLooks() {
		return !LOOKS.isEmpty();
	}

	/** The chooser's options: Kairo's own look first, then every look addons added. */
	public static List<Choice> menuLookChoices() {
		List<Choice> choices = new ArrayList<>();
		choices.add(new Choice(DEFAULT_LOOK, Edition.isVoid() ? "Kairo Void (flat)" : "Kairo (glass)", ""));
		for (MenuLook look : LOOKS.values()) {
			choices.add(new Choice(look.id(), look.name(), "Addons"));
		}
		return choices;
	}

	/** The options of the look in use (empty for Kairo's own). */
	public static List<Setting<?>> menuLookSettings() {
		List<Setting<?>> all = new ArrayList<>();
		for (MenuLook look : LOOKS.values()) {
			for (Setting<?> setting : look.settings()) {
				all.add(setting);
			}
		}
		return all;
	}

	/** The look to draw menus with, or null for Kairo's own (also when the chosen one's addon is gone or broke). */
	public static @Nullable MenuLook activeLook() {
		// The first start always wears Kairo's own look; everything after it follows the chosen one.
		if (LOOKS.isEmpty() || dev.mordo.kairo.gui.welcome.FirstStart.isRunning()) {
			return null;
		}
		String id = ClientSettings.INSTANCE.menuLook.get();
		if (id.equals(DEFAULT_LOOK) || BROKEN.contains(id)) {
			return null;
		}
		return LOOKS.get(id);
	}

	/** A look threw while drawing: Kairo's own look takes over until the game is restarted. */
	public static void lookFailed(MenuLook look, Throwable error) {
		if (BROKEN.add(look.id())) {
			Kairo.LOGGER.error("Menu look '{}' failed while drawing; using Kairo's own look for now", look.id(), error);
		}
	}

	/** Every menu look addons added, in the order they were added. */
	public static List<MenuLook> menuLooks() {
		return List.copyOf(LOOKS.values());
	}

	/** Every HUD look addons added, in the order they were added. */
	public static List<HudLook> hudLooks() {
		return List.copyOf(HUD_LOOKS.values());
	}

	public static boolean hasHudLooks() {
		return !HUD_LOOKS.isEmpty();
	}

	/** The HUD look chooser's options: Kairo's own look first, then every HUD look addons added. */
	public static List<Choice> hudLookChoices() {
		List<Choice> choices = new ArrayList<>();
		choices.add(new Choice(DEFAULT_LOOK, Edition.isVoid() ? "Kairo Void (HUD style)" : "Kairo (plain)", ""));
		for (HudLook look : HUD_LOOKS.values()) {
			choices.add(new Choice(look.id(), look.name(), "Addons"));
		}
		return choices;
	}

	/** The options of every HUD look (each look shows its own only while it is in use). */
	public static List<Setting<?>> hudLookSettings() {
		List<Setting<?>> all = new ArrayList<>();
		for (HudLook look : HUD_LOOKS.values()) {
			if (LOOKS.get(look.id()) != look) {
				// A theme that is also a menu look already has its options in menuLookSettings().
				all.addAll(look.settings());
			}
		}
		return all;
	}

	/** The look to draw HUD boxes with, or null for Kairo's own (also when the chosen one's addon is gone or broke). */
	public static @Nullable HudLook activeHudLook() {
		if (HUD_LOOKS.isEmpty()) {
			return null;
		}
		String id = ClientSettings.INSTANCE.hudLook.get();
		if (id.equals(DEFAULT_LOOK) || BROKEN_HUD.contains(id)) {
			return null;
		}
		return HUD_LOOKS.get(id);
	}

	/** True while the menu look in use wants controls to act on release (MenuLook.clickOnRelease). */
	public static boolean clickOnRelease() {
		MenuLook look = activeLook();
		if (look == null) {
			return false;
		}
		try {
			return look.clickOnRelease();
		} catch (Throwable t) {
			lookFailed(look, t);
			return false;
		}
	}

	/** A HUD look threw while drawing: Kairo's own look takes over until the game is restarted. */
	public static void hudLookFailed(HudLook look, Throwable error) {
		if (BROKEN_HUD.add(look.id())) {
			Kairo.LOGGER.error("HUD look '{}' failed while drawing; using Kairo's own look for now", look.id(), error);
		}
	}

	private static final java.util.Map<String, dev.mordo.kairo.gui.Previewable> PREVIEWS = new java.util.HashMap<>();

	/** An addon's preview: one that throws is turned off (and logged once) instead of breaking the menu. */
	private static final class Guarded implements dev.mordo.kairo.gui.Previewable {
		private final String addon;
		private final dev.mordo.kairo.gui.Previewable inner;
		private boolean failed;

		Guarded(String addon, dev.mordo.kairo.gui.Previewable inner) {
			this.addon = addon;
			this.inner = inner;
		}

		@Override
		public void drawPreview(net.minecraft.client.gui.GuiGraphicsExtractor g, float cx, float cy, float maxW, float maxH, float unit) {
			if (failed) {
				return;
			}
			try {
				inner.drawPreview(g, cx, cy, maxW, maxH, unit);
			} catch (Throwable t) {
				failed = true;
				Kairo.LOGGER.error("A preview from addon {} failed; it's hidden now", addon, t);
			}
		}

		@Override
		public float previewHeight() {
			return inner.previewHeight();
		}

		@Override
		public String previewLabel() {
			return inner.previewLabel();
		}
	}

	/** The preview an addon gave its Visuals tab (by the tab's name), or null. */
	public static dev.mordo.kairo.gui.@org.jspecify.annotations.Nullable Previewable tabPreview(String name) {
		return PREVIEWS.get(name);
	}

	/** The Visuals tabs addons added, in the order they were added. */
	public static List<Tab> visualsTabs() {
		return java.util.Collections.unmodifiableList(TABS);
	}

	public static boolean hasHomeMenus() {
		return !HOMES.isEmpty();
	}

	/** The "Right Shift opens" chooser: Kairo's ring first, then every home menu addons added. */
	public static List<Choice> homeMenuChoices() {
		List<Choice> choices = new ArrayList<>();
		choices.add(new Choice(RING, "The ring", ""));
		for (HomeMenu home : HOMES.values()) {
			choices.add(new Choice(home.id(), home.name(), "Addons"));
		}
		return choices;
	}

	/** The options of every home menu (each shows its own while it is in use, if it says so). */
	public static List<Setting<?>> homeMenuSettings() {
		List<Setting<?>> all = new ArrayList<>();
		for (HomeMenu home : HOMES.values()) {
			all.addAll(home.settings());
		}
		return all;
	}

	/** The home menu Right Shift opens, or null for the ring (also when the chosen one's addon is gone or broke). */
	public static @Nullable HomeMenu activeHomeMenu() {
		if (HOMES.isEmpty()) {
			return null;
		}
		String id = ClientSettings.INSTANCE.homeMenu.get();
		if (id.equals(RING) || BROKEN_HOME.contains(id)) {
			return null;
		}
		return HOMES.get(id);
	}

	/** A home menu threw: the ring takes over until the game is restarted. */
	public static void homeMenuFailed(HomeMenu home, Throwable error) {
		if (BROKEN_HOME.add(home.id())) {
			Kairo.LOGGER.error("Home menu '{}' failed; using the ring for now", home.id(), error);
		}
	}
}
