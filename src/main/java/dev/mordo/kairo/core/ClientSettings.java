package dev.mordo.kairo.core;

import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.ColorSetting;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.core.settings.SliderSetting;

/** Client-wide look and feel (mostly Look in the ring). Saved in the profile under "client". */
public final class ClientSettings extends SettingHolder {
	public static final ClientSettings INSTANCE = new ClientSettings();

	public final ColorSetting accent = add(new ColorSetting("accent", "Accent colour", Edition.isVoid() ? 0xFFB07BFF : 0xFF7FD8FF, false).asAccent()
		.<ColorSetting>visibleWhen(this::accentShown));
	public final ColorSetting pvpAccent = add(new ColorSetting("pvp_accent", "PvP accent colour", 0xFFFF9A52, false).asAccent()
		.<ColorSetting>visibleWhen(this::accentShown));
	/** Off: menus are white and grey, and mod colours that were only the accent are white. Your colours are kept. */
	public final BooleanSetting accentOn = add(new BooleanSetting("accent_on", "Use an accent colour", true)
		.description("Off: the menus are plain white and grey, and mods that only used your accent turn white on black. Colours you gave a mod yourself stay"));
	public final BooleanSetting accentEverywhere = add(new BooleanSetting("accent_everywhere", "Accent on every mod", false)
		.description("Every mod colour (crosshair, outlines, keystrokes...) uses your accent, even ones you picked yourself")
		.visibleWhen(this::accentShown));

	// ---- wallpaper colours and theme tints (Look → Colour) ----

	/** The accent follows the main menu background's colours (see WallpaperColors). */
	public final BooleanSetting wallpaperColors = add(new BooleanSetting("wallpaper_colors", "Use wallpaper colours", false)
		.description("Your theme colour comes from your main menu background and changes with it. The swatches above pick which one")
		.visibleWhen(this::accentShown));
	/** Which swatch the theme follows (0 = the wallpaper's main colour). */
	public final SliderSetting wallpaperSwatch = add(new SliderSetting("wallpaper_swatch", "Wallpaper swatch", 0, 0, 5, 1)
		.<SliderSetting>hidden());
	/** The background whose colour was applied last, so a colour picked by hand stays until the background changes. */
	public final dev.mordo.kairo.core.settings.TextSetting wallpaperSource = add(new dev.mordo.kairo.core.settings.TextSetting(
		"wallpaper_source", "Wallpaper colours taken from", "", 200).<dev.mordo.kairo.core.settings.TextSetting>hidden());
	public final BooleanSetting tintBackgrounds = add(new BooleanSetting("tint_backgrounds", "Tint backgrounds", true)
		.description("Panels, menus and popups take a dark tone of your theme colour instead of neutral grey")
		.visibleWhen(this::accentShown));
	public final SliderSetting backgroundTint = add(new SliderSetting("background_tint", "Background tint", 0.6, 0.1, 1.0, 0.05).percent()
		.description("How much of your colour the dark backgrounds take")
		.visibleWhen(() -> accentShown() && tintBackgrounds.isOn()));
	public final BooleanSetting tintText = add(new BooleanSetting("tint_text", "Tint text", true)
		.description("Text takes a very light tint of your colour, secondary text a softer one. It always stays readable")
		.visibleWhen(this::accentShown));
	public final SliderSetting textTint = add(new SliderSetting("text_tint", "Text tint", 0.5, 0.1, 1.0, 0.05).percent()
		.description("How much of your colour the text takes")
		.visibleWhen(() -> accentShown() && tintText.isOn()));

	/** rgba(12,16,24,0.44) */
	public final ColorSetting glassTint = add(new ColorSetting("glass_tint", "Glass tint", 0x700C1018).themeBackground());
	public final SliderSetting blurStrength = add(new SliderSetting("blur_strength", "Blur strength", 1.0, 0.0, 2.0, 0.05)
		.percent()
		.description("How strongly menus blur the world behind them"));
	public final SliderSetting backgroundDim = add(new SliderSetting("background_dim", "Background dim", 0.30, 0.0, 0.8, 0.01)
		.percent());
	public final SliderSetting animationSpeed = add(new SliderSetting("animation_speed", "Animation speed", 1.0, 0.5, 2.0, 0.05)
		.multiplier());
	public final BooleanSetting reduceMotion = add(new BooleanSetting("reduce_motion", "Reduce motion", false)
		.description("Fades only: no scaling, sliding or rotating"));
	/** Safety: tones down every flash (explosions, hits, lightning, the totem blast, the low-health beat). */
	public final BooleanSetting reduceFlashing = add(new BooleanSetting("reduce_flashing", "Fewer flashes", false)
		.description("Tones down flashing effects: explosion and hit flashes, lightning, the totem blast and the low-health beat"));
	public final BooleanSetting customFonts = add(new BooleanSetting("custom_fonts", "Client fonts", true)
		.description("Use Outfit and JetBrains Mono instead of the Minecraft font"));

	/** The font of every Kairo menu (0.5.0; Minecraft is what "Client fonts" off was). */
	public enum MenuFont implements EnumSetting.Labeled {
		OUTFIT("Outfit"),
		MINECRAFT("Minecraft"),
		MONO("JetBrains Mono"),
		PIXELIFY("Pixelify");

		private final String label;

		MenuFont(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<MenuFont> menuFont = add(new EnumSetting<>("menu_font", "Font", MenuFont.OUTFIT)
		.description("The font of every Kairo menu"));

	// ---- Look → Menus: panels (0.5.0) ----

	public enum PanelStyle implements EnumSetting.Labeled {
		GLASS("Glass"),
		SOLID("Solid"),
		FLAT("Flat dark");

		private final String label;

		PanelStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public enum PanelBorder implements EnumSetting.Labeled {
		NONE("None"),
		THIN("Thin"),
		GLOW("Glow");

		private final String label;

		PanelBorder(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	/** Glass is Kairo's look, Flat dark Kairo Void's; the edition only picks the default. */
	public final EnumSetting<PanelStyle> panelStyle = add(new EnumSetting<>("panel_style", "Panels",
		Edition.isVoid() ? PanelStyle.FLAT : PanelStyle.GLASS)
		.description("Glass blurs the world behind, Solid is an opaque panel, Flat dark is plain and dark"));
	/** How round the big panels are; smaller panels follow in step. */
	public final SliderSetting panelRadius = add(new SliderSetting("panel_radius", "Corners", 28, 0, 40, 1).unit("px")
		.description("How round the panels' corners are"));
	public final EnumSetting<PanelBorder> panelBorder = add(new EnumSetting<>("panel_border", "Borders", PanelBorder.THIN)
		.description("A line round the panels, or a soft glow in your colour"));

	// ---- Look → Ring and corners (0.5.0) ----

	public enum RingStyle implements EnumSetting.Labeled {
		GLASS("Glass"),
		FLAT("Flat"),
		OUTLINE("Outline");

		private final String label;

		RingStyle(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<RingStyle> ringStyle = add(new EnumSetting<RingStyle>("ring_style", "Ring style",
		Edition.isVoid() ? RingStyle.FLAT : RingStyle.GLASS) {
		@Override
		public String descriptionText() {
			// An addon's look draws the ring its own way, so this waits until a Kairo theme is back.
			dev.mordo.kairo.api.MenuLook look = dev.mordo.kairo.api.Addons.activeLook();
			return look == null ? super.descriptionText() : "Comes from your theme (" + look.name() + ") while you use it";
		}
	}.description("How the ring's segments are drawn"));
	public final BooleanSetting cornerBackgrounds = add(new BooleanSetting("corner_backgrounds", "Backgrounds", true)
		.description("Off: just text on the world"));
	public final BooleanSetting cornerIcons = add(new BooleanSetting("corner_icons", "Icons", true)
		.description("A small icon before the name"));

	// ---- Look → Themes (0.5.0) ----

	/** The theme in use (see dev.mordo.kairo.gui.look.Themes); empty until it's worked out from your settings. */
	public final dev.mordo.kairo.core.settings.TextSetting lookTheme = add(new dev.mordo.kairo.core.settings.TextSetting("look_theme",
		"Theme", "", 200).<dev.mordo.kairo.core.settings.TextSetting>hidden());
	/** Your changes to each theme, kept so switching away and back brings them back. */
	public final dev.mordo.kairo.core.settings.TextSetting themeEdits = add(new dev.mordo.kairo.core.settings.TextSetting("theme_edits",
		"Theme edits", "", 60000).<dev.mordo.kairo.core.settings.TextSetting>hidden());

	public enum HudFont implements EnumSetting.Labeled {
		MINECRAFT("Minecraft"),
		CLIENT("Outfit");

		private final String label;

		HudFont(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<HudFont> hudFont = add(new EnumSetting<>("hud_font", "HUD font", HudFont.MINECRAFT)
		.description("Font for HUD mods like Keystrokes and Coordinates"));

	public final SliderSetting menuSounds = add(new SliderSetting("menu_sounds", "Menu sounds", 0.6, 0.0, 1.0, 0.05).percent()
		.description("Soft clicks and swooshes in the client's menus (0% = off)"));
	public final BooleanSetting customMainMenu = add(new BooleanSetting("custom_main_menu", "Client main menu", true)
		.description("Kairo's title screen, worlds and servers screens"));
	public final BooleanSetting restyleMenus = add(new BooleanSetting("restyle_menus", "Restyle other menus", true)
		.description("Rounded buttons and the glass backdrop in Minecraft's own menus"));

	/** How the Mods panel shows mods (the switcher next to its search box). */
	public enum ModsLayout implements EnumSetting.Labeled {
		CARDS("Cards"),
		LARGE("Large tiles"),
		LIST("List"),
		TINY("Tiny tiles");

		private final String label;

		ModsLayout(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	public final EnumSetting<ModsLayout> modsLayout = add(new EnumSetting<>("mods_layout", "Mods layout", ModsLayout.CARDS)
		.<EnumSetting<ModsLayout>>hidden());

	// ---- buttons (Look → Menus → Buttons) ----

	public enum ClickEffect implements EnumSetting.Labeled {
		NONE("None"),
		RIPPLE("Ripple"),
		POP("Pop"),
		SHINE("Shine"),
		RAINBOW("Rainbow"),
		SPARKS("Sparks"),
		SHOCKWAVE("Shockwave"),
		CONFETTI("Confetti");

		private final String label;

		ClickEffect(String label) {
			this.label = label;
		}

		@Override
		public String label() {
			return label;
		}
	}

	// Sizes (see UiScaling).
	public final SliderSetting menuScale = add(new SliderSetting("menu_scale", "Menu size", 0.85, 0.6, 1.3, 0.05).percent()
		.description("How big the ring menu, its panels and the emote wheel are"));
	public final BooleanSetting menusFollowGuiScale = add(new BooleanSetting("menus_follow_gui_scale", "Follow GUI Scale", true)
		.description("Kairo's menus also get smaller when Minecraft's GUI Scale (Video Settings) is set below its biggest, like Minecraft's own menus. They never get too small to read"));
	/** 0.5.0: Mods, Visuals, Look and the other pages fill the screen instead of being a window in the middle. */
	public final BooleanSetting fullScreenMenus = add(new BooleanSetting("full_screen_menus", "Full screen menus", false)
		.description("Mods, Look, Settings and the other pages fill the whole screen instead of a window in the middle"));
	public final SliderSetting mainMenuScale = add(new SliderSetting("main_menu_scale", "Main menu size", 1.0, 0.6, 1.3, 0.05).percent()
		.description("How big Kairo's main menu and the worlds and servers screens are"));
	public final SliderSetting hudScale = add(new SliderSetting("hud_scale", "HUD size", 1.3, 0.5, 2.0, 0.05).percent()
		.description("The whole HUD together: every mod and the space between them grow evenly, so nothing runs into anything. Also in the layout editor"));

	public final SliderSetting buttonRadius = add(new SliderSetting("button_radius", "Corner radius", 5, 0, 10, 0.5).unit("px")
		.description("0 = square corners; also used by text fields and sliders"));
	/** 0.5.0: fully round ends (Look → Menus → Buttons → Pill); the corner radius is kept for when it's off. */
	public final BooleanSetting buttonPill = add(new BooleanSetting("button_pill", "Pill buttons", false).<BooleanSetting>hidden());
	public final BooleanSetting buttonAnimations = add(new BooleanSetting("button_animations", "Animated buttons", true)
		.description("Buttons fade in when a menu opens and their highlight fades in and out"));
	public final BooleanSetting buttonGlow = add(new BooleanSetting("button_glow", "Hover glow", true)
		.description("A soft accent glow under the button you point at"));
	public final BooleanSetting buttonOutline = add(new BooleanSetting("button_outline", "Outline", true));
	public final ColorSetting buttonColor = add(new ColorSetting("button_color", "Button colour", 0x9E0E131B).themeBackground());
	public final EnumSetting<ClickEffect> buttonClick = add(new EnumSetting<>("button_click", "Click effect", ClickEffect.RIPPLE)
		.description("What happens when you click a button"));

	/** Which look the menus are drawn with: Kairo's own, or one an addon added (see dev.mordo.kairo.api.MenuLook). */
	public final dev.mordo.kairo.core.settings.ChoiceSetting menuLook = add(new dev.mordo.kairo.core.settings.ChoiceSetting("menu_look", "Menu look",
		dev.mordo.kairo.api.Addons.DEFAULT_LOOK, dev.mordo.kairo.api.Addons::menuLookChoices)
		.<dev.mordo.kairo.core.settings.ChoiceSetting>description("How panels, the ring and the menu background are drawn. Addons can add more looks")
		.visibleWhen(dev.mordo.kairo.api.Addons::hasMenuLooks));
	/** Looks seen before, so a newly installed one can be picked once. */
	public final dev.mordo.kairo.core.settings.TextSetting knownMenuLooks = add(new dev.mordo.kairo.core.settings.TextSetting("known_menu_looks",
		"Known menu looks", "", 1000).hidden());
	public final dev.mordo.kairo.core.settings.ChoiceSetting hudLook = add(new dev.mordo.kairo.core.settings.ChoiceSetting("hud_look", "HUD look",
		dev.mordo.kairo.api.Addons.DEFAULT_LOOK, dev.mordo.kairo.api.Addons::hudLookChoices)
		.<dev.mordo.kairo.core.settings.ChoiceSetting>description("Set by the theme picked in Look → Themes")
		.hidden());
	public final dev.mordo.kairo.core.settings.ChoiceSetting homeMenu = add(new dev.mordo.kairo.core.settings.ChoiceSetting("home_menu", "Right Shift opens",
		dev.mordo.kairo.api.Addons.RING, dev.mordo.kairo.api.Addons::homeMenuChoices)
		.<dev.mordo.kairo.core.settings.ChoiceSetting>description("The ring, or a different menu from an addon. Back in every page leads there too")
		.visibleWhen(dev.mordo.kairo.api.Addons::hasHomeMenus));
	/** Addons with backgrounds seen before, so a newly installed one can be shown once. */
	public final dev.mordo.kairo.core.settings.TextSetting knownBackdrops = add(new dev.mordo.kairo.core.settings.TextSetting("known_backdrops",
		"Known backgrounds", "", 4000).hidden());
	/** Home menus seen before, so a newly installed one can be picked once. */
	public final dev.mordo.kairo.core.settings.TextSetting knownHomeMenus = add(new dev.mordo.kairo.core.settings.TextSetting("known_home_menus",
		"Known home menus", "", 1000).hidden());
	/** HUD looks seen before, so a newly installed one can be picked once. */
	public final dev.mordo.kairo.core.settings.TextSetting knownHudLooks = add(new dev.mordo.kairo.core.settings.TextSetting("known_hud_looks",
		"Known HUD looks", "", 1000).hidden());

	/** The ring menu breathes, lights orbit it and the centre pulses (in Kairo Void it's also just the ring). */
	public final BooleanSetting livingRing = add(new BooleanSetting("living_ring", "Living ring", !Edition.isVoid())
		.description("The ring breathes, lights orbit it and the centre pulses"));
	public final BooleanSetting menuFx = add(new BooleanSetting("menu_fx", "Living menus", !Edition.isVoid())
		.description("Drifting light and motes behind the menus"));
	public final BooleanSetting panelEdgeLight = add(new BooleanSetting("panel_edge_light", "Panel edge light", !Edition.isVoid())
		.description("A short light that runs along the top edge of big panels"));

	/** Opt-in: asks GitHub for the latest version once per launch. Never downloads or installs without a click. */
	public final BooleanSetting checkUpdates = add(new BooleanSetting("check_updates", "Check for updates on GitHub", false)
		.description("Once per launch, asks GitHub for the latest version. Sends nothing about you; installs only when you click Update"));

	/** Starred screenshots (file names, "|" between them), for the Screenshots page's Favourites. */
	public final dev.mordo.kairo.core.settings.TextSetting favouriteScreenshots = add(new dev.mordo.kairo.core.settings.TextSetting(
		"favourite_screenshots", "Favourite screenshots", "", 20000).hidden());
	public final BooleanSetting addonsNoticeShown = add(new BooleanSetting("addons_notice_shown", "Addons notice shown", false).hidden());
	/** 0.5.0: the notice also covers Music (in both editions). */
	public final BooleanSetting musicNoticeShown = add(new BooleanSetting("music_notice_shown", "Music notice shown", false).hidden());
	// Shortcut buttons into Kairo's menus (see MenuShortcuts), each one switchable.
	public final BooleanSetting pauseKairoButton = add(new BooleanSetting("pause_kairo_button", "Pause menu: Kairo button", true)
		.description("Opens the ring"));
	public final BooleanSetting pauseModsButton = add(new BooleanSetting("pause_mods_button", "Pause menu: Mods button", true));
	public final BooleanSetting pauseVisualsButton = add(new BooleanSetting("pause_visuals_button", "Pause menu: Visuals button", true));
	public final BooleanSetting pauseCosmeticsButton = add(new BooleanSetting("pause_cosmetics_button", "Pause menu: Cosmetics button", true));
	public final BooleanSetting inventoryCosmeticsButton = add(new BooleanSetting("inventory_cosmetics_button", "Inventory: Cosmetics button", true));
	public final BooleanSetting hidePauseExtras = add(new BooleanSetting("hide_pause_extras", "Hide extra pause buttons", false)
		.description("The small icon row (bug report, feedback, friends, player reporting) in the pause menu"));

	/** Which ring segments show, in order (Look → Ring and corners). */
	public final dev.mordo.kairo.core.settings.TextSetting ringSegments = add(new dev.mordo.kairo.core.settings.TextSetting("ring_segments",
		"Ring segments", dev.mordo.kairo.gui.menu.RingSection.DEFAULT, 400).<dev.mordo.kairo.core.settings.TextSetting>hidden());
	/** Which sections sit in the ring screen's corners (0.5.0, see RingCorners). */
	public final dev.mordo.kairo.core.settings.TextSetting ringCorners = add(new dev.mordo.kairo.core.settings.TextSetting("ring_corners",
		"Corner buttons", dev.mordo.kairo.gui.menu.RingCorners.DEFAULT, 400).<dev.mordo.kairo.core.settings.TextSetting>hidden());
	/** Off for players who updated from before 0.5.0, until Visuals has told them about Look (new players never need it). */
	public final BooleanSetting lookNoticeShown = add(new BooleanSetting("look_notice_shown", "Look notice shown", true).<BooleanSetting>hidden());

	/** Set once the first-run welcome setup is done (or skipped). */
	public final BooleanSetting onboarded = add(new BooleanSetting("onboarded", "Welcome setup done", false).<BooleanSetting>hidden());

	/** Easter egg (click the logo in Settings → About): the ring menu can be spun. */
	public final BooleanSetting ringSpinUnlocked = add(new BooleanSetting("ring_spin_unlocked", "Spinning ring found", false).<BooleanSetting>hidden());
	public final BooleanSetting ringSpin = add(new BooleanSetting("ring_spin", "Spinning ring", false)
		.<BooleanSetting>description("Drag, flick or scroll the ring menu to spin it").<BooleanSetting>hidden());

	private boolean accentShown() {
		return accentOn.isOn();
	}

	private ClientSettings() {
		super("client");
		ColorSetting.noAccent = dev.mordo.kairo.gui.Theme::greyAccent;
		ColorSetting.accentOff = () -> !accentOn.isOn();
		// Mod colours that follow the accent read it from here.
		ColorSetting.accentSource = () -> accentOn.isOn() ? accent.argb() : 0xFFFFFFFF;
		ColorSetting.accentEverywhere = accentEverywhere::isOn;
		// Background and text tints come from the theme.
		ColorSetting.backgroundTinter = dev.mordo.kairo.gui.Theme::tintBackground;
		ColorSetting.themeText = () -> dev.mordo.kairo.gui.Theme.TEXT;
		// "Client fonts" (older look codes and profiles) and the 0.5.0 font picker say the same thing.
		customFonts.hidden();
		menuFont.onChange(font -> {
			if (customFonts.getNormal() != (font != MenuFont.MINECRAFT)) {
				customFonts.set(font != MenuFont.MINECRAFT);
			}
		});
		customFonts.onChange(on -> {
			if (!on && menuFont.getNormal() != MenuFont.MINECRAFT) {
				menuFont.set(MenuFont.MINECRAFT);
			} else if (on && menuFont.getNormal() == MenuFont.MINECRAFT) {
				menuFont.set(MenuFont.OUTFIT);
			}
		});
	}
}
