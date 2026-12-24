package dev.mordo.kairo.gui.menu;

import dev.mordo.kairo.core.ClientInfo;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Module;
import net.minecraft.client.gui.screens.Screen;
import dev.mordo.kairo.core.keybinds.ClientKeybinds;
import dev.mordo.kairo.gui.KairoScreen;
import dev.mordo.kairo.gui.widgets.WidgetHost;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.Easing;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.background.MenuBackdrop;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

/**
 * The client menu: one screen with the shared blurred backdrop, showing one {@link Page} at a time.
 * Switching pages overlaps the old page's exit with the new page's intro.
 */
public final class MenuScreen extends KairoScreen {
	@Override
	protected float sizeFactor() {
		return dev.mordo.kairo.core.UiScaling.menus();
	}

	private final WidgetHost host = new WidgetHost();
	private final Animation backdrop = new Animation(0);
	private final Animation covered = new Animation(0);
	private boolean covering;
	private @Nullable String coverId;
	private final RingPage ring;
	private @Nullable ModsPage mods;
	private @Nullable VisualsPage visuals;
	private @Nullable SettingsPage settings;
	private @Nullable PvpPage pvp;
	private @Nullable CosmeticsPage cosmetics;
	private Page current;
	private @Nullable Page leaving;
	private boolean started;
	private @Nullable Screen returnTo;

	/** Opens the menu on its home: the ring, or the menu an addon added if the player chose it. */
	public MenuScreen() {
		this(MenuScreen::home);
	}

	/** Opens the menu on any page (e.g. {@code MenuScreen::mods}). */
	public MenuScreen(Function<MenuScreen, Page> start) {
		super(Component.literal(ClientInfo.NAME));
		this.ring = new RingPage(this);
		this.current = start.apply(this);
	}

	/** Opens the menu straight on one mod's settings; closing it goes to {@code returnTo} (null = the game). */
	public static MenuScreen forModSettings(Module module, @Nullable Screen returnTo) {
		MenuScreen screen = new MenuScreen(menu -> {
			ModsPage page = menu.mods();
			page.showSettingsNow(module);
			return page;
		});
		screen.returnTo = returnTo;
		return screen;
	}

	/** Opens the menu on a page (e.g. {@code MenuScreen::mods}); closing it goes to {@code returnTo}. */
	public static MenuScreen openOn(Function<MenuScreen, Page> start, @Nullable Screen returnTo) {
		MenuScreen screen = new MenuScreen(start);
		screen.returnTo = returnTo;
		return screen;
	}

	/** A fresh menu on a page, for coming back to after another screen; it closes to where this one would. */
	MenuScreen reopen(Function<MenuScreen, Page> start) {
		return openOn(start, returnTo);
	}

	/** Esc and friends close the menu, back to where it was opened from. */
	@Override
	public void onClose() {
		// The main menu's style can change in Look: Minecraft's own title screen then, not the one it was opened from.
		boolean old = returnTo instanceof dev.mordo.kairo.gui.main.MainMenuScreen && !ClientSettings.INSTANCE.customMainMenu.isOn();
		close(old ? new net.minecraft.client.gui.screens.TitleScreen() : returnTo);
	}

	public WidgetHost host() {
		return host;
	}

	// ---- pages (created lazily, kept so their state survives going back and forth) ----

	public RingPage ring() {
		return ring;
	}

	/** The page showing now. */
	public Page currentPage() {
		return current;
	}

	private @Nullable HomePage homePage;

	/** Where the menu opens and where Back leads: the ring, or an addon's home menu if the player chose one. */
	public Page home() {
		dev.mordo.kairo.api.HomeMenu chosen = dev.mordo.kairo.api.Addons.activeHomeMenu();
		if (chosen == null) {
			return ring;
		}
		if (homePage == null || homePage.home() != chosen) {
			homePage = new HomePage(this, chosen);
		}
		return homePage;
	}

	public ModsPage mods() {
		if (mods == null) {
			mods = new ModsPage(this);
		}
		return mods;
	}

	public VisualsPage visuals() {
		if (visuals == null) {
			visuals = new VisualsPage(this);
		}
		return visuals;
	}

	private @Nullable Page editionVisuals;

	/** The Visuals page for this edition. */
	public Page visualsPage() {
		if (editionVisuals == null) {
			editionVisuals = dev.mordo.kairo.part.PartHooks.style.visualsPage(this);
		}
		return editionVisuals != null ? editionVisuals : visuals();
	}

	private @org.jspecify.annotations.Nullable LookPage look;

	/** Look (0.5.0): themes, colours, the ring and its corners, menus and the HUD. */
	public LookPage look() {
		if (look == null) {
			look = new LookPage(this);
		}
		return look;
	}

	public SettingsPage settings() {
		if (settings == null) {
			settings = new SettingsPage(this);
		}
		return settings;
	}

	public CosmeticsPage cosmetics() {
		if (cosmetics == null) {
			cosmetics = new CosmeticsPage(this);
		}
		return cosmetics;
	}

	private @Nullable ScreenshotsPage screenshots;

	public ScreenshotsPage screenshots() {
		if (screenshots == null) {
			screenshots = new ScreenshotsPage(this);
		}
		return screenshots;
	}

	public PvpPage pvp() {
		if (pvp == null) {
			pvp = new PvpPage(this);
		}
		return pvp;
	}

	public void navigate(Page next) {
		if (next == current || isClosing()) {
			return;
		}
		host.reset();
		leaving = current;
		leaving.hide();
		current = next;
		current.show();
	}

	// ---- lifecycle ----

	@Override
	protected void init() {
		super.init();
		if (!started) {
			started = true;
			backdrop.animateTo(1, 250, Easing.OUT_CUBIC);
			dev.mordo.kairo.sound.UiSounds.open();
			current.show();
		}
	}

	@Override
	public void removed() {
		host.reset(); // also switches SDL text input off
	}

	@Override
	protected void onCloseStarted() {
		host.reset();
		backdrop.animateTo(0, 220, Easing.IN_CUBIC);
		current.hide();
	}

	@Override
	protected boolean isCloseAnimationDone() {
		return backdrop.isDone() && current.isHidden();
	}

	// ---- drawing ----

	@Override
	protected void drawBackground(GuiGraphicsExtractor g, float partialTick) {
		dev.mordo.kairo.gui.preview.Peek.update();
		float a = backdrop.value() * dev.mordo.kairo.gui.preview.Peek.menuAlpha();
		Shapes.backdrop(g, a, ClientSettings.INSTANCE.backgroundDim.floatValue(), 0.55f);
		// An addon's background behind the ring, or behind every page; it fades when you move on to a page without it.
		String id = MenuBackdrop.page(current.backdropId());
		boolean cover = id != null && (!(current instanceof PanelPage) || MenuBackdrop.wholeScreen());
		if (cover && !id.equals(coverId)) {
			coverId = id;
			covered.set(0);
		}
		if (coverId == null) {
			return;
		}
		if (cover != covering) {
			covering = cover;
			covered.animateTo(cover ? 1 : 0, 240, Easing.OUT_CUBIC);
		} else if (cover && covered.isDone() && covered.value() < 1) {
			covered.animateTo(1, 240, Easing.OUT_CUBIC);
		}
		if (!cover && (covered.isDone() || id != null && !id.equals(coverId))) {
			coverId = null; // the window shows another one now
			return;
		}
		MenuBackdrop.whole(g, coverId, covered.value() * a);
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, float mx, float my, float partialTick) {
		host.beginFrame(viewWidth, viewHeight);
		if (leaving != null) {
			if (leaving.isHidden()) {
				leaving = null;
			} else {
				leaving.render(g, mx, my, viewWidth, viewHeight, false);
			}
		}
		current.render(g, mx, my, viewWidth, viewHeight, !isClosing());
		host.renderPopup(g, mx, my);
		float peek = 1 - dev.mordo.kairo.gui.preview.Peek.menuAlpha();
		if (peek > 0.01f) {
			// Peeking: only a small note stays.
			String note = "PEEKING · LET GO TO COME BACK";
			float nw = dev.mordo.kairo.render.font.Fonts.width(dev.mordo.kairo.render.font.Typeface.MONO_BOLD, note, 8.5f) + 16 * 1.8f + 28;
			Shapes.rect(g, viewWidth / 2 - nw / 2, 24, nw, 28, 14, dev.mordo.kairo.render.Colors.argb(0.6f * peek, 0x000000), 0, 0);
			dev.mordo.kairo.render.font.Fonts.drawCentered(g, dev.mordo.kairo.render.font.Typeface.MONO_BOLD, note, viewWidth / 2, 38, 8.5f,
				dev.mordo.kairo.render.Colors.argb(0.85f * peek, 0xFFFFFF));
		}
	}

	// ---- input ----

	@Override
	protected boolean onClick(float x, float y, int button) {
		dev.mordo.kairo.api.MenuLook look = dev.mordo.kairo.api.Addons.activeLook();
		if (look != null && button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
			String hit = null;
			try {
				hit = look.windowButton(x, y);
			} catch (Throwable t) {
				dev.mordo.kairo.api.Addons.lookFailed(look, t);
			}
			if (hit != null) {
				dev.mordo.kairo.sound.UiSounds.click();
				switch (hit) {
					case "close", "minimize" -> onClose();
					case "maximize" -> PanelPage.toggleMaximized();
					default -> {
					}
				}
				return true;
			}
		}
		return host.mouseClicked(x, y, button) || current.onClick(x, y, button);
	}

	@Override
	protected boolean onRelease(float x, float y, int button) {
		return host.mouseReleased(x, y, button) || current.onRelease(x, y, button);
	}

	@Override
	protected boolean onDrag(float x, float y, int button, float dx, float dy) {
		return host.mouseDragged(x, y, button) || current.onDrag(x, y, button);
	}

	@Override
	protected boolean onScroll(float x, float y, float amount) {
		return host.mouseScrolled(x, y, amount) || current.onScroll(x, y, amount);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (isClosing()) {
			return true;
		}
		if (host.keyPressed(event) || current.keyPressed(event)) {
			return true;
		}
		if (ClientKeybinds.INSTANCE.openMenu.get().matchesKey(event.key())) {
			onClose();
			return true;
		}
		if (event.isEscape()) {
			if (!current.onEscape()) {
				onClose();
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		return !isClosing() && (host.charTyped(event) || current.charTyped(event));
	}
}
