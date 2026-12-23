package dev.mordo.kairo.gui.menu;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.api.Addons;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.MainMenuSettings;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.IconRenderer;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.look.Themes;
import dev.mordo.kairo.gui.pictures.Pictures;
import dev.mordo.kairo.gui.widgets.Binding;
import dev.mordo.kairo.gui.widgets.Button;
import dev.mordo.kairo.gui.widgets.NavItem;
import dev.mordo.kairo.gui.widgets.PickTile;
import dev.mordo.kairo.gui.widgets.Segmented;
import dev.mordo.kairo.gui.widgets.SettingsList;
import dev.mordo.kairo.gui.widgets.ThemePicker;
import dev.mordo.kairo.gui.widgets.Widget;
import dev.mordo.kairo.part.PartHooks;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Look (0.5.0): everything about how Kairo looks, out of Visuals. The same pages in both editions, each in its own
 * style: Themes, Colour, Wallpaper, Ring and corners, Menus, HUD, Size and motion, Share look, then a page per addon
 * tab. Changes apply live.
 */
public final class LookPage extends PanelPage {
	@Override
	public String backdropId() {
		return "look";
	}

	public static final String THEMES = "Themes";
	public static final String COLOUR = "Colour";
	public static final String WALLPAPER = "Wallpaper";
	public static final String RING = "Ring and corners";
	public static final String MENUS = "Menus";
	public static final String HUD = "HUD";
	public static final String SIZE = "Size and motion";
	public static final String SHARE = "Share look";

	private record Section(String name, String subtitle, List<Setting<?>> resets, SettingsList list) {
	}

	private final List<Section> sections = new ArrayList<>();
	private final List<NavItem> nav = new ArrayList<>();
	private final Button reset;
	private int selected;
	private final RingMap ringMap;
	/** The theme options shown under the cards: rebuilt when the theme changes. */
	private String optionsFor = "";
	private final Map<String, ThemeCard> cards = new HashMap<>();
	private final GetMoreCard getMore = new GetMoreCard();
	private final List<StripItem> strip = new ArrayList<>();
	private @Nullable Explainer explainer;

	LookPage(MenuScreen menu) {
		super(menu);
		ClientSettings s = ClientSettings.INSTANCE;
		ringMap = new RingMap(menu);

		// Themes: the cards, Get more themes, your look right now; the theme's own options come under them.
		section(THEMES, Icon.PALETTE, "Pick a whole look in one click. Every part can still be changed on the pages on the left.",
			List.of(), List.of(s.lookTheme, s.themeEdits)).list().header(this::themesHeader);

		List<Setting<?>> colour = new ArrayList<>(List.of(s.accentOn, s.accent, s.wallpaperColors, s.tintBackgrounds, s.backgroundTint, s.tintText,
			s.textTint, s.accentEverywhere, s.pvpAccent));
		colour.addAll(PartHooks.style.lookColourSettings());
		SettingsList.Section wallpaperSwatches = new dev.mordo.kairo.gui.widgets.WallpaperSwatches(true).section();
		List<Widget> named = new ArrayList<>();
		for (int i = 0; i < NAMED.length; i++) {
			named.add(new NamedSwatch(NAMED[i], NAMED_NAMES[i]));
		}
		section(COLOUR, Icon.DROP, "Your colour, on every menu and mod. Pick one, or take one from your wallpaper.", colour, List.of(s.wallpaperSwatch))
			.list().header((g, x, y, w, mx, my, fade, put) -> {
				float h = namedSwatches(g, named, x, y, w, fade, put);
				return h + wallpaperSwatches.render(g, x, y + h, w, mx, my, fade, put);
			});

		MainMenuSettings mm = MainMenuSettings.INSTANCE;
		List<PickTile> styles = menuStyleTiles();
		Button moreMenu = new Button("More main menu options", Icon.SLIDERS, Button.Style.SUBTLE,
			() -> menu.close(new dev.mordo.kairo.gui.main.MainMenuSettingsScreen(new MenuScreen(m -> m.look().at(WALLPAPER))))).textSize(12);
		Button background = new Button("Choose a background", Icon.IMAGE, Button.Style.SUBTLE,
			() -> menu.close(new dev.mordo.kairo.gui.main.MainMenuSettingsScreen(new MenuScreen(m -> m.look().at(WALLPAPER))))).textSize(12);
		section(WALLPAPER, Icon.IMAGE, "Your main menu: its style and its background.",
			List.of(s.customMainMenu, mm.backgroundDim, mm.backgroundBlur, mm.backgroundMotion), List.of(mm.layout, mm.background))
			.list().header((g, x, y, w, mx, my, fade, put) -> {
				float h = PickTile.grid(g, "MAIN MENU STYLE", styles, x, y, w, fade, put);
				Fonts.draw(g, Typeface.MONO_BOLD, "BACKGROUND  ·  " + backgroundName().toUpperCase(java.util.Locale.ROOT), x + 2, y + h + 8, 8.5f,
					Theme.text(0.45f, fade), Fonts.Align.LEFT, 2f, false);
				float bw = background.preferredWidth() + 20;
				background.bounds(x, y + h + 22, bw, 34);
				moreMenu.bounds(x + bw + 10, y + h + 22, moreMenu.preferredWidth() + 20, 34);
				put.accept(background);
				put.accept(moreMenu);
				return h + 22 + 34 + 16;
			});

		List<Setting<?>> ring = new ArrayList<>();
		ring.add(s.ringStyle);
		ring.add(s.livingRing);
		ring.add(s.cornerBackgrounds);
		ring.add(s.cornerIcons);
		if (Addons.hasHomeMenus()) {
			// Only with an addon that adds a home menu: what Right Shift opens instead of the ring.
			ring.add(s.homeMenu);
			ring.addAll(Addons.homeMenuSettings());
		}
		section(RING, Icon.GRID, "Where each section goes: on the ring, in a corner or hidden.", ring, List.of(s.ringSegments, s.ringCorners))
			.list().header(ringMap::section);

		MenuSample sample = new MenuSample(menu);
		Segmented shape = new Segmented(List.of("Square", "Rounded", "Pill"), LookPage::buttonShape, LookPage::setButtonShape).width(300);
		SettingsList menus = section(MENUS, Icon.LAYOUT, "Style every Kairo menu at once: the ring, every page, the main menu, popups and toasts.",
			List.of(s.fullScreenMenus, s.panelStyle, s.glassTint, s.blurStrength, s.backgroundDim, s.panelRadius, s.panelBorder, s.panelEdgeLight, s.menuFx),
			List.of(s.buttonRadius, s.buttonPill, s.buttonOutline, s.buttonGlow, s.buttonColor, s.buttonAnimations, s.buttonClick, s.menuFont,
				s.restyleMenus, s.pauseKairoButton, s.pauseModsButton, s.pauseVisualsButton, s.pauseCosmeticsButton, s.inventoryCosmeticsButton,
				s.hidePauseExtras, s.menuSounds)).list();
		menus.header(sample::section);
		menus.then("Buttons", (g, x, y, w, mx, my, fade, put) -> {
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, "Shape", x, y + 16, 12.5f, Theme.text(0.9f, fade));
			shape.bounds(x + w - 300, y, 300, 32);
			put.accept(shape);
			return 44;
		}, List.of(s.buttonRadius, s.buttonOutline, s.buttonGlow, s.buttonColor, s.buttonAnimations, s.buttonClick));
		menus.then("Font", null, List.of(s.menuFont));
		menus.then("Minecraft's menus", null, List.of(s.restyleMenus, s.pauseKairoButton, s.pauseModsButton, s.pauseVisualsButton,
			s.pauseCosmeticsButton, s.inventoryCosmeticsButton, s.hidePauseExtras));
		menus.then("Sounds", null, List.of(s.menuSounds));

		List<Setting<?>> hud = new ArrayList<>(List.of(s.hudFont));
		hud.addAll(PartHooks.style.lookHudSettings());
		hud.addAll(Addons.hudLookSettings());
		dev.mordo.kairo.hud.SharedHudStyle shared = dev.mordo.kairo.hud.SharedHudStyle.get();
		SettingsList hudList = section(HUD, Icon.BRUSH, "How every HUD mod looks. One mod can still get its own style from its settings.", hud,
			shared == null ? List.of() : shared.style()).list();
		if (shared != null) {
			SettingsList.Section switcher = shared.settingsSection(host);
			hudList.header((g, x, y, w, mx, my, fade, put) -> {
				float h = HUD_PREVIEW_H;
				dev.mordo.kairo.gui.preview.PreviewBox.frame(g, x, y, w, h, fade);
				if (fade > 0.6f) {
					g.enableScissor(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h));
					WHOLE_HUD.drawPreview(g, x + w / 2, y + h / 2, w - 16, h - 16, menu.unit());
					g.disableScissor();
				}
				return h + 14 + switcher.render(g, x, y + h + 14, w, mx, my, fade, put);
			});
			hudList.then("Shared style", null, shared.style());
		}

		section(SIZE, Icon.VIEW_LARGE, "How big the menus and the HUD are, and how things move.", List.of(s.menuScale, s.menusFollowGuiScale,
			s.mainMenuScale, s.hudScale, s.animationSpeed, s.reduceMotion, s.reduceFlashing), List.of()).list()
			.header((g, x, y, w, mx, my, fade, put) -> {
				float h = HUD_PREVIEW_H;
				dev.mordo.kairo.gui.preview.PreviewBox.frame(g, x, y, w, h, fade);
				if (fade > 0.6f) {
					g.enableScissor(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h));
					WHOLE_HUD.drawPreview(g, x + w / 2, y + h / 2, w - 16, h - 16, menu.unit());
					g.disableScissor();
				}
				return h + 12;
			});

		Button copyLook = new Button("Copy my look", Icon.COPY, Button.Style.PRIMARY, LookShare::copy).textSize(12);
		Button pasteLook = new Button("Paste a look", Icon.LINK, Button.Style.GHOST, LookShare::paste).textSize(12);
		section(SHARE, Icon.LINK, "Your colours, your menus and every visual as one code. Keybinds and HUD positions stay yours.",
			List.of(), List.of()).list().header((g, x, y, w, mx, my, fade, put) -> {
			float h = 120;
			Shapes.rect(g, x, y, w, h, 14, Colors.argb(0.05f * fade, 0xFFFFFF), Colors.argb(0.10f * fade, 0xFFFFFF), 1);
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, "Copy: puts your look code on the clipboard. Paste: wears the look code you copied.", x + 16, y + 24, 11.5f,
				Theme.text(0.6f, fade));
			float bw = Math.min(200, (w - 48) / 2);
			copyLook.bounds(x + 16, y + 56, bw, 36);
			pasteLook.bounds(x + 32 + bw, y + 56, bw, 36);
			put.accept(copyLook);
			put.accept(pasteLook);
			return h;
		});

		// Tabs addons added (Kairo 98's, say).
		for (Addons.Tab tab : Addons.visualsTabs()) {
			var tabSection = section(tab.name(), tab.icon(), null, tab.settings(), List.of());
			var tabPreview = Addons.tabPreview(tab.name());
			if (tabPreview != null) {
				float th = tabPreview.previewHeight();
				tabSection.list().header((g, x, y, w, mx, my, fade, put) -> {
					dev.mordo.kairo.gui.preview.PreviewBox.frame(g, x, y, w, th, fade);
					if (fade > 0.6f) {
						g.enableScissor(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + th));
						tabPreview.drawPreview(g, x + w / 2, y + th / 2, w - 16, th - 16, menu.unit());
						g.disableScissor();
					}
					return th + 12;
				});
			}
		}

		for (String page : List.of(COLOUR, RING, WALLPAPER, MENUS, HUD)) {
			strip.add(new StripItem(page));
		}
		reset = new Button("Reset page", null, Button.Style.SUBTLE, () -> {
			for (Setting<?> setting : sections.get(selected).resets()) {
				setting.reset();
			}
		}).textSize(11.5f);
	}

	private static final float HUD_PREVIEW_H = 230;
	/** Your whole HUD, small: the real one, as in game. */
	private static final dev.mordo.kairo.gui.preview.HudSlice WHOLE_HUD = new dev.mordo.kairo.gui.preview.HudSlice(0, 0, 0, 0, -1, -1, 1);

	/** The first start's twelve named colours. */
	static final int[] NAMED = {0xFF7FD8FF, 0xFF6C8CFF, 0xFFB07BFF, 0xFFFF6FB5, 0xFFFF6B6B, 0xFFFF9A52,
		0xFFFFC94D, 0xFFA6E35A, 0xFF5CF2B0, 0xFF3FD0D4, 0xFFF4F8FB, 0xFFFF4D5E};
	static final String[] NAMED_NAMES = {"Ice", "Indigo", "Violet", "Rose", "Coral", "Orange", "Gold", "Lime", "Mint", "Teal", "Snow", "Ruby"};

	/** {@code listed} get rows; {@code extra} are only reset (they're picked with cards and tiles). */
	private Section section(String name, Icon icon, @Nullable String subtitle, List<Setting<?>> listed, List<Setting<?>> extra) {
		int index = sections.size();
		List<Setting<?>> resets = new ArrayList<>(listed);
		resets.addAll(extra);
		SettingsList list = SettingsList.forSettings(host, null, listed, false).widgets(this::control);
		Section section = new Section(name, subtitle, resets, list);
		sections.add(section);
		nav.add(new NavItem(name, icon, null, () -> selected == index, () -> {
			selected = index;
			sections.get(index).list().resetScroll();
		}));
		return section;
	}

	/** Small choices as a row of buttons (Glass / Solid / Flat dark); everything else as usual. */
	@SuppressWarnings({"rawtypes"})
	private Widget control(Setting<?> setting) {
		if (setting instanceof EnumSetting e && e.values().length <= 4 && e.values().length >= 2) {
			return Segmented.of(e, Binding.normal(setting)).width(e.values().length * 100f);
		}
		return SettingsList.create(setting, false, host);
	}

	// ---- buttons: Square / Rounded / Pill ----

	private static int buttonShape() {
		ClientSettings s = ClientSettings.INSTANCE;
		if (s.buttonPill.isOn()) {
			return 2;
		}
		return s.buttonRadius.getNormal() < 0.25 ? 0 : 1;
	}

	private static void setButtonShape(int shape) {
		ClientSettings s = ClientSettings.INSTANCE;
		s.buttonPill.set(shape == 2);
		if (shape == 0) {
			s.buttonRadius.set(0.0);
		} else if (shape == 1 && s.buttonRadius.getNormal() < 0.25) {
			s.buttonRadius.set(s.buttonRadius.getDefault());
		}
		dev.mordo.kairo.sound.UiSounds.click();
	}

	// ---- wallpaper ----

	private static List<PickTile> menuStyleTiles() {
		List<PickTile> tiles = new ArrayList<>();
		if (dev.mordo.kairo.core.Edition.isVoid()) {
			String[] names = {"Stage", "Simple", "Minecraft"};
			String[] keys = {"menu/void_stage", "menu/void_simple", "menu/void_vanilla"};
			for (int i = 0; i < 3; i++) {
				int style = i;
				tiles.add(PickTile.picture(names[i], keys[i], () -> MainMenuSettings.voidStyle() == style, () -> MainMenuSettings.setVoidStyle(style)));
			}
			return tiles;
		}
		String[] names = {"Kairo", "Dock", "Orbit", "Minecraft"};
		String[] keys = {"classic", "dock", "orbit", "vanilla"};
		MainMenuSettings.Layout[] layouts = {MainMenuSettings.Layout.CLASSIC, MainMenuSettings.Layout.DOCK, MainMenuSettings.Layout.ORBIT, null};
		for (int i = 0; i < 4; i++) {
			MainMenuSettings.Layout layout = layouts[i];
			tiles.add(PickTile.picture(names[i], dev.mordo.kairo.gui.pictures.PictureKeys.menu(keys[i]), () -> layout == null
				? !ClientSettings.INSTANCE.customMainMenu.isOn()
				: ClientSettings.INSTANCE.customMainMenu.isOn() && MainMenuSettings.INSTANCE.layout.get() == layout, () -> {
				if (layout == null) {
					ClientSettings.INSTANCE.customMainMenu.set(false);
				} else {
					ClientSettings.INSTANCE.customMainMenu.set(true);
					MainMenuSettings.INSTANCE.layout.set(layout);
				}
			}));
		}
		// Custom is built in its editor, so it has no picture: its tile is the editor's icon.
		tiles.add(PickTile.icon("Custom", Icon.LAYOUT, 0xFFE6EEF6, () -> ClientSettings.INSTANCE.customMainMenu.isOn()
			&& MainMenuSettings.INSTANCE.layout.get() == MainMenuSettings.Layout.DASHBOARD, () -> {
			ClientSettings.INSTANCE.customMainMenu.set(true);
			MainMenuSettings.INSTANCE.layout.set(MainMenuSettings.Layout.DASHBOARD);
		}));
		return tiles;
	}

	private static String backgroundName() {
		String id = MainMenuSettings.INSTANCE.background.get();
		for (var entry : dev.mordo.kairo.render.background.Backgrounds.list()) {
			if (entry.id().equals(id)) {
				return entry.label();
			}
		}
		return "Your picture";
	}

	// ---- colour ----

	private static float namedSwatches(GuiGraphicsExtractor g, List<Widget> named, float x, float y, float w, float fade, java.util.function.Consumer<Widget> put) {
		Fonts.draw(g, Typeface.MONO_BOLD, "COLOURS", x + 2, y + 8, 8.5f, Theme.text(0.45f, fade), Fonts.Align.LEFT, 2f, false);
		float gap = 8;
		float size = Math.min(54, (w - gap * (named.size() - 1)) / named.size());
		for (int i = 0; i < named.size(); i++) {
			named.get(i).bounds(x + i * (size + gap), y + 22, size, size + 16);
			put.accept(named.get(i));
		}
		return 22 + size + 16 + 18;
	}

	/** One of the twelve named colours: a dot, its name, a ring when it's yours. */
	private static final class NamedSwatch extends Widget {
		private final int colour;
		private final String name;

		NamedSwatch(int colour, String name) {
			this.colour = colour;
			this.name = name;
		}

		@Override
		protected void draw(GuiGraphicsExtractor g, float mx, float my, float fade) {
			var accent = ClientSettings.INSTANCE.accent;
			boolean on = accent.mode() == dev.mordo.kairo.core.settings.ColorSetting.Mode.STATIC
				&& (accent.getNormal() & 0xFFFFFF) == (colour & 0xFFFFFF) && !ClientSettings.INSTANCE.wallpaperColors.isOn()
				&& ClientSettings.INSTANCE.accentOn.isOn();
			float r = Math.min(w, h - 16) / 2 - 4 + hover.value() * 1.5f;
			float cx = x + w / 2;
			float cy = y + (h - 16) / 2;
			if (on) {
				Shapes.ring(g, cx, cy, r + 4, 2, Colors.multiplyAlpha(colour, fade));
			}
			Shapes.circle(g, cx, cy, r, Colors.multiplyAlpha(colour, fade));
			Fonts.draw(g, Typeface.OUTFIT_MEDIUM, name, cx, y + h - 6, 10, Theme.text(on ? 0.95f : 0.6f, fade), Fonts.Align.CENTER, 0, false);
		}

		@Override
		public boolean mouseClicked(float mx, float my, int button) {
			if (button != InputConstants.MOUSE_BUTTON_LEFT) {
				return false;
			}
			ClientSettings s = ClientSettings.INSTANCE;
			s.wallpaperColors.set(false);
			s.accent.setMode(dev.mordo.kairo.core.settings.ColorSetting.Mode.STATIC);
			s.accent.set(colour);
			s.accentOn.set(true); // picking a colour turns colour back on
			dev.mordo.kairo.sound.UiSounds.click();
			return true;
		}
	}

	// ---- themes ----

	private float themesHeader(GuiGraphicsExtractor g, float x, float y, float w, float mx, float my, float fade, java.util.function.Consumer<Widget> put) {
		List<Themes.Theme> themes = Themes.all();
		Fonts.draw(g, Typeface.MONO_BOLD, "INSTALLED", x + 2, y + 8, 8.5f, Theme.text(0.45f, fade), Fonts.Align.LEFT, 2f, false);
		float top = y + 22;
		float gap = 14;
		int cols = w > 900 ? 4 : 3;
		float cw = (w - gap * (cols - 1)) / cols;
		float ch = cw * 0.52f + 62;
		int count = themes.size() + 1;
		for (int i = 0; i < count; i++) {
			float cx = x + (i % cols) * (cw + gap);
			float cy = top + (i / cols) * (ch + gap);
			if (i == themes.size()) {
				getMore.bounds(cx, cy, cw, ch);
				put.accept(getMore);
				continue;
			}
			Themes.Theme t = themes.get(i);
			ThemeCard card = cards.computeIfAbsent(t.id(), id -> new ThemeCard(t.id()));
			card.theme = t;
			card.bounds(cx, cy, cw, ch);
			put.accept(card);
			put.accept(card.use);
			if (card.resetShown()) {
				put.accept(card.reset);
			}
		}
		int rows = (count + cols - 1) / cols;
		float h = 22 + rows * (ch + gap) + 10;

		// Your look right now: what's in use on each page; each opens its page.
		Themes.Theme current = Themes.current();
		Fonts.draw(g, Typeface.MONO_BOLD, "YOUR LOOK RIGHT NOW", x + 2, y + h + 8, 8.5f, Theme.text(0.45f, fade), Fonts.Align.LEFT, 2f, false);
		String saved = Themes.edited(current) ? "Changed something? It is saved as " + Themes.label(current) : "In use: " + current.name();
		Fonts.draw(g, Typeface.OUTFIT_REGULAR, saved, x + w, y + h + 8, 11, Theme.text(0.55f, fade), Fonts.Align.RIGHT, 0, false);
		float sw = (w - 10 * (strip.size() - 1)) / strip.size();
		for (int i = 0; i < strip.size(); i++) {
			strip.get(i).bounds(x + i * (sw + 10), y + h + 24, sw, 54);
			put.accept(strip.get(i));
		}
		h += 24 + 54 + 20;

		// The theme in use: its own options (an addon look's settings) are the page's rows, under this.
		if (!themeOptions().isEmpty()) {
			Fonts.draw(g, Typeface.MONO_BOLD, current.name().toUpperCase(java.util.Locale.ROOT) + " OPTIONS", x + 2, y + h + 8, 8.5f,
				Theme.text(0.45f, fade), Fonts.Align.LEFT, 2f, false);
			h += 20;
		}
		return h;
	}

	private static List<Setting<?>> themeOptions() {
		List<Setting<?>> list = new ArrayList<>();
		var look = Addons.activeLook();
		if (look != null) {
			list.addAll(look.settings());
		}
		var hudLook = Addons.activeHudLook();
		if (hudLook != null && hudLook != (Object) look) {
			list.addAll(hudLook.settings());
		}
		return list;
	}

	/** A theme's card: its picture, its name, where it's from, three dots in its colours and Use. */
	private final class ThemeCard extends Widget {
		private final String id;
		private Themes.Theme theme;
		private final Button use;
		private final Button reset;

		ThemeCard(String id) {
			this.id = id;
			use = new Button("Use", null, Button.Style.SUBTLE, this::pick).textSize(11.5f);
			reset = new Button("Reset", null, Button.Style.GHOST, () -> {
				Themes.reset(theme);
				dev.mordo.kairo.gui.Toasts.show(theme.name() + " is back to how it came", Theme.accent(), 10_000, "Undo", Themes::undo);
			}).textSize(11);
		}

		boolean inUse() {
			return Themes.current().id().equals(id);
		}

		boolean resetShown() {
			return Themes.hasEdits(theme);
		}

		private void pick() {
			if (Themes.use(theme)) {
				dev.mordo.kairo.gui.Toasts.show("Wearing " + theme.name(), Theme.accent(), 10_000, "Undo", Themes::undo);
				dev.mordo.kairo.sound.UiSounds.click();
			}
		}

		@Override
		protected void draw(GuiGraphicsExtractor g, float mx, float my, float fade) {
			boolean on = inUse();
			int accent = Theme.accent();
			float hv = hover.value();
			int stroke = on ? Colors.withAlpha(accent, 0.95f) : Colors.argb(0.10f + 0.16f * hv, 0xFFFFFF);
			Shapes.rect(g, x, y, w, h, 14, Colors.argb((0.05f + 0.03f * hv) * fade, 0xFFFFFF), 0, 0);
			float ph = h - 62;
			drawPicture(g, theme, x + 1, y + 1, w - 2, ph, fade);
			// The outline goes over the picture, so it's as thick there as round the rest of the card.
			Shapes.rect(g, x, y, w, h, 14, 0, Colors.multiplyAlpha(stroke, fade), on ? 2 : 1);
			String name = on ? Themes.label(theme) : Themes.hasEdits(theme) ? theme.name() + " (edited)" : theme.name();
			Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, Fonts.ellipsize(Typeface.OUTFIT_SEMIBOLD, name, 14, w - 110), x + 16, y + ph + 20, 14,
				Theme.text(1, fade));
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, theme.source(), x + 16, y + ph + 42, 11, Theme.text(0.55f, fade));
			int[] dots = theme.dots();
			for (int i = 0; i < dots.length; i++) {
				float dx = x + w - 20 - (dots.length - 1 - i) * 17;
				Shapes.circle(g, dx, y + ph + 42, 6, Colors.multiplyAlpha(dots[i], fade));
				Shapes.ring(g, dx, y + ph + 42, 6.5f, 1, Colors.argb(0.25f * fade, 0));
			}
			if (on) {
				float bw = 62;
				float bx = x + w - bw - 14;
				float by = y + ph + 8;
				Shapes.rect(g, bx, by, bw, 22, 11, Colors.multiplyAlpha(accent | 0xFF000000, fade));
				Fonts.draw(g, Typeface.MONO_BOLD, "IN USE", bx + bw / 2, by + 11, 8.5f, Colors.multiplyAlpha(Theme.inkOn(accent), fade), Fonts.Align.CENTER, 1.5f, false);
				use.bounds(-1000, -1000, 0, 0);
			} else {
				float bw = use.preferredWidth() + 18;
				use.bounds(x + w - bw - 14, y + ph + 6, bw, 26);
			}
			if (resetShown()) {
				float rw = reset.preferredWidth() + 14;
				reset.bounds(x + 10, y + 10, rw, 24);
				// On a dark plate, so it reads as a button on any picture.
				Shapes.rect(g, x + 10, y + 10, rw, 24, 8, Colors.argb(0.6f * fade, 0x0A0C10), Colors.argb(0.18f * fade, 0xFFFFFF), 1);
			} else {
				reset.bounds(-1000, -1000, 0, 0);
			}
		}

		@Override
		public boolean mouseClicked(float mx, float my, int button) {
			if (button != InputConstants.MOUSE_BUTTON_LEFT || !contains(mx, my) || inUse()) {
				return false;
			}
			pick();
			return true;
		}
	}

	/** A theme's picture: the built-in themes' real screenshot, an addon's shipped picture, or its own live scene. */
	static void drawPicture(GuiGraphicsExtractor g, Themes.Theme theme, float x, float y, float w, float h, float fade) {
		String key = theme.picture();
		if (key == null && theme.entry() != null) {
			String shipped = "theme/addon/" + theme.entry().id();
			if (Pictures.exists(shipped)) {
				key = shipped;
			}
		}
		if (key != null && Pictures.exists(key)) {
			Pictures.draw(g, key, x, y, w, h, 13, fade);
			return;
		}
		if (theme.entry() != null) {
			g.enableScissor(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h));
			ThemePicker.scene(g, theme.entry(), x, y, w, h, fade);
			g.disableScissor();
			return;
		}
		// A built-in theme without its picture yet (only before the picture test has run): the plain tile.
		Pictures.draw(g, key == null ? "theme/missing" : key, x, y, w, h, 13, fade);
	}

	/** The last card: themes come from the Kairo Launcher. */
	/** For the game tests: the middle of the plus (0), of "How to get them" (1) and of "Got it" (2). */
	public float[] getMoreSpot(int what) {
		if (what == 0) {
			return new float[] {getMore.x + getMore.w / 2, getMore.y + 40};
		}
		Button b = what == 1 ? getMore.how : explainer != null ? explainer.ok : getMore.how;
		return new float[] {b.x + b.w / 2, b.y + b.h / 2};
	}

	public boolean explaining() {
		return explainer != null;
	}

	private final class GetMoreCard extends Widget {
		private final Animation plus = new Animation(0);
		private final Button how = new Button("How to get them", Icon.INFO, Button.Style.GHOST, () -> explainer = new Explainer()).textSize(11.5f);

		@Override
		protected void draw(GuiGraphicsExtractor g, float mx, float my, float fade) {
			Shapes.rect(g, x, y, w, h, 14, Colors.argb(0.03f * fade, 0xFFFFFF), Colors.argb(0.16f * fade, 0xFFFFFF), 1);
			float cx = x + w / 2;
			// The plus opens the addons' page in the browser; pointing at it says so.
			plus.animateTo(hover.target() > 0 && onPlus(mx, my) ? 1 : 0, 140);
			float p = plus.value();
			if (plus.target() > 0) {
				g.requestCursor(com.mojang.blaze3d.platform.cursor.CursorTypes.POINTING_HAND);
			}
			Shapes.circle(g, cx, y + 40, 20 + Animation.motion(1.5f * p, 0), Colors.argb((0.10f + 0.12f * p) * fade, 0xFFFFFF));
			IconRenderer.draw(g, Icon.PLUS, cx, y + 40, 18, Colors.multiplyAlpha(Theme.accent(), fade), 2f);
			Fonts.drawCentered(g, Typeface.OUTFIT_SEMIBOLD, "Get more themes", cx, y + 80, 14, Theme.text(1, fade * (1 - p)));
			Fonts.drawCentered(g, Typeface.OUTFIT_SEMIBOLD, "See the addons on GitHub", cx, y + 80, 14, Theme.text(1, fade * p));
			List<String> lines = Fonts.wrap(Typeface.OUTFIT_REGULAR,
				"Themes download in the Kairo Launcher, on its Addons page. They show up here next time you start.", 11, w - 40);
			float ly = y + 102;
			for (String line : lines) {
				Fonts.drawCentered(g, Typeface.OUTFIT_REGULAR, line, cx, ly, 11, Theme.text(0.6f, fade));
				ly += 16;
			}
			float bw = how.preferredWidth() + 18;
			how.bounds(cx - bw / 2, Math.min(y + h - 38, ly + 4), bw, 28);
			how.render(g, mx, my, fade, true);
		}

		@Override
		public boolean mouseClicked(float mx, float my, int button) {
			if (button == InputConstants.MOUSE_BUTTON_LEFT && onPlus(mx, my)) {
				dev.mordo.kairo.sound.UiSounds.click();
				dev.mordo.kairo.gui.Links.open(dev.mordo.kairo.gui.Links.ADDONS);
				return true;
			}
			return how.contains(mx, my) && how.mouseClicked(mx, my, button);
		}

		private boolean onPlus(float mx, float my) {
			return Math.hypot(mx - (x + w / 2), my - (y + 40)) <= 24;
		}
	}

	/** How to get themes: a short explainer over the page. Kairo never goes online for this. */
	private final class Explainer extends Widget {
		private final Button ok = new Button("Got it", null, Button.Style.PRIMARY, () -> explainer = null).textSize(12);
		private final Animation in = new Animation(0);

		float in() {
			in.animateTo(1, 180);
			return in.value();
		}

		@Override
		protected void draw(GuiGraphicsExtractor g, float mx, float my, float fade) {
			float pw = 460;
			float ph = 250;
			float px = contentX + (contentW - pw) / 2;
			float py = LookPage.this.py + (LookPage.this.ph - ph) / 2;
			Shapes.rect(g, x, y, w, h, fillsScreen() ? 0 : Shapes.panelRadius(RADIUS), Colors.argb(0.45f * fade, 0));
			Shapes.shadow(g, px, py + 10, pw, ph, 18, 30, Colors.argb(0.4f * fade, 0));
			Shapes.glassRect(g, px, py, pw, ph, 18, Theme.glassTint(), Theme.PANEL_BORDER, 1.25f, fade);
			Fonts.draw(g, Typeface.OUTFIT_BOLD, "How to get more themes", px + 24, py + 32, 18, Theme.text(1, fade));
			String[] steps = {"1  Open the Kairo Launcher.", "2  Go to Addons.", "3  Turn a theme on under Themes, for this edition.", "4  Start the game.",
				"Or put a theme addon's jar in your mods folder."};
			float ly = py + 66;
			for (String step : steps) {
				Fonts.draw(g, Typeface.OUTFIT_REGULAR, step, px + 24, ly, 12.5f, Theme.text(step.startsWith("Or") ? 0.55f : 0.85f, fade));
				ly += 26;
			}
			ok.bounds(px + pw - 110, py + ph - 50, 86, 32);
			ok.render(g, mx, my, fade, true);
		}

		@Override
		public boolean mouseClicked(float mx, float my, int button) {
			if (ok.contains(mx, my)) {
				return ok.mouseClicked(mx, my, button);
			}
			return true; // a click outside the box does nothing but keeps it open
		}
	}

	/** One part of "Your look right now": the page's name, what's set there, and it opens the page. */
	private final class StripItem extends Widget {
		private final String page;

		StripItem(String page) {
			this.page = page;
		}

		private String value() {
			ClientSettings s = ClientSettings.INSTANCE;
			return switch (page) {
				case COLOUR -> colourName();
				case RING -> s.ringStyle.get().label() + " ring";
				case WALLPAPER -> backgroundName();
				case MENUS -> s.panelStyle.get().label() + ", " + Math.round(s.panelRadius.floatValue()) + " px corners";
				case HUD -> dev.mordo.kairo.hud.SharedHudStyle.on() ? "Shared style" : "Each mod its own";
				default -> "";
			};
		}

		private Icon icon() {
			return switch (page) {
				case COLOUR -> Icon.DROP;
				case RING -> Icon.GRID;
				case WALLPAPER -> Icon.IMAGE;
				case MENUS -> Icon.LAYOUT;
				default -> Icon.BRUSH;
			};
		}

		@Override
		protected void draw(GuiGraphicsExtractor g, float mx, float my, float fade) {
			float hv = hover.value();
			Shapes.rect(g, x, y, w, h, 12, Colors.argb((0.05f + 0.04f * hv) * fade, 0xFFFFFF), Colors.argb((0.10f + 0.12f * hv) * fade, 0xFFFFFF), 1);
			if (page.equals(COLOUR)) {
				Shapes.circle(g, x + 26, y + h / 2, 9, Colors.multiplyAlpha(Theme.accent() | 0xFF000000, fade));
			} else {
				IconRenderer.draw(g, icon(), x + 26, y + h / 2, 18, Theme.text(0.8f, fade), 1.8f);
			}
			String label = page.equals(RING) ? "Ring" : page;
			Fonts.draw(g, Typeface.OUTFIT_MEDIUM, label, x + 48, y + 18, 10.5f, Theme.text(0.55f, fade));
			Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, Fonts.ellipsize(Typeface.OUTFIT_SEMIBOLD, value(), 12.5f, w - 58), x + 48, y + 36, 12.5f, Theme.text(1, fade));
		}

		@Override
		public boolean mouseClicked(float mx, float my, int button) {
			if (button != InputConstants.MOUSE_BUTTON_LEFT) {
				return false;
			}
			at(page);
			dev.mordo.kairo.sound.UiSounds.click();
			return true;
		}
	}

	/** The name of your colour: a named swatch's, or "Your colour". */
	private static String colourName() {
		var accent = ClientSettings.INSTANCE.accent;
		if (!ClientSettings.INSTANCE.accentOn.isOn()) {
			return "Off";
		}
		if (ClientSettings.INSTANCE.wallpaperColors.isOn()) {
			return "From your wallpaper";
		}
		if (accent.mode() != dev.mordo.kairo.core.settings.ColorSetting.Mode.STATIC) {
			return accent.mode() == dev.mordo.kairo.core.settings.ColorSetting.Mode.CHROMA ? "Rainbow" : "Gradient";
		}
		for (int i = 0; i < NAMED.length; i++) {
			if ((NAMED[i] & 0xFFFFFF) == (accent.getNormal() & 0xFFFFFF)) {
				return NAMED_NAMES[i];
			}
		}
		for (Themes.Theme t : Themes.all()) {
			String v = t.values().get("client:accent");
			if (v != null && (Themes.colour(v, 0) & 0xFFFFFF) == (accent.getNormal() & 0xFFFFFF)) {
				return t.name();
			}
		}
		return "#" + Integer.toHexString(accent.getNormal() & 0xFFFFFF).toUpperCase(java.util.Locale.ROOT);
	}

	// ---- navigation ----

	/** Opens the page called {@code name} (see the constants), and returns this page. */
	public LookPage at(String name) {
		for (int i = 0; i < sections.size(); i++) {
			if (sections.get(i).name().equals(name)) {
				selected = i;
				sections.get(i).list().resetScroll();
				break;
			}
		}
		return this;
	}

	/** Opens the page that has {@code setting} and lights its row up. */
	public LookPage at(Setting<?> setting) {
		for (int i = 0; i < sections.size(); i++) {
			if (sections.get(i).resets().contains(setting)) {
				selected = i;
				sections.get(i).list().resetScroll();
				sections.get(i).list().focus(setting.name());
				break;
			}
		}
		return this;
	}

	/** Every setting Look has, by page (for search). */
	public static Map<Setting<?>, String> searchable() {
		Map<Setting<?>, String> all = new java.util.LinkedHashMap<>();
		ClientSettings s = ClientSettings.INSTANCE;
		for (Setting<?> x : List.of(s.accentOn, s.accent, s.wallpaperColors, s.tintBackgrounds, s.backgroundTint, s.tintText, s.textTint, s.accentEverywhere, s.pvpAccent)) {
			all.put(x, COLOUR);
		}
		for (Setting<?> x : PartHooks.style.lookColourSettings()) {
			all.put(x, COLOUR);
		}
		all.put(s.customMainMenu, WALLPAPER);
		for (Setting<?> x : List.of(s.ringStyle, s.livingRing, s.cornerBackgrounds, s.cornerIcons, s.homeMenu)) {
			all.put(x, RING);
		}
		for (Setting<?> x : List.of(s.fullScreenMenus, s.panelStyle, s.glassTint, s.blurStrength, s.backgroundDim, s.panelRadius, s.panelBorder, s.panelEdgeLight, s.menuFx,
			s.buttonRadius, s.buttonOutline, s.buttonGlow, s.buttonColor, s.buttonAnimations, s.buttonClick, s.menuFont, s.restyleMenus, s.pauseKairoButton,
			s.pauseModsButton, s.pauseVisualsButton, s.pauseCosmeticsButton, s.inventoryCosmeticsButton, s.hidePauseExtras, s.menuSounds)) {
			all.put(x, MENUS);
		}
		all.put(s.hudFont, HUD);
		for (Setting<?> x : PartHooks.style.lookHudSettings()) {
			all.put(x, HUD);
		}
		for (Setting<?> x : List.of(s.menuScale, s.menusFollowGuiScale, s.mainMenuScale, s.hudScale, s.animationSpeed, s.reduceMotion, s.reduceFlashing)) {
			all.put(x, SIZE);
		}
		return all;
	}

	/** The pages' names, in order (for the tours). */
	public List<String> sectionNames() {
		return sections.stream().map(Section::name).toList();
	}

	public void select(int index) {
		selected = Math.clamp(index, 0, sections.size() - 1);
		sections.get(selected).list().resetScroll();
	}

	public RingMap ringMap() {
		return ringMap;
	}

	@Override
	protected String navLabel() {
		return "LOOK";
	}

	@Override
	protected List<NavItem> navItems() {
		return nav;
	}

	/** Themes' rows are the options of the theme in use: built again when the theme changes. */
	private void refreshThemeOptions() {
		List<Setting<?>> options = themeOptions();
		String key = Themes.current().id() + "|" + options.size();
		if (key.equals(optionsFor)) {
			return;
		}
		optionsFor = key;
		Section old = sections.getFirst();
		List<Setting<?>> resets = new ArrayList<>(options);
		resets.add(ClientSettings.INSTANCE.lookTheme);
		sections.set(0, new Section(THEMES, old.subtitle(), resets,
			SettingsList.forSettings(host, null, options, false).widgets(this::control).header(this::themesHeader)));
	}

	@Override
	protected void renderContent(GuiGraphicsExtractor g, float mx, float my, float fade, boolean live) {
		if (selected == 0) {
			refreshThemeOptions();
		}
		Section section = sections.get(selected);
		Fonts.draw(g, Typeface.OUTFIT_BOLD, section.name(), contentX, py + 44, 30, Theme.text(1, fade));
		if (!section.name().equals(THEMES) && !section.name().equals(SHARE)) {
			float resetW = reset.preferredWidth();
			reset.bounds(contentX + contentW - resetW, py + 28, resetW, 32);
			put(reset, g, mx, my, fade, live);
		}
		float top = py + 84;
		if (section.subtitle() != null) {
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, section.subtitle(), contentX, py + 80, 12, Theme.text(0.6f, fade));
			top = py + 104;
		}
		String ignored = section.name().equals(MENUS) ? ignoredByLook() : null;
		if (ignored != null) {
			Fonts.draw(g, Typeface.OUTFIT_MEDIUM, ignored, contentX, top + 4, 11.5f, Colors.multiplyAlpha(Theme.accent(), fade));
			top += 22;
		}
		section.list().render(g, contentX, top, contentW + 14, py + ph - 20 - top, mx, my, fade, live);
		if (explainer != null && section.name().equals(THEMES)) {
			// Over the whole page, not inside the scrolled list.
			explainer.bounds(px, py, pw, ph);
			put(explainer, g, mx, my, fade * explainer.in(), live);
		}
	}

	/** When an addon look draws its own panels, the Menus page says so, so nothing silently does nothing. */
	private static @Nullable String ignoredByLook() {
		var look = Addons.activeLook();
		if (look == null) {
			return null;
		}
		return look.name() + " draws its own panels and ring, so Panels, Glass, Corners and Borders don't change it";
	}

	@Override
	public boolean onClick(float mx, float my, int button) {
		return ringMap.onClick(mx, my, button);
	}

	@Override
	public boolean onDrag(float mx, float my, int button) {
		return ringMap.onDrag(mx, my, button);
	}

	@Override
	public boolean onRelease(float mx, float my, int button) {
		return ringMap.onRelease(mx, my, button);
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if (event.key() == InputConstants.KEY_ESCAPE && explainer != null) {
			explainer = null;
			return true;
		}
		return ringMap.keyPressed(event) || super.keyPressed(event);
	}

	@Override
	public boolean onScroll(float mx, float my, float amount) {
		return sections.get(selected).list().mouseScrolled(mx, my, amount);
	}

	@Override
	protected boolean showsModeCard() {
		return false;
	}
}
