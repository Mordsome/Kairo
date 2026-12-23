package dev.mordo.kairo.gui.menu;

import dev.mordo.kairo.core.ClientInfo;
import dev.mordo.kairo.core.Module;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.core.SettingHolder;
import dev.mordo.kairo.core.config.ConfigManager;
import dev.mordo.kairo.core.settings.KeybindSetting;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.gui.ClientScreens;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.IconRenderer;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.Toasts;
import dev.mordo.kairo.gui.widgets.Button;
import dev.mordo.kairo.gui.widgets.NavItem;
import dev.mordo.kairo.gui.widgets.ScrollState;
import dev.mordo.kairo.gui.widgets.SettingsList;
import dev.mordo.kairo.gui.widgets.TextField;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Client settings: every keybind in one list, config profiles, and an about page. */
public final class SettingsPage extends PanelPage {
	private enum Tab {
		KEYBINDS("Keybinds", Icon.KEYBOARD),
		PROFILES("Profiles", Icon.FOLDER),
		ABOUT("About", Icon.INFO);

		final String label;
		final Icon icon;

		Tab(String label, Icon icon) {
			this.label = label;
			this.icon = icon;
		}
	}

	private Tab tab = Tab.KEYBINDS;
	private final List<NavItem> nav = new ArrayList<>();
	private final SettingsList keybinds;

	// Profiles
	private List<String> profiles = List.of();
	private final TextField newProfile;
	private final Button create;
	private final Map<String, Button> loadButtons = new HashMap<>();
	private final Map<String, Button> deleteButtons = new HashMap<>();
	private final ScrollState profileScroll = new ScrollState();

	// About
	private final Button renderTest;
	private final Button setupAgain;
	private final Button restartGame;

	// About → Updates (opt-in)
	private final dev.mordo.kairo.gui.widgets.ToggleSwitch checkUpdates =
		new dev.mordo.kairo.gui.widgets.ToggleSwitch(dev.mordo.kairo.gui.widgets.Binding.normal(dev.mordo.kairo.core.ClientSettings.INSTANCE.checkUpdates));
	private final Button updateNow;
	private final Button viewOnGitHub;
	private final ScrollState notesScroll = new ScrollState();
	private float notesX;
	private float notesY;
	private float notesW;
	private float notesH;
	private String wrappedFor = "";
	private float wrappedWidth;
	private List<String> wrappedNotes = List.of();

	SettingsPage(MenuScreen menu) {
		super(menu);
		for (Tab t : Tab.values()) {
			nav.add(new NavItem(t.label, t.icon, null, () -> tab == t, () -> {
				tab = t;
				refreshProfiles();
			}));
		}
		// Grouped under headers: Menus, Visuals, Cosmetics, then one per mod. A key used twice is marked on both.
		java.util.Map<String, List<Setting<?>>> groups = new java.util.LinkedHashMap<>();
		for (SettingHolder holder : ModuleManager.allHolders()) {
			for (Setting<?> setting : holder.settings()) {
				if (setting instanceof KeybindSetting bind && !bind.isLocked()) {
					String owner;
					if (holder instanceof Module module) {
						owner = module.name();
					} else if (holder == dev.mordo.kairo.core.keybinds.ClientKeybinds.INSTANCE && !bind.id().equals("toggle_visuals")) {
						owner = "Menus";
					} else {
						owner = "Visuals";
					}
					groups.computeIfAbsent(owner, k -> new ArrayList<>()).add(bind);
				}
			}
		}
		keybinds = new SettingsList(host, null, List.of(), List.of());
		List<String> first = List.of("Menus", "Visuals", "Cosmetics");
		List<String> owners = new ArrayList<>(groups.keySet());
		owners.sort(java.util.Comparator.comparingInt((String o) -> first.contains(o) ? first.indexOf(o) : first.size())
			.thenComparing(String.CASE_INSENSITIVE_ORDER));
		for (String owner : owners) {
			keybinds.then(owner.toUpperCase(java.util.Locale.ROOT), null, groups.get(owner));
		}

		newProfile = new TextField("New profile name", Icon.PLUS).maxLength(24)
			.allow(c -> Character.isLetterOrDigit(c) || c == '-' || c == '_' || c == ' ')
			.onSubmit(name -> createProfile());
		create = new Button("Create", null, Button.Style.PRIMARY, this::createProfile).textSize(11.5f);
		renderTest = new Button("Open render test", Icon.SPARKLE, Button.Style.SUBTLE, ClientScreens::openRenderTest).textSize(11.5f);
		setupAgain = new Button("Play the first start again", Icon.REFRESH, Button.Style.SUBTLE,
			() -> menu.close(dev.mordo.kairo.gui.welcome.FirstStart.begin(null, null))).textSize(11.5f);
		restartGame = new Button(dev.mordo.kairo.core.Restart.byLauncher() ? "Restart the game" : "Close the game", Icon.REFRESH, Button.Style.SUBTLE,
			dev.mordo.kairo.core.Restart::restart).textSize(11.5f);
		updateNow = new Button("Update", Icon.ARROW_RIGHT, Button.Style.PRIMARY, () -> {
			var release = dev.mordo.kairo.core.update.UpdateChecker.latest();
			if (release != null) {
				dev.mordo.kairo.core.update.UpdateInstaller.install(release);
			}
		}).textSize(12);
		viewOnGitHub = new Button("View on GitHub", Icon.LINK, Button.Style.SUBTLE, () -> {
			var release = dev.mordo.kairo.core.update.UpdateChecker.latest();
			String url = release != null ? release.pageUrl() : "https://github.com/" + dev.mordo.kairo.core.update.UpdateChecker.REPO + "/releases";
			// Only ever this repository's pages.
			if (url.startsWith("https://github.com/" + dev.mordo.kairo.core.update.UpdateChecker.REPO + "/")) {
				try {
					org.lwjgl.sdl.SDLMisc.SDL_OpenURL(url); // the system browser, like FilePicker.openFolder
				} catch (Throwable t) {
					Toasts.show(url, Theme.accent());
				}
			}
		}).textSize(11.5f);
	}

	@Override
	public void show() {
		super.show();
		refreshProfiles();
	}

	/** Switches to the Profiles tab (the Profiles section of the ring). */
	public void showProfiles() {
		tab = Tab.PROFILES;
		refreshProfiles();
	}

	/** Switches to the About tab (used by the visual tour). */
	public void showAbout() {
		tab = Tab.ABOUT;
	}

	@Override
	protected String navLabel() {
		return "SETTINGS";
	}

	@Override
	protected List<NavItem> navItems() {
		return nav;
	}

	private void refreshProfiles() {
		profiles = ConfigManager.listProfiles();
	}

	private void createProfile() {
		String name = newProfile.text().trim();
		if (name.isEmpty()) {
			return;
		}
		String clean = ConfigManager.sanitizeName(name);
		ConfigManager.createProfile(clean);
		newProfile.setText("");
		refreshProfiles();
		Toasts.show("Profile \"" + clean + "\" created", Theme.accent());
	}

	@Override
	protected void renderContent(GuiGraphicsExtractor g, float mx, float my, float fade, boolean live) {
		drawTitle(g, "Settings", tab.label, contentX, fade);
		float top = py + 92;
		float bottom = py + ph - 20;
		switch (tab) {
			case KEYBINDS -> keybinds.render(g, contentX, top, contentW + 14, bottom - top, mx, my, fade, live);
			case PROFILES -> renderProfiles(g, top, bottom, mx, my, fade, live);
			case ABOUT -> renderAbout(g, top, mx, my, fade, live);
		}
	}

	private void renderProfiles(GuiGraphicsExtractor g, float top, float bottom, float mx, float my, float fade, boolean live) {
		// Create row.
		float createW = create.preferredWidth();
		newProfile.bounds(contentX, top, contentW - createW - 10, 36);
		create.bounds(contentX + contentW - createW, top, createW, 36);
		put(newProfile, g, mx, my, fade, live);
		put(create, g, mx, my, fade, live);
		Fonts.draw(g, Typeface.OUTFIT_REGULAR, "A new profile starts as a copy of your current settings.", contentX, top + 52, 10.5f,
			Theme.text(0.5f, fade));

		float listTop = top + 72;
		Fonts.draw(g, Typeface.MONO_BOLD, "PROFILES", contentX, listTop + 6, 8.5f, Theme.text(0.45f, fade), Fonts.Align.LEFT, 2f, false);
		listTop += 22;
		float rowH = 52;
		profileScroll.setSizes(profiles.size() * (rowH + 8), bottom - listTop);
		g.enableScissor((int) contentX - 2, (int) listTop, (int) (contentX + contentW + 2), (int) bottom);
		try {
			float y = listTop - profileScroll.value();
			for (String name : profiles) {
				boolean active = name.equals(ConfigManager.activeProfile());
				Shapes.rect(g, contentX, y, contentW, rowH, 14,
					Colors.multiplyAlpha(active ? Colors.withAlpha(Theme.accent(), 0.10f) : Theme.SURFACE, fade),
					Colors.multiplyAlpha(active ? Colors.withAlpha(Theme.accent(), 0.3f) : Theme.BORDER, fade), 1);
				IconRenderer.draw(g, Icon.USER, contentX + 26, y + rowH / 2, 17, active ? Colors.multiplyAlpha(Theme.accent(), fade) : Theme.text(0.6f, fade), 2f);
				Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, name, contentX + 48, y + rowH / 2, 13.5f, Theme.text(1, fade));
				boolean inView = y + rowH > listTop && y < bottom;
				if (active) {
					float pw = Fonts.width(Typeface.MONO_BOLD, "ACTIVE", 8, 1.2f) + 16;
					Shapes.rect(g, contentX + contentW - 16 - pw, y + rowH / 2 - 10, pw, 20, 10, Colors.multiplyAlpha(Theme.accent(), fade));
					Fonts.draw(g, Typeface.MONO_BOLD, "ACTIVE", contentX + contentW - 16 - pw / 2, y + rowH / 2, 8, Colors.multiplyAlpha(Theme.DARK_TEXT, fade),
						Fonts.Align.CENTER, 1.2f, false);
				} else {
					Button load = loadButtons.computeIfAbsent(name, n -> new Button("Load", null, Button.Style.SUBTLE, () -> {
						ConfigManager.switchProfile(n);
						refreshProfiles();
						Toasts.show("Loaded profile \"" + n + "\"", Theme.accent());
					}).textSize(11));
					Button delete = deleteButtons.computeIfAbsent(name, n -> new Button("", Icon.TRASH, Button.Style.GHOST, () -> {
						ConfigManager.deleteProfile(n);
						refreshProfiles();
					}));
					delete.bounds(contentX + contentW - 14 - 32, y + rowH / 2 - 16, 32, 32);
					float lw = load.preferredWidth();
					load.bounds(delete.x - 8 - lw, y + rowH / 2 - 15, lw, 30);
					if (inView) {
						put(load, g, mx, my, fade, live);
						put(delete, g, mx, my, fade, live);
					}
				}
				y += rowH + 8;
			}
		} finally {
			g.disableScissor();
		}
		profileScroll.drawBar(g, contentX + contentW + 14, listTop, fade);
	}

	// ---- easter egg: click the logo ----
	private float logoX;
	private float logoY;
	private final dev.mordo.kairo.render.Animation logoTurns = new dev.mordo.kairo.render.Animation(0);
	private final dev.mordo.kairo.render.Animation logoPop = new dev.mordo.kairo.render.Animation(0);
	private long sparkleStart;
	private final float[] sparkleAngles = new float[14];
	private final float[] sparkleSpeeds = new float[14];
	private final dev.mordo.kairo.gui.widgets.ToggleSwitch ringSpinToggle =
		new dev.mordo.kairo.gui.widgets.ToggleSwitch(dev.mordo.kairo.gui.widgets.Binding.normal(dev.mordo.kairo.core.ClientSettings.INSTANCE.ringSpin));

	@Override
	public boolean onClick(float mx, float my, int button) {
		if (tab == Tab.ABOUT && button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
			float dx = mx - logoX;
			float dy = my - logoY;
			if (dx * dx + dy * dy <= 36 * 36) {
				clickLogo();
				return true;
			}
		}
		return false;
	}

	private void clickLogo() {
		// Each click adds a full turn; the logo whirls and throws a few sparks.
		logoTurns.animateTo(Math.round(logoTurns.target()) + 1, 950, dev.mordo.kairo.render.Easing.OUT_CUBIC);
		logoPop.set(1).animateTo(0, 600, dev.mordo.kairo.render.Easing.OUT_CUBIC);
		sparkleStart = System.nanoTime();
		java.util.Random random = new java.util.Random();
		for (int i = 0; i < sparkleAngles.length; i++) {
			sparkleAngles[i] = (float) (i * Math.PI * 2 / sparkleAngles.length + random.nextFloat() * 0.4f);
			sparkleSpeeds[i] = 34 + random.nextFloat() * 26;
		}
		dev.mordo.kairo.sound.UiSounds.pvp(true);
		var s = dev.mordo.kairo.core.ClientSettings.INSTANCE;
		if (!s.ringSpinUnlocked.isOn()) {
			s.ringSpinUnlocked.set(true);
			s.ringSpin.set(true);
			Toasts.show("Easter egg found: the ring now spins! Drag or flick it", Theme.pvpAccent());
		}
	}

	private void renderAbout(GuiGraphicsExtractor g, float top, float mx, float my, float fade, boolean live) {
		// Two columns: about on the left, updates on the right.
		float leftW = Math.min(contentW * 0.5f, 480);
		renderUpdates(g, contentX + leftW + 32, top, contentW - leftW - 32, py + ph - 20 - top, mx, my, fade, live);
		float cx = contentX + 40;
		float cy = top + 46;
		logoX = cx;
		logoY = cy;
		// Logo: accent ring with a PvP-coloured arc and a centre dot. Click it...
		float turn = (float) (logoTurns.value() * Math.PI * 2);
		float pop = 1 + logoPop.value() * 0.18f;
		boolean overLogo = (mx - cx) * (mx - cx) + (my - cy) * (my - cy) <= 36 * 36;
		if (overLogo && live) {
			g.requestCursor(com.mojang.blaze3d.platform.cursor.CursorTypes.POINTING_HAND);
		}
		Shapes.arc(g, cx, cy, 26 * pop, 7, (float) Math.toRadians(-54) + turn, (float) Math.toRadians(288), Colors.multiplyAlpha(Theme.accent(), fade));
		Shapes.arc(g, cx, cy, 26 * pop, 7, (float) Math.toRadians(246) + turn, (float) Math.toRadians(48), Colors.multiplyAlpha(Theme.pvpAccent(), fade));
		Shapes.circle(g, cx, cy, 8 * pop, Colors.multiplyAlpha(Theme.accent(), fade));
		float age = (System.nanoTime() - sparkleStart) / 1e9f;
		if (sparkleStart != 0 && age < 0.8f) {
			float k = age / 0.8f;
			for (int i = 0; i < sparkleAngles.length; i++) {
				float r = 30 + sparkleSpeeds[i] * (1 - (1 - k) * (1 - k));
				int color = i % 2 == 0 ? Theme.accent() : Theme.pvpAccent();
				Shapes.circle(g, cx + (float) Math.cos(sparkleAngles[i]) * r, cy + (float) Math.sin(sparkleAngles[i]) * r,
					2.4f * (1 - k), Colors.multiplyAlpha(color, fade * (1 - k)));
			}
		}
		float tx = cx + 50;
		Fonts.draw(g, Typeface.OUTFIT_BOLD, ClientInfo.FULL_NAME, tx, cy - 10, 26, Theme.text(1, fade));
		Fonts.draw(g, Typeface.MONO_MEDIUM, ClientInfo.VERSION + " · Minecraft " + ClientInfo.MC_VERSION + " · Fabric", tx, cy + 18, 10.5f,
			Theme.text(0.6f, fade), Fonts.Align.LEFT, 0.6f, false);

		float y = cy + 70;
		String[] lines = {
			"Made by Mordsome.",
			"Visual and client-side only: no automation, nothing extra sent to servers.",
			"Requires Fabric API and Sodium.",
			"Fonts: Outfit, JetBrains Mono and Pixelify Sans (SIL Open Font License).",
		};
		for (String line : lines) {
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, line, contentX, y, 12, Theme.text(0.75f, fade));
			y += 22;
		}
		y += 10;
		Fonts.draw(g, Typeface.MONO_BOLD, "CONFIG FOLDER", contentX, y, 8.5f, Theme.text(0.45f, fade), Fonts.Align.LEFT, 2f, false);
		String path = FabricLoader.getInstance().getConfigDir().resolve(ClientInfo.MOD_ID).toString();
		Fonts.draw(g, Typeface.MONO_MEDIUM, Fonts.ellipsize(Typeface.MONO_MEDIUM, path, 10.5f, leftW), contentX, y + 20, 10.5f,
			Theme.text(0.7f, fade));
		Fonts.draw(g, Typeface.OUTFIT_REGULAR, "Profile: " + ConfigManager.activeProfile(), contentX, y + 40, 11, Theme.text(0.55f, fade));

		// The render test is a development tool: only in development runs.
		float bw = 0;
		if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
			bw = renderTest.preferredWidth() + 10;
			renderTest.bounds(contentX, y + 64, bw - 10, 34);
			put(renderTest, g, mx, my, fade, live);
		}
		float sw = setupAgain.preferredWidth();
		setupAgain.bounds(contentX + bw, y + 64, sw, 34);
		put(setupAgain, g, mx, my, fade, live);
		// Restart: the Kairo Launcher starts the game again; started any other way, it closes.
		restartGame.bounds(contentX, y + 108, restartGame.preferredWidth(), 34);
		put(restartGame, g, mx, my, fade, live);
		if (!dev.mordo.kairo.core.Restart.byLauncher()) {
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, "Restarting needs the Kairo Launcher", contentX + restartGame.preferredWidth() + 12, y + 128, 10.5f,
				Theme.text(0.45f, fade));
		}

		// Unlocked by the easter egg.
		if (dev.mordo.kairo.core.ClientSettings.INSTANCE.ringSpinUnlocked.isOn()) {
			float ry = y + 156;
			Shapes.rect(g, contentX, ry, leftW, 58, 14, Colors.multiplyAlpha(Colors.withAlpha(Theme.pvpAccent(), 0.08f), fade),
				Colors.multiplyAlpha(Colors.withAlpha(Theme.pvpAccent(), 0.3f), fade), 1);
			IconRenderer.draw(g, Icon.REFRESH, contentX + 26, ry + 29, 18, Colors.multiplyAlpha(Theme.pvpAccent(), fade), 2f);
			Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, "Spinning ring", contentX + 48, ry + 21, 13.5f, Theme.text(1, fade));
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, Fonts.ellipsize(Typeface.OUTFIT_REGULAR, "Drag, flick or scroll the ring menu to spin it. You found the easter egg!",
					10.5f, leftW - 48 - 70), contentX + 48, ry + 39, 10.5f, Theme.text(0.55f, fade));
			ringSpinToggle.bounds(contentX + leftW - 16 - dev.mordo.kairo.gui.widgets.ToggleSwitch.WIDTH, ry + 19,
				dev.mordo.kairo.gui.widgets.ToggleSwitch.WIDTH, dev.mordo.kairo.gui.widgets.ToggleSwitch.HEIGHT);
			put(ringSpinToggle, g, mx, my, fade, live);
		}
	}

	/** Updates: the opt-in switch, what it does, and a newer version with its notes when there is one. */
	private void renderUpdates(GuiGraphicsExtractor g, float x, float y, float w, float h, float mx, float my, float fade, boolean live) {
		boolean on = dev.mordo.kairo.core.ClientSettings.INSTANCE.checkUpdates.isOn();
		if (on && dev.mordo.kairo.core.update.UpdateChecker.state() == dev.mordo.kairo.core.update.UpdateChecker.State.IDLE) {
			dev.mordo.kairo.core.update.UpdateChecker.checkOnce(); // just switched on
		}
		Fonts.draw(g, Typeface.MONO_BOLD, "UPDATES", x, y + 6, 8.5f, Theme.text(0.45f, fade), Fonts.Align.LEFT, 2f, false);

		// The switch and what it does.
		float cy = y + 22;
		List<String> about = wrap(Typeface.OUTFIT_REGULAR, "Once per launch, Kairo asks GitHub for the latest version. It sends nothing about you "
			+ "or your game, and nothing is downloaded or installed until you click Update. Off by default.", 10.5f, w - 32);
		float cardH = 52 + about.size() * 15;
		Shapes.rect(g, x, cy, w, cardH, 14, Colors.multiplyAlpha(Theme.SURFACE, fade), Colors.multiplyAlpha(Theme.BORDER, fade), 1);
		Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, "Check for updates on GitHub", x + 16, cy + 22, 13.5f, Theme.text(1, fade));
		checkUpdates.bounds(x + w - 16 - dev.mordo.kairo.gui.widgets.ToggleSwitch.WIDTH, cy + 12,
			dev.mordo.kairo.gui.widgets.ToggleSwitch.WIDTH, dev.mordo.kairo.gui.widgets.ToggleSwitch.HEIGHT);
		put(checkUpdates, g, mx, my, fade, live);
		for (int i = 0; i < about.size(); i++) {
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, about.get(i), x + 16, cy + 44 + i * 15, 10.5f, Theme.text(0.55f, fade));
		}
		cy += cardH + 18;

		var state = dev.mordo.kairo.core.update.UpdateChecker.state();
		var release = dev.mordo.kairo.core.update.UpdateChecker.latest();
		var stage = dev.mordo.kairo.core.update.UpdateInstaller.stage();
		String status = !on ? ClientInfo.NAME + " " + ClientInfo.VERSION + ". Not checking (Kairo stays offline)."
			: switch (state) {
				case IDLE, CHECKING -> "Checking GitHub…";
				case UP_TO_DATE -> {
					var other = dev.mordo.kairo.core.update.UpdateChecker.elsewhere();
					yield other == null ? "You have the latest version (" + ClientInfo.VERSION + ")."
						: "You have the latest version for Minecraft " + ClientInfo.MC_VERSION + " (" + ClientInfo.VERSION + "). "
						+ ClientInfo.NAME + " " + other.version() + " is out for Minecraft " + other.line() + ".";
				}
				case FAILED -> "Couldn't reach GitHub. Kairo tries again next launch.";
				case AVAILABLE -> "";
			};
		if (!on || state != dev.mordo.kairo.core.update.UpdateChecker.State.AVAILABLE || release == null) {
			for (String line : wrap(Typeface.OUTFIT_REGULAR, status, 12, w)) {
				Fonts.draw(g, Typeface.OUTFIT_REGULAR, line, x, cy + 6, 12, Theme.text(0.7f, fade));
				cy += 17;
			}
			return;
		}

		// A newer version.
		int accent = Theme.accent();
		Fonts.draw(g, Typeface.OUTFIT_BOLD, ClientInfo.NAME + " " + release.version() + " is available", x, cy + 8, 18, Theme.text(1, fade));
		Fonts.draw(g, Typeface.OUTFIT_REGULAR, "You have " + ClientInfo.VERSION + ".", x, cy + 30, 11, Theme.text(0.55f, fade));
		cy += 48;
		String reason = dev.mordo.kairo.core.update.UpdateInstaller.unavailableReason();
		float bx = x;
		switch (stage) {
			case NONE, FAILED -> {
				if (reason == null) {
					updateNow.setLabel(stage == dev.mordo.kairo.core.update.UpdateInstaller.Stage.FAILED ? "Try again" : "Update");
					float uw = updateNow.preferredWidth() + 8;
					updateNow.bounds(bx, cy, uw, 34);
					put(updateNow, g, mx, my, fade, live);
					bx += uw + 10;
				}
			}
			case DOWNLOADING -> {
				float pw = 180;
				Shapes.rect(g, bx, cy + 13, pw, 8, 4, Colors.multiplyAlpha(Theme.TRACK, fade));
				float p = Math.max(0.04f, dev.mordo.kairo.core.update.UpdateInstaller.progress());
				Shapes.rect(g, bx, cy + 13, pw * p, 8, 4, Colors.multiplyAlpha(accent, fade));
				Fonts.draw(g, Typeface.OUTFIT_MEDIUM, "Downloading…", bx + pw + 12, cy + 17, 11.5f, Theme.text(0.7f, fade));
				bx += pw + 110;
			}
			case READY -> {
				Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, "Restart Minecraft to finish the update", bx, cy + 17, 13, Colors.multiplyAlpha(accent, fade));
				bx += Fonts.width(Typeface.OUTFIT_SEMIBOLD, "Restart Minecraft to finish the update", 13) + 18;
			}
		}
		float vw = viewOnGitHub.preferredWidth() + 4;
		viewOnGitHub.bounds(Math.min(bx, x + w - vw), cy, vw, 34);
		put(viewOnGitHub, g, mx, my, fade, live);
		cy += 44;
		String note = stage == dev.mordo.kairo.core.update.UpdateInstaller.Stage.FAILED ? dev.mordo.kairo.core.update.UpdateInstaller.message()
			: reason != null ? reason : "Downloads " + release.jarName() + " from GitHub, checks it against SHA256SUMS.txt, and swaps it in when the game closes.";
		for (String line : wrap(Typeface.OUTFIT_REGULAR, note, 10.5f, w)) {
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, line, x, cy + 4, 10.5f, Theme.text(0.5f, fade));
			cy += 15;
		}
		cy += 12;

		// What's new, as plain text, scrolling.
		Fonts.draw(g, Typeface.MONO_BOLD, "WHAT'S NEW", x, cy + 6, 8.5f, Theme.text(0.45f, fade), Fonts.Align.LEFT, 2f, false);
		cy += 20;
		notesX = x;
		notesY = cy;
		notesW = w;
		notesH = Math.max(40, y + h - cy);
		Shapes.rect(g, x, cy, w, notesH, 12, Colors.multiplyAlpha(Theme.SURFACE, fade), Colors.multiplyAlpha(Theme.BORDER, fade), 1);
		if (!release.notes().equals(wrappedFor) || wrappedWidth != w) {
			wrappedFor = release.notes();
			wrappedWidth = w;
			List<String> lines = new ArrayList<>();
			for (String paragraph : release.notes().split("\n")) {
				lines.addAll(paragraph.isBlank() ? List.of("") : wrap(Typeface.OUTFIT_REGULAR, paragraph, 11, w - 32));
			}
			wrappedNotes = lines;
		}
		float lineH = 17;
		notesScroll.setSizes(wrappedNotes.size() * lineH + 24, notesH);
		g.enableScissor((int) x, (int) cy + 1, (int) (x + w), (int) (cy + notesH - 1));
		try {
			float ly = cy + 18 - notesScroll.value();
			for (String line : wrappedNotes) {
				if (ly > cy - lineH && ly < cy + notesH + lineH) {
					Fonts.draw(g, Typeface.OUTFIT_REGULAR, line, x + 16, ly, 11, Theme.text(0.75f, fade));
				}
				ly += lineH;
			}
		} finally {
			g.disableScissor();
		}
		notesScroll.drawBar(g, x + w + 8, cy, fade);
	}

	/** Splits text into lines no wider than {@code maxW}. */
	private static List<String> wrap(Typeface face, String text, float size, float maxW) {
		List<String> lines = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			String next = line.isEmpty() ? word : line + " " + word;
			if (Fonts.width(face, next, size) > maxW && !line.isEmpty()) {
				lines.add(line.toString());
				line = new StringBuilder(word);
			} else {
				line = new StringBuilder(next);
			}
		}
		if (!line.isEmpty()) {
			lines.add(line.toString());
		}
		return lines;
	}

	@Override
	public boolean onScroll(float mx, float my, float amount) {
		return switch (tab) {
			case KEYBINDS -> keybinds.mouseScrolled(mx, my, amount);
			case PROFILES -> {
				profileScroll.scroll(amount);
				yield true;
			}
			case ABOUT -> {
				if (mx >= notesX && mx <= notesX + notesW && my >= notesY && my <= notesY + notesH) {
					notesScroll.scroll(amount);
					yield true;
				}
				yield false;
			}
		};
	}
}
