package dev.mordo.kairo.gui.menu;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.core.Category;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Module;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.core.PvpMode;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.Previewable;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.widgets.Binding;
import dev.mordo.kairo.gui.widgets.Button;
import dev.mordo.kairo.gui.widgets.ModCard;
import dev.mordo.kairo.gui.widgets.ModeSwitch;
import dev.mordo.kairo.gui.widgets.NavItem;
import dev.mordo.kairo.gui.widgets.ScrollState;
import dev.mordo.kairo.gui.widgets.SettingsList;
import dev.mordo.kairo.gui.widgets.TextField;
import dev.mordo.kairo.gui.widgets.ToggleSwitch;
import dev.mordo.kairo.hud.HudElement;
import dev.mordo.kairo.hud.HudManager;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Easing;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Mods panel: categories on the left, a live search, and a 3-column grid of mod cards.
 * A card slides that mod's settings in from the right.
 */
public final class ModsPage extends PanelPage {
	@Override
	public String backdropId() {
		return "mods";
	}

	private static final float GAP = 14;
	private final Button[] layoutButtons = new Button[ClientSettings.ModsLayout.values().length];
	private static final float GRID_TOP = 92;

	private @Nullable Category category;
	private final TextField search;
	private final List<NavItem> nav = new ArrayList<>();
	private final Map<Module, ModCard> cards = new IdentityHashMap<>();
	private final List<ModCard> shown = new ArrayList<>();
	private final ScrollState gridScroll = new ScrollState();
	private float gridTop;
	private float gridBottom;

	// Per-mod settings view.
	private final Animation detail = new Animation(0);
	private @Nullable Module detailModule;
	private final Map<Module, SettingsList> settingsLists = new HashMap<>();
	private final Map<Module, ToggleSwitch> enableToggles = new IdentityHashMap<>();
	private final Button detailBack;
	private final Button detailReset;
	/** For a mod with a screen of its own (Waypoints): opens it. */
	private final Button detailOpen = new Button("Open", null, Button.Style.PRIMARY, () -> {
		if (detailModule != null && detailModule.openAction() != null) {
			detailModule.openAction().run();
		}
	});
	/** Whether the settings preview shows the PvP values (local to the preview; the real mode isn't touched). */
	private boolean previewPvp;
	private final ModeSwitch previewMode = new ModeSwitch(new Binding<>() {
		@Override
		public Boolean get() {
			return previewPvp;
		}

		@Override
		public void set(Boolean pvp) {
			previewPvp = pvp;
		}
	}).textSize(10);

	ModsPage(MenuScreen menu) {
		super(menu);
		search = new TextField("Search mods", Icon.SEARCH).maxLength(32).onChange(text -> refresh(false));
		nav.add(new NavItem("All", Icon.GRID, () -> Integer.toString(ModuleManager.modules().size()),
			() -> category == null, () -> selectCategory(null)));
		Icon[] icons = {Icon.LAYOUT, Icon.SWORD, Icon.SPARKLE, Icon.SLIDERS};
		for (Category c : Category.values()) {
			nav.add(new NavItem(c.displayName(), icons[c.ordinal()], () -> Integer.toString(ModuleManager.byCategory(c).size()),
				() -> category == c, () -> selectCategory(c)));
		}
		for (Module module : ModuleManager.modules()) {
			cards.put(module, new ModCard(module, () -> openSettings(module)));
		}
		Icon[] layoutIcons = {Icon.GRID, Icon.VIEW_LARGE, Icon.VIEW_LIST, Icon.VIEW_TINY};
		for (ClientSettings.ModsLayout layout : ClientSettings.ModsLayout.values()) {
			layoutButtons[layout.ordinal()] = new Button("", layoutIcons[layout.ordinal()], Button.Style.GHOST, () -> {
				if (ClientSettings.INSTANCE.modsLayout.get() != layout) {
					ClientSettings.INSTANCE.modsLayout.set(layout);
					dev.mordo.kairo.sound.UiSounds.click();
					refresh(true);
				}
			});
		}
		detailBack = new Button("", Icon.ARROW_LEFT, Button.Style.GHOST, this::closeSettings);
		detailBack.bounds(0, 0, 36, 36);
		detailReset = new Button("Reset", null, Button.Style.SUBTLE, () -> {
			if (detailModule != null) {
				detailModule.resetAll();
			}
		}).textSize(11.5f);
	}

	@Override
	protected String navLabel() {
		return "CATEGORIES";
	}

	@Override
	protected List<NavItem> navItems() {
		return nav;
	}

	@Override
	public void show() {
		super.show();
		refresh(true);
	}

	private void selectCategory(@Nullable Category c) {
		category = c;
		closeSettings();
		refresh(true);
	}

	/** Where each card is drawn right now: cards glide here towards their place in the grid while searching. */
	private final Map<ModCard, float[]> drawnAt = new IdentityHashMap<>();
	private long lastFrame = System.nanoTime();

	/**
	 * Re-filters the grid. {@code replay}: the staggered intro (a new category, the page opening). Otherwise (typing
	 * in the search) cards that still match stay and glide to their new places, and newly matching ones fade in.
	 */
	private void refresh(boolean replay) {
		java.util.Set<ModCard> before = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
		before.addAll(shown);
		shown.clear();
		String query = search.text().trim().toLowerCase(Locale.ROOT);
		for (Module module : ModuleManager.modules()) {
			if (category != null && module.category() != category) {
				continue;
			}
			if (!query.isEmpty() && !module.name().toLowerCase(Locale.ROOT).contains(query)
				&& !module.description().toLowerCase(Locale.ROOT).contains(query)) {
				continue;
			}
			shown.add(cards.get(module));
		}
		if (replay) {
			drawnAt.clear();
			for (int i = 0; i < shown.size(); i++) {
				shown.get(i).appear.set(0).animateTo(1, 320, Easing.UI, i * 30);
			}
			gridScroll.reset();
			return;
		}
		int fresh = 0;
		for (ModCard card : shown) {
			if (!before.contains(card)) {
				drawnAt.remove(card);
				card.appear.set(0).animateTo(1, 260, Easing.UI, fresh++ * 18);
			}
		}
		drawnAt.keySet().retainAll(shown);
		gridScroll.reset();
	}

	private void openSettings(Module module) {
		if (module instanceof dev.mordo.kairo.hud.SharedHudStyle) {
			// 0.5.0: the HUD style is a page of Look.
			menu.navigate(menu.look().at(LookPage.HUD));
			return;
		}
		detailModule = module;
		previewPvp = PvpMode.isActive();
		settingsList(module).resetScroll();
		host.reset();
		detail.animateTo(1, 320, Easing.UI);
	}

	/** Opens a mod's settings without the slide (when the menu is opened straight onto them). */
	void showSettingsNow(Module module) {
		openSettings(module);
		detail.set(1);
	}

	private void closeSettings() {
		if (detail.target() > 0) {
			host.reset();
			detail.animateTo(0, 280, Easing.UI);
		}
	}

	private SettingsList settingsList(Module module) {
		return settingsLists.computeIfAbsent(module, m -> {
			SettingsList list = SettingsList.forSettings(host, "SETTINGS", m.settings(), true);
			SettingsList.Section header = m instanceof SettingsList.HasSection withSection ? withSection.settingsSection(host) : null;
			if (m instanceof dev.mordo.kairo.hud.HudElement element) {
				// The shared HUD style: "Style: shared", or this mod's own.
				header = dev.mordo.kairo.hud.HudStyleRow.wrap(element, header,
					() -> openSettings(ModuleManager.get(dev.mordo.kairo.hud.SharedHudStyle.class)));
			}
			list.header(header);
			return list;
		});
	}

	// ---- drawing ----

	@Override
	protected void renderContent(GuiGraphicsExtractor g, float mx, float my, float fade, boolean live) {
		float t = detail.value();
		float slide = Animation.motion(1, 0);
		if (t < 0.999f) {
			g.pose().pushMatrix();
			g.pose().translate(-40 * t * slide, 0);
			renderGrid(g, mx, my, fade * (1 - t), live && t < 0.05f);
			g.pose().popMatrix();
		}
		if (t > 0.001f && detailModule != null) {
			g.pose().pushMatrix();
			g.pose().translate(60 * (1 - t) * slide, 0);
			renderDetail(g, detailModule, mx, my, fade * t, live && t > 0.95f);
			g.pose().popMatrix();
		}
	}

	private void renderGrid(GuiGraphicsExtractor g, float mx, float my, float fade, boolean live) {
		String subtitle = category == null ? "All categories" : category.displayName();
		if (PvpMode.isActive()) {
			subtitle += "  ·  switches only change PvP mode";
		}
		drawTitle(g, "Mods", subtitle, contentX, fade);
		search.bounds(contentX + contentW - 260, py + 26, 260, 36);
		put(search, g, mx, my, fade, live);

		// Layout switcher: cards, large tiles, list, tiny tiles.
		ClientSettings.ModsLayout layout = ClientSettings.INSTANCE.modsLayout.get();
		float sw = 34;
		float sx = search.x - 14 - sw * layoutButtons.length - 4;
		Shapes.rect(g, sx - 3, py + 26, sw * layoutButtons.length + 6, 36, 12, Colors.argb(0.05f * fade, 0xFFFFFF), Colors.argb(0.08f * fade, 0xFFFFFF), 1);
		for (int i = 0; i < layoutButtons.length; i++) {
			if (i == layout.ordinal()) {
				Shapes.rect(g, sx + i * sw + 1, py + 29, sw - 2, 30, 9, Colors.multiplyAlpha(Colors.withAlpha(Theme.accent(), 0.22f), fade),
					Colors.multiplyAlpha(Colors.withAlpha(Theme.accent(), 0.6f), fade), 1);
			}
			layoutButtons[i].bounds(sx + i * sw, py + 27, sw, 34);
			put(layoutButtons[i], g, mx, my, fade, live);
		}

		gridTop = py + GRID_TOP;
		gridBottom = py + ph - 20;
		float viewH = gridBottom - gridTop;
		int columns = switch (layout) {
			case CARDS -> Math.max(3, (int) ((contentW + GAP) / (370 + GAP)));
			case LARGE -> Math.max(2, (int) ((contentW + GAP) / (500 + GAP)));
			case LIST -> 1;
			case TINY -> Math.max(4, (int) ((contentW + GAP) / (128 + GAP)));
		};
		float cardH = switch (layout) {
			case CARDS -> 92;
			case LARGE -> 150;
			case LIST -> 54;
			case TINY -> 112;
		};
		float gap = layout == ClientSettings.ModsLayout.LIST ? 8 : GAP;
		float cardW = (contentW - gap * (columns - 1)) / columns;
		int rows = (shown.size() + columns - 1) / columns;
		gridScroll.setSizes(rows * (cardH + gap) - gap + 8, viewH);

		if (shown.isEmpty()) {
			Fonts.drawCentered(g, Typeface.OUTFIT_MEDIUM, "No mods match \"" + search.text() + "\"", contentX + contentW / 2,
				gridTop + 60, 13, Theme.text(0.5f, fade));
			return;
		}
		// Scissor a little above the grid so lifted cards aren't clipped.
		g.enableScissor((int) Math.floor(contentX - 10), (int) Math.floor(gridTop - 6), (int) Math.ceil(contentX + contentW + 10), (int) Math.ceil(gridBottom));
		try {
			float offset = gridScroll.value();
			long now = System.nanoTime();
			float glide = Animation.reduceMotion() ? 1 : 1 - (float) Math.exp(-Math.min(0.1f, (now - lastFrame) / 1e9f) * 16);
			lastFrame = now;
			for (int i = 0; i < shown.size(); i++) {
				ModCard card = shown.get(i);
				float targetX = contentX + (i % columns) * (cardW + gap);
				float targetY = gridTop + 4 + (i / columns) * (cardH + gap);
				float[] at = drawnAt.computeIfAbsent(card, c -> new float[]{targetX, targetY});
				at[0] += (targetX - at[0]) * glide;
				at[1] += (targetY - at[1]) * glide;
				float cx = at[0];
				float cy = at[1] - offset;
				card.bounds(cx, cy, cardW, cardH);
				boolean visible = cy + cardH > gridTop && cy < gridBottom;
				if (visible) {
					put(card, g, mx, my, fade, live && my >= gridTop && my <= gridBottom);
				}
			}
		} finally {
			g.disableScissor();
		}
		gridScroll.drawBar(g, contentX + contentW + 14, gridTop, fade);
	}

	private void renderDetail(GuiGraphicsExtractor g, Module module, float mx, float my, float fade, boolean live) {
		float top = py + 26;
		detailBack.bounds(contentX - 6, top, 36, 36);
		put(detailBack, g, mx, my, fade, live);
		float titleX = contentX + 40;
		Fonts.draw(g, Typeface.OUTFIT_BOLD, module.name(), titleX, top + 12, 24, Theme.text(1, fade));
		float nameW = Fonts.width(Typeface.OUTFIT_BOLD, module.name(), 24);
		Fonts.draw(g, Typeface.MONO_BOLD, module.category().displayName().toUpperCase(Locale.ROOT), titleX + nameW + 12, top + 13, 8.5f,
			Theme.text(0.4f, fade), Fonts.Align.LEFT, 1.6f, false);
		Fonts.draw(g, Typeface.OUTFIT_REGULAR, module.description(), titleX, top + 34, 11.5f, Theme.text(0.55f, fade));

		ToggleSwitch enable = enableToggles.computeIfAbsent(module, m -> new ToggleSwitch(Binding.normal(m.enabled)));
		enable.bounds(contentX + contentW - ToggleSwitch.WIDTH, top + 8, ToggleSwitch.WIDTH, ToggleSwitch.HEIGHT);
		put(enable, g, mx, my, fade, live);
		Fonts.draw(g, Typeface.OUTFIT_MEDIUM, module.enabled.getNormal() ? "On" : "Off", enable.x - 10, top + 18, 11.5f,
			Theme.text(0.6f, fade), Fonts.Align.RIGHT, 0, false);
		// The switch above is the normal state; say so when PvP mode differs.
		Boolean pvpOn = module.enabled.getPvpOverride();
		if (pvpOn != null && !pvpOn.equals(module.enabled.getNormal())) {
			Fonts.draw(g, Typeface.MONO_BOLD, pvpOn ? "ON IN PVP" : "OFF IN PVP", enable.x + ToggleSwitch.WIDTH, top + 42, 7.5f,
				Colors.multiplyAlpha(Theme.pvpAccent(), fade), Fonts.Align.RIGHT, 1.2f, false);
		}
		float resetW = detailReset.preferredWidth();
		detailReset.bounds(enable.x - 46 - resetW, top + 3, resetW, 30);
		put(detailReset, g, mx, my, fade, live);
		if (module.openAction() != null) {
			float openW = detailOpen.preferredWidth();
			detailOpen.bounds(detailReset.x - 10 - openW, top + 3, openW, 30);
			put(detailOpen, g, mx, my, fade, live);
		}

		float listTop = top + 66;
		dev.mordo.kairo.gui.preview.PreviewScene scene = dev.mordo.kairo.gui.preview.ModPreviews.scene(module);
		if (scene != null) {
			// A live 3D preview, drawn by the mod's own code.
			float previewH = dev.mordo.kairo.gui.preview.PreviewBox.stripHeight(contentW);
			previewBox.render(g, scene, contentX, listTop - 6, contentW, previewH, menu.unit(), fade);
			listTop += previewH + 8;
		} else if (dev.mordo.kairo.gui.preview.ModPreviews.flat(module) != null || module instanceof HudElement) {
			// Live preview (HUD elements at their real on-screen size), switchable between normal and PvP values.
			boolean hud = module instanceof HudElement;
			Previewable flatPreview = dev.mordo.kairo.gui.preview.ModPreviews.flat(module);
			float previewH = hud ? 176 : flatPreview != null ? flatPreview.previewHeight() : 150;
			dev.mordo.kairo.gui.preview.PreviewBox.frame(g, contentX, listTop - 6, contentW, previewH, fade);
			Previewable flat = dev.mordo.kairo.gui.preview.ModPreviews.flat(module);
			String label = (hud || flat == null ? "PREVIEW" : flat.previewLabel()) + (previewPvp ? " · PVP MODE" : "");
			Fonts.draw(g, Typeface.MONO_BOLD, label, contentX + 14, listTop + 8, 8,
				previewPvp ? Colors.multiplyAlpha(Theme.pvpAccent(), fade * 0.8f) : Theme.text(0.4f, fade), Fonts.Align.LEFT, 1.6f, false);
			float switchW = previewMode.preferredWidth() - 10;
			previewMode.bounds(contentX + contentW - 8 - switchW, listTop - 6 + 8, switchW, 26);
			put(previewMode, g, mx, my, fade, live);
			if (fade > 0.6f) {
				float cx = contentX + contentW / 2;
				float cy = listTop - 6 + previewH / 2 + 4;
				float maxW = contentW - 40;
				float maxH = previewH - 30;
				float unit = menu.unit();
				PvpMode.preview(previewPvp, () -> {
					if (module instanceof HudElement element) {
						HudManager.renderPreview(g, element, cx, cy, maxW, maxH, unit);
					} else {
						flat.drawPreview(g, cx, cy, maxW, maxH, unit);
					}
				});
			}
			listTop += previewH + 8;
		}
		dev.mordo.kairo.gui.preview.PreviewTools tools = dev.mordo.kairo.gui.preview.ModPreviews.tools(module);
		if (tools != null) {
			listTop += tools.render(g, contentX, listTop - 4, contentW, w -> put(w, g, mx, my, fade, live)) + 10;
		}
		Shapes.rect(g, contentX, listTop - 10, contentW, 1, 0, Colors.argb(0.08f * fade, 0xFFFFFF));
		settingsList(module).render(g, contentX, listTop, contentW + 14, py + ph - 20 - listTop, mx, my, fade, live);
	}

	// ---- input ----

	@Override
	public boolean onScroll(float mx, float my, float amount) {
		if (detail.target() > 0 && detailModule != null) {
			return settingsList(detailModule).mouseScrolled(mx, my, amount);
		}
		if (my >= gridTop && my <= gridBottom && mx >= contentX - 10 && mx <= contentX + contentW + 20) {
			gridScroll.scroll(amount);
			return true;
		}
		return false;
	}

	private final dev.mordo.kairo.gui.preview.PreviewBox previewBox = new dev.mordo.kairo.gui.preview.PreviewBox();

	@Override
	public boolean onDrag(float mx, float my, int button) {
		previewBox.mouseDragged(mx, my);
		return false;
	}

	@Override
	public boolean onRelease(float mx, float my, int button) {
		previewBox.mouseReleased();
		return false;
	}

	@Override
	public boolean onClick(float mx, float my, int button) {
		if (button == InputConstants.MOUSE_BUTTON_LEFT && detail.target() > 0 && previewBox.mouseClicked(mx, my)) {
			return true;
		}
		if (button == InputConstants.MOUSE_BUTTON_RIGHT && detail.target() > 0) {
			closeSettings();
			return true;
		}
		return false;
	}

	/** Typing anywhere in the grid starts a search. */
	@Override
	public boolean charTyped(CharacterEvent event) {
		if (detail.target() > 0 || !Character.isLetterOrDigit(event.codepoint())) {
			return false;
		}
		host.focus(search);
		return search.charTyped(event);
	}

	@Override
	public boolean onEscape() {
		if (detail.target() > 0) {
			closeSettings();
			return true;
		}
		return false;
	}
}
