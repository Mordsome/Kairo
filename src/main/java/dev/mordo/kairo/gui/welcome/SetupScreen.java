package dev.mordo.kairo.gui.welcome;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.core.ClientInfo;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Edition;
import dev.mordo.kairo.core.MainMenuSettings;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.IconRenderer;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.main.MainMenuBase;
import dev.mordo.kairo.gui.pictures.PictureKeys;
import dev.mordo.kairo.gui.pictures.Pictures;
import dev.mordo.kairo.gui.preview.PlayerScene;
import dev.mordo.kairo.gui.preview.PreviewStage;
import dev.mordo.kairo.gui.widgets.Binding;
import dev.mordo.kairo.gui.widgets.Button;
import dev.mordo.kairo.gui.widgets.ToggleSwitch;
import dev.mordo.kairo.gui.widgets.Widget;
import dev.mordo.kairo.hud.HudPresets;
import dev.mordo.kairo.part.EditionStyle;
import dev.mordo.kairo.part.PartHooks;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Easing;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import dev.mordo.kairo.sound.UiSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * The first start's setup: three steps and a finish. Kairo: your colour, your main menu and HUD, comfort. Kairo Void:
 * a look, how much effect, comfort. Every choice applies live; Skip setup keeps the defaults and goes to the finish.
 */
public final class SetupScreen extends MainMenuBase {
	private static final int STEPS = 3;
	private static final int[] PALETTE = {
		0xFF7FD8FF, 0xFF6C8CFF, 0xFFB07BFF, 0xFFFF6FB5, 0xFFFF6B6B, 0xFFFF9A52,
		0xFFFFC94D, 0xFFA6E35A, 0xFF5CF2B0, 0xFF3FD0D4, 0xFFF4F8FB, 0xFFFF4D5E
	};
	private static final String[] PALETTE_NAMES = {
		"Ice", "Indigo", "Violet", "Rose", "Coral", "Orange", "Gold", "Lime", "Mint", "Teal", "Snow", "Ruby"
	};
	private static final String[] MENU_NAMES = {"Kairo", "Dock", "Orbit", "Minecraft"};
	private static final String[] MENU_LINES = {"Rows, and cards for your last world", "A big clock and a magnifying dock",
		"Your menu as planets in orbit", "The classic title, in the Kairo look"};

	private final boolean isVoid = Edition.isVoid();
	/** 0-2: the steps; 3: the finish. */
	private int step;
	private final Animation stepAnim = new Animation(1);
	private final Animation exit = new Animation(0);
	private boolean exiting;
	private final Button next;
	private final Button back;
	private final Button skip;
	private final Button enter;
	private final List<Widget> swatches = new ArrayList<>();
	private final List<Widget> menus = new ArrayList<>();
	private final List<Widget> huds = new ArrayList<>();
	private final List<Widget> presets = new ArrayList<>();
	private final List<Widget> quality = new ArrayList<>();
	private final List<Toggle> comfort = new ArrayList<>();
	private final dev.mordo.kairo.gui.widgets.WallpaperSwatches wallpaperRow = new dev.mordo.kairo.gui.widgets.WallpaperSwatches(false);
	private final PreviewStage stage = new PreviewStage();
	private final PlayerScene player = new PlayerScene(Blocks.AIR, null, false).span(3.1f);
	private final ToggleSwitch sampleSwitch = new ToggleSwitch(new Binding<>() {
		@Override
		public Boolean get() {
			return true;
		}

		@Override
		public void set(Boolean value) {
		}
	});

	SetupScreen() {
		super(Component.literal(Edition.isVoid() ? "Kairo Void setup" : "Setup"), null);
		next = new Button("Continue", Icon.ARROW_RIGHT, Button.Style.PRIMARY, this::next).textSize(13.5f);
		back = new Button("Back", Icon.ARROW_LEFT, Button.Style.GHOST, this::back).textSize(13);
		skip = new Button("Skip setup", null, Button.Style.GHOST, () -> go(STEPS)).textSize(12);
		enter = new Button("Enter " + (isVoid ? "Kairo Void" : ClientInfo.NAME), Icon.ARROW_RIGHT, Button.Style.PRIMARY, this::enter).textSize(14);
		for (int i = 0; i < PALETTE.length; i++) {
			swatches.add(new Swatch(PALETTE[i], PALETTE_NAMES[i]));
		}
		for (int i = 0; i < 4; i++) {
			int kind = i;
			String key = PictureKeys.menu(PictureKeys.MENUS.get(i));
			menus.add(new Card(MENU_NAMES[i], MENU_LINES[i], 0, null, () -> menuStyle() == kind, () -> setMenuStyle(kind),
				(g, x, y, w, h, a) -> Pictures.draw(g, key, x, y, w, h, 10, a), 0));
		}
		for (HudPresets.Preset p : HudPresets.ALL) {
			String key = PictureKeys.hud(p.id());
			huds.add(new Card(p.name(), p.line(), 0, null, () -> HudPresets.current() == p, () -> HudPresets.apply(p),
				(g, x, y, w, h, a) -> Pictures.draw(g, key, x, y, w, h, 10, a), 0));
		}
		for (EditionStyle.Pick p : PartHooks.style.welcomePresets()) {
			presets.add(new Card(p.name(), p.description(), p.color(), null, p.chosen(), p.apply(), p.art() == null ? null : p.art()::draw, 0));
		}
		List<EditionStyle.Pick> levels = PartHooks.style.welcomeQuality();
		for (int i = 0; i < levels.size(); i++) {
			EditionStyle.Pick p = levels.get(i);
			quality.add(new Card(p.name(), p.description(), 0, p.tag(), p.chosen(), p.apply(), null, i + 1));
		}
		ClientSettings s = ClientSettings.INSTANCE;
		comfort.add(new Toggle("Fewer flashes", "Tones down explosions, hits, lightning and the totem blast.", new ToggleSwitch(Binding.normal(s.reduceFlashing))));
		comfort.add(new Toggle("Reduce motion", "Fades only: no sliding, scaling or spinning in menus.", new ToggleSwitch(Binding.normal(s.reduceMotion))));
		comfort.add(new Toggle("Menu sounds", "Soft clicks and swooshes in Kairo's menus.", new ToggleSwitch(new Binding<>() {
			@Override
			public Boolean get() {
				return s.menuSounds.floatValue() > 0.01f;
			}

			@Override
			public void set(Boolean on) {
				s.menuSounds.set(on ? 0.6 : 0.0);
			}
		})));
		comfort.add(new Toggle("Check for updates", "Off: " + ClientInfo.NAME + " never goes online by itself. On: it tells you when a new version is out.",
			new ToggleSwitch(Binding.normal(s.checkUpdates))));
	}

	/** Loads the setup's pictures early (while the warning and the intro are up). */
	static void prepare() {
		for (String id : PictureKeys.MENUS) {
			Pictures.warm(PictureKeys.menu(id), 202, 114, 10);
		}
		for (String id : PictureKeys.HUDS) {
			Pictures.warm(PictureKeys.hud(id), 202, 114, 10);
		}
	}

	// ---- the main menu style (Custom is in Look → Wallpaper: it needs the editor) ----

	private static int menuStyle() {
		if (!ClientSettings.INSTANCE.customMainMenu.isOn()) {
			return 3;
		}
		return switch (MainMenuSettings.INSTANCE.layout.get()) {
			case DOCK -> 1;
			case ORBIT -> 2;
			default -> 0;
		};
	}

	private static void setMenuStyle(int kind) {
		if (kind == 3) {
			ClientSettings.INSTANCE.customMainMenu.set(false);
			return;
		}
		ClientSettings.INSTANCE.customMainMenu.set(true);
		MainMenuSettings.INSTANCE.layout.set(new MainMenuSettings.Layout[]{MainMenuSettings.Layout.CLASSIC,
			MainMenuSettings.Layout.DOCK, MainMenuSettings.Layout.ORBIT}[kind]);
	}

	// ---- moving between steps ----

	private void go(int target) {
		if (target == step || target < 0 || target > STEPS) {
			return;
		}
		step = target;
		stepAnim.set(0).animateTo(1, 420, Easing.UI);
		host.reset();
		UiSounds.click();
	}

	private void next() {
		if (step >= STEPS) {
			enter();
		} else {
			go(step + 1);
		}
	}

	private void back() {
		go(step - 1);
	}

	/** Fades the setup out, then the main menu builds itself (or Minecraft carries on where its own first screen would). */
	private void enter() {
		if (exiting) {
			return;
		}
		exiting = true;
		UiSounds.pvp(true);
		exit.set(0).animateTo(1, 420, Easing.IN_CUBIC);
	}

	@Override
	protected boolean onKey(KeyEvent event) {
		if (exiting) {
			return true;
		}
		if (event.isConfirmation()) {
			next();
			return true;
		}
		return false;
	}

	/** Esc is Back (and does nothing on the first step). */
	@Override
	public void onClose() {
		if (!exiting) {
			back();
		}
	}

	@Override
	protected boolean drawsPanorama() {
		return true;
	}

	@Override
	protected boolean blurredBackdrop() {
		return true;
	}

	// ---- drawing ----

	@Override
	protected void drawContent(GuiGraphicsExtractor g, float mx, float my, float fade, boolean live) {
		if (exiting && exit.value() >= 1) {
			exiting = false;
			Screen target = FirstStart.finish();
			if (target != null || Minecraft.getInstance().level != null) {
				Minecraft.getInstance().gui.setScreen(target);
			}
			return;
		}
		float out = 1 - exit.value();
		fade *= out;
		live &= !exiting;
		if (isVoid) {
			// Kairo Void: its flat dark look over a soft galaxy tint.
			Shapes.shadow(g, viewWidth * 0.2f, viewHeight * 0.1f, viewWidth * 0.6f, viewHeight * 0.8f, 300, 380,
				Colors.argb(0.10f * fade, Theme.accent() & 0xFFFFFF));
		}
		float a = fade * stepAnim.value();
		if (isVoid && step == 1) {
			// Behind the "How much effect?" cards, the effects of the level you pick.
			PartHooks.style.welcomeBackdrop(g, 0, 0, viewWidth, viewHeight, a);
		}
		topBar(g, mx, my, fade, live);
		switch (step) {
			case 0 -> {
				if (isVoid) {
					looks(g, mx, my, a, live);
				} else {
					colour(g, mx, my, a, live);
				}
			}
			case 1 -> {
				if (isVoid) {
					effect(g, mx, my, a, live);
				} else {
					menuAndHud(g, mx, my, a, live);
				}
			}
			case 2 -> comfort(g, mx, my, a, live);
			default -> finish(g, mx, my, a, live);
		}
		if (step < STEPS) {
			float by = viewHeight - 84;
			float nw = next.preferredWidth() + 40;
			next.bounds(viewWidth - 64 - nw, by, nw, 46);
			put(next, g, mx, my, fade, live);
			if (step > 0) {
				float bw = back.preferredWidth() + 28;
				back.bounds(64, by, bw, 46);
				put(back, g, mx, my, fade, live);
			}
		}
	}

	private void topBar(GuiGraphicsExtractor g, float mx, float my, float a, boolean live) {
		drawLogo(g, 66, 50, 13, a);
		Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, isVoid ? "Kairo Void setup" : "Setup", 90, 50, 17, Theme.text(1, a));
		if (step >= STEPS) {
			return;
		}
		float cx = viewWidth / 2;
		float pw = 64;
		float gap = 8;
		float total = STEPS * pw + (STEPS - 1) * gap;
		int accent = Theme.accent() | 0xFF000000;
		for (int i = 0; i < STEPS; i++) {
			float x = cx - total / 2 + i * (pw + gap);
			Shapes.rect(g, x, 44, pw, 4, 2, Colors.argb(0.16f * a, 0xFFFFFF));
			if (i <= step) {
				float k = i == step ? stepAnim.value() : 1;
				Shapes.rect(g, x, 44, pw * k, 4, 2, Colors.multiplyAlpha(accent, a));
			}
		}
		Fonts.draw(g, Typeface.MONO_BOLD, "STEP " + (step + 1) + " OF " + STEPS, cx, 64, 8.5f, Theme.text(0.5f, a), Fonts.Align.CENTER, 2, false);
		float sw = skip.preferredWidth() + 24;
		skip.bounds(viewWidth - 48 - sw, 32, sw, 36);
		put(skip, g, mx, my, a, live);
	}

	private void heading(GuiGraphicsExtractor g, String title, String line, float a) {
		float cx = viewWidth / 2;
		float rise = Animation.motion((1 - stepAnim.value()) * 10, 0);
		Fonts.draw(g, Typeface.OUTFIT_BOLD, title, cx, 150 + rise, 40, Theme.text(1, a), Fonts.Align.CENTER, 0, false);
		Fonts.draw(g, Typeface.OUTFIT_REGULAR, line, cx, 194 + rise, 15, Theme.text(0.6f, a), Fonts.Align.CENTER, 0, false);
	}

	// ---- Kairo, step 1: your colour ----

	private void colour(GuiGraphicsExtractor g, float mx, float my, float a, boolean live) {
		heading(g, "Pick your colour", "It lights up the ring, your menus and your HUD. Change it any time in Look.", a);
		float cx = viewWidth / 2;
		boolean wallpaper = dev.mordo.kairo.render.background.WallpaperColors.isCustom();
		float size = wallpaper ? 58 : 64;
		float gap = 26;
		int perRow = 6;
		float rowW = perRow * size + (perRow - 1) * gap;
		float top = wallpaper ? 238 : 252;
		for (int i = 0; i < swatches.size(); i++) {
			float x = cx - rowW / 2 + (i % perRow) * (size + gap);
			float y = top + (i / perRow) * (size + 38);
			swatches.get(i).bounds(x, y, size, size);
			put(swatches.get(i), g, mx, my, a, live);
		}
		float sy = top + 2 * (size + 38) + 18;
		if (wallpaper) {
			// Your own background's colours, as an extra row.
			wallpaperRow.render(g, cx - 280, sy, 560, a, widget -> put(widget, g, mx, my, a, live));
			sy += 92;
		}
		// A sample strip in the colour.
		float w = 660;
		float x = cx - w / 2;
		int accent = Theme.accent() | 0xFF000000;
		Shapes.glassRect(g, x, sy, w, 84, 20, Theme.glassTint(), 0x26FFFFFF, 1.25f, a);
		Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, colourName() + " looks like this", x + 26, sy + 32, 16, Theme.text(1, a));
		Fonts.draw(g, Typeface.OUTFIT_REGULAR, "On buttons, switches and your HUD", x + 26, sy + 54, 12, Theme.text(0.55f, a));
		float rx = x + w - 26;
		// An FPS box, as on the HUD.
		float fw = 84;
		rx -= fw;
		Shapes.rect(g, rx, sy + 26, fw, 32, 4, Colors.argb(0.45f * a, 0x000000));
		Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, "FPS", rx + 12, sy + 42, 13, Colors.argb(a, 0xFFFFFF));
		Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, "144", rx + fw - 12, sy + 42, 13, Colors.multiplyAlpha(accent, a), Fonts.Align.RIGHT, 0, false);
		rx -= 22 + ToggleSwitch.WIDTH * 1.2f;
		sampleSwitch.bounds(rx, sy + 42 - ToggleSwitch.HEIGHT * 0.6f, ToggleSwitch.WIDTH * 1.2f, ToggleSwitch.HEIGHT * 1.2f);
		put(sampleSwitch, g, mx, my, a, false);
		rx -= 22 + 104;
		Shapes.rect(g, rx, sy + 25, 104, 34, 12, Colors.multiplyAlpha(accent, a));
		Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, "Button", rx + 52, sy + 42, 13, Colors.multiplyAlpha(Theme.DARK_TEXT, a), Fonts.Align.CENTER, 0, false);
	}

	private static String colourName() {
		int now = ClientSettings.INSTANCE.accent.argb() | 0xFF000000;
		for (int i = 0; i < PALETTE.length; i++) {
			if (PALETTE[i] == now) {
				return PALETTE_NAMES[i];
			}
		}
		return "Your colour";
	}

	// ---- Kairo, step 2: main menu and HUD ----

	private void menuAndHud(GuiGraphicsExtractor g, float mx, float my, float a, boolean live) {
		heading(g, "Your main menu and HUD", "Each card shows exactly what you get. Change either later in Look.", a);
		float cw = Math.min(230, (viewWidth - 160 - 3 * 18) / 4);
		float ch = (cw - 28) * 9 / 16 + 14 + 64;
		group(g, "MAIN MENU", menus, 244, cw, ch, mx, my, a, live);
		group(g, "HUD", huds, 244 + ch + 52, cw, ch, mx, my, a, live);
	}

	private void group(GuiGraphicsExtractor g, String label, List<Widget> cards, float y, float cw, float ch, float mx, float my, float a, boolean live) {
		float gap = 18;
		float total = cards.size() * cw + (cards.size() - 1) * gap;
		float x = viewWidth / 2 - total / 2;
		Fonts.draw(g, Typeface.MONO_BOLD, label, x + 2, y, 9, Theme.text(0.5f, a), Fonts.Align.LEFT, 2, false);
		layout(g, cards, x, y + 16, cw, ch, gap, mx, my, a, live);
	}

	private void layout(GuiGraphicsExtractor g, List<Widget> cards, float x, float y, float cw, float ch, float gap, float mx, float my, float a, boolean live) {
		for (Widget card : cards) {
			card.bounds(x, y, cw, ch);
			put(card, g, mx, my, a, live);
			x += cw + gap;
		}
	}

	// ---- Kairo Void, step 1: a look ----

	private void looks(GuiGraphicsExtractor g, float mx, float my, float a, boolean live) {
		heading(g, "Pick a look", "Colours, sky, HUD and crystals in one click. Change any of it later in Look and Visuals.", a);
		float gap = 16;
		float cw = Math.min(206, (viewWidth - 140 - 5 * gap) / 6);
		float ch = (cw - 28) * 9 / 16 + 14 + 64;
		int perRow = 6;
		for (int row = 0; row * perRow < presets.size(); row++) {
			List<Widget> line = presets.subList(row * perRow, Math.min(presets.size(), (row + 1) * perRow));
			float total = line.size() * cw + (line.size() - 1) * gap;
			layout(g, line, viewWidth / 2 - total / 2, 236 + row * (ch + 18), cw, ch, gap, mx, my, a, live);
		}
	}

	// ---- Kairo Void, step 2: how much effect ----

	private void effect(GuiGraphicsExtractor g, float mx, float my, float a, boolean live) {
		heading(g, "How much effect?", "Sets every effect at once. In game, J turns all visuals off and back on.", a);
		float cw = Math.min(250, (viewWidth - 160 - 3 * 18) / 4);
		float total = 4 * cw + 3 * 18;
		layout(g, quality, viewWidth / 2 - total / 2, 270, cw, 250, 18, mx, my, a, live);
	}

	// ---- step 3: comfort ----

	private record Toggle(String title, String line, ToggleSwitch toggle) {
	}

	private void comfort(GuiGraphicsExtractor g, float mx, float my, float a, boolean live) {
		heading(g, "Make it comfortable", "Four switches. Everything else lives in Look, Visuals and Settings.", a);
		float cx = viewWidth / 2;
		float w = 660;
		float x = cx - w / 2;
		float y = 262;
		if (FirstStart.introSkipped()) {
			String note = "You skipped the intro, so Fewer flashes is on";
			float nw = Fonts.width(Typeface.OUTFIT_MEDIUM, note, 12) + 44;
			int accent = Theme.accent() | 0xFF000000;
			Shapes.rect(g, cx - nw / 2, y - 6, nw, 28, 14, Colors.multiplyAlpha(Colors.withAlpha(accent, 0.14f), a),
				Colors.multiplyAlpha(Colors.withAlpha(accent, 0.5f), a), 1);
			IconRenderer.draw(g, Icon.INFO, cx - nw / 2 + 16, y + 8, 12, Colors.multiplyAlpha(accent, a), 2f);
			Fonts.draw(g, Typeface.OUTFIT_MEDIUM, note, cx - nw / 2 + 30, y + 8, 12, Theme.text(0.85f, a));
			y += 40;
		}
		Shapes.glassRect(g, x, y, w, comfort.size() * 70 + 16, 22, Theme.glassTint(), 0x26FFFFFF, 1.25f, a);
		for (int i = 0; i < comfort.size(); i++) {
			Toggle tg = comfort.get(i);
			float ry = y + 8 + i * 70;
			Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, tg.title(), x + 26, ry + 26, 15, Theme.text(1, a));
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, Fonts.ellipsize(Typeface.OUTFIT_REGULAR, tg.line(), 11.5f, w - 140), x + 26, ry + 47, 11.5f, Theme.text(0.58f, a));
			tg.toggle().bounds(x + w - 26 - ToggleSwitch.WIDTH * 1.2f, ry + 35 - ToggleSwitch.HEIGHT * 0.6f, ToggleSwitch.WIDTH * 1.2f, ToggleSwitch.HEIGHT * 1.2f);
			put(tg.toggle(), g, mx, my, a, live);
			if (i < comfort.size() - 1) {
				Shapes.rect(g, x + 22, ry + 69, w - 44, 1, 0, Colors.argb(0.06f * a, 0xFFFFFF));
			}
		}
	}

	// ---- the finish ----

	private void finish(GuiGraphicsExtractor g, float mx, float my, float a, boolean live) {
		// On the left: your player in a spotlight, turning slowly, with your cape.
		float lx = viewWidth * 0.06f;
		float lw = viewWidth * 0.42f;
		float top = 120;
		float lh = viewHeight - 200;
		float scx = lx + lw / 2;
		int accent = Theme.accent() | 0xFF000000;
		// A soft spotlight from above, and its pool of light on the floor.
		Shapes.shadow(g, scx - 160, top - 40, 320, lh * 0.95f, 160, 140, Colors.argb(0.06f * a, 0xFFFFFF));
		// Where the feet are: the frame's centre is a little above the hips (PlayerScene's target), tilted 24°.
		float floorY = top + lh / 2 + 0.95f * Math.min(lw / 3.1f, lh / (3.1f * 0.62f)) * 0.91f;
		Shapes.shadow(g, scx - 100, floorY - 10, 200, 20, 10, 56, Colors.multiplyAlpha(Colors.withAlpha(Colors.lerp(accent, 0xFFFFFFFF, 0.5f), 0.35f), a));
		stage.render(g, player, lx, top, lw, lh, unit, a);
		// On the right.
		float x = viewWidth * 0.54f;
		float y = viewHeight / 2 - 190;
		Fonts.draw(g, Typeface.MONO_BOLD, "ALL SET", x, y, 11, Colors.multiplyAlpha(accent, a), Fonts.Align.LEFT, 3, false);
		Fonts.draw(g, Typeface.OUTFIT_BOLD, "You're in.", x, y + 54, 54, Theme.text(1, a));
		Fonts.draw(g, Typeface.OUTFIT_REGULAR, "Three keys worth remembering:", x, y + 112, 15, Theme.text(0.6f, a));
		String menuKey = dev.mordo.kairo.core.keybinds.ClientKeybinds.INSTANCE.openMenu.get().displayName().getString();
		String[][] keys = isVoid
			? new String[][]{{menuKey, "The ring: mods, visuals, cosmetics and your HUD layout"}, {"J", "All visuals off, and back on"}, {"B", "Emote wheel"}}
			: new String[][]{{menuKey, "The ring: mods, visuals, cosmetics and your HUD layout"}, {"B", "Emote wheel"}, {"F5", "See yourself and your cosmetics"}};
		float ky = y + 150;
		for (String[] k : keys) {
			float kw = Math.max(46, Fonts.width(Typeface.MONO_BOLD, k[0].toUpperCase(java.util.Locale.ROOT), 11, 1) + 26);
			Shapes.rect(g, x, ky, kw, 38, 9, Colors.multiplyAlpha(Colors.withAlpha(accent, 0.16f), a),
				Colors.multiplyAlpha(Colors.withAlpha(accent, 0.7f), a), 1.25f);
			Shapes.rect(g, x + 1, ky + 33, kw - 2, 4, 3, Colors.multiplyAlpha(Colors.withAlpha(accent, 0.25f), a));
			Fonts.draw(g, Typeface.MONO_BOLD, k[0].toUpperCase(java.util.Locale.ROOT), x + kw / 2, ky + 18, 11, Colors.multiplyAlpha(accent, a), Fonts.Align.CENTER, 1, false);
			Fonts.draw(g, Typeface.OUTFIT_MEDIUM, k[1], x + kw + 18, ky + 19, 14, Theme.text(0.9f, a));
			ky += 56;
		}
		float ew = enter.preferredWidth() + 44;
		enter.bounds(x, ky + 26, ew, 50);
		put(enter, g, mx, my, a, live);
		Fonts.draw(g, Typeface.OUTFIT_REGULAR, "Capes and wings are waiting in Cosmetics.", x + ew + 20, ky + 51, 12.5f, Theme.text(0.5f, a));
	}

	@Override
	protected boolean onContentClick(float x, float y, int button) {
		return step == STEPS && stage.mouseClicked(x, y);
	}

	@Override
	protected boolean onDrag(float x, float y, int button, float dx, float dy) {
		if (step == STEPS) {
			stage.mouseDragged(x, y);
			return true;
		}
		return false;
	}

	@Override
	protected boolean onRelease(float x, float y, int button) {
		stage.mouseReleased();
		return false;
	}

	/** The Kairo mark, small, in the top bar. */
	static void drawLogo(GuiGraphicsExtractor g, float cx, float cy, float r, float a) {
		int accent = Theme.accent() | 0xFF000000;
		float pi = (float) Math.PI;
		float gap = 0.82f;
		Shapes.arc(g, cx, cy, r, r * 0.17f, -pi / 2 + gap, pi * 2 - gap * 2, Colors.multiplyAlpha(accent, a));
		Shapes.arc(g, cx, cy, r, r * 0.17f, -pi / 2 - 0.3f, 0.6f, Colors.multiplyAlpha(Theme.pvpAccent() | 0xFF000000, a));
		Shapes.circle(g, cx, cy, r * 0.32f, Colors.multiplyAlpha(accent, a));
	}

	// ---- widgets ----

	/**
	 * A card: a picture (or a 1-4 meter) on top, a colour dot, its name and a line under it, and a tag; an accent ring
	 * when chosen.
	 */
	private static final class Card extends Widget {
		interface Art {
			void draw(GuiGraphicsExtractor g, float x, float y, float w, float h, float a);
		}

		private final String title;
		private final String line;
		private final int dot;
		private final @org.jspecify.annotations.Nullable String tag;
		private final BooleanSupplier chosen;
		private final Runnable action;
		private final @org.jspecify.annotations.Nullable Art art;
		private final int meter;
		private final Animation pick = new Animation(0);

		Card(String title, String line, int dot, @org.jspecify.annotations.Nullable String tag, BooleanSupplier chosen, Runnable action,
			 @org.jspecify.annotations.Nullable Art art, int meter) {
			this.title = title;
			this.line = line;
			this.dot = dot;
			this.tag = tag;
			this.chosen = chosen;
			this.action = action;
			this.art = art;
			this.meter = meter;
		}

		@Override
		protected void draw(GuiGraphicsExtractor g, float mx, float my, float fade) {
			boolean on = chosen.getAsBoolean();
			pick.animateTo(on ? 1 : 0, 220);
			float p = pick.value();
			float hv = hover.value();
			int accent = Theme.accent() | 0xFF000000;
			float lift = Animation.motion(hv * 3, 0);
			float cy = y - lift;
			Shapes.shadow(g, x, cy + 10, w, h, 18, 22, Colors.argb((0.25f + 0.2f * hv) * fade, 0));
			Shapes.rect(g, x, cy, w, h, 18, Colors.multiplyAlpha(Colors.lerp(Colors.argb(0.06f + 0.04f * hv, 0xFFFFFF), Colors.withAlpha(accent, 0.14f), p), fade),
				Colors.multiplyAlpha(Colors.lerp(Colors.argb(0.12f + 0.14f * hv, 0xFFFFFF), Colors.withAlpha(accent, 0.9f), p), fade), 1 + p);
			float artH = h - 64;
			if (art != null) {
				art.draw(g, x + 14, cy + 14, w - 28, artH - 14, fade);
			} else if (meter > 0) {
				meter(g, x + 14, cy + 14, w - 28, artH - 14, fade, accent);
			}
			float tx = x + 18;
			if (dot != 0) {
				Shapes.circle(g, tx + 5, cy + h - 38, 5, Colors.multiplyAlpha(dot | 0xFF000000, fade));
				tx += 18;
			}
			Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, Fonts.ellipsize(Typeface.OUTFIT_SEMIBOLD, title, 16, x + w - 18 - tx), tx, cy + h - 38, 16, Theme.text(1, fade));
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, Fonts.ellipsize(Typeface.OUTFIT_REGULAR, line, 11.5f, w - 36), x + 18, cy + h - 18, 11.5f,
				Theme.text(0.58f, fade));
			if (p > 0.01f) {
				Shapes.circle(g, x + w - 24, cy + 24, 10 * p, Colors.multiplyAlpha(accent, fade));
				IconRenderer.draw(g, Icon.CHECK, x + w - 24, cy + 24, 13 * p, Colors.multiplyAlpha(Theme.DARK_TEXT, fade), 3f);
			}
		}

		/** A 1-4 bar meter and the card's tag. */
		private void meter(GuiGraphicsExtractor g, float ax, float ay, float aw, float ah, float fade, int accent) {
			Shapes.rect(g, ax, ay, aw, ah, 12, Colors.argb(0.3f * fade, 0x000000));
			float bw = 16;
			float gap = 8;
			float total = 4 * bw + 3 * gap;
			float bx = ax + aw / 2 - total / 2;
			float base = ay + ah * 0.66f;
			for (int i = 0; i < 4; i++) {
				float bh = 18 + i * 14;
				int c = i < meter ? Colors.multiplyAlpha(accent, fade) : Colors.argb(0.14f * fade, 0xFFFFFF);
				Shapes.rect(g, bx + i * (bw + gap), base - bh, bw, bh, 4, c);
			}
			if (tag != null) {
				Fonts.draw(g, Typeface.MONO_BOLD, tag, ax + aw / 2, ay + ah - 18, 9, Theme.text(0.75f, fade), Fonts.Align.CENTER, 2, false);
			}
		}

		@Override
		public boolean mouseClicked(float mx, float my, int button) {
			if (button != InputConstants.MOUSE_BUTTON_LEFT || !contains(mx, my)) {
				return false;
			}
			UiSounds.click();
			action.run();
			return true;
		}
	}

	/** A colour dot with its name. */
	private static final class Swatch extends Widget {
		private final int color;
		private final String name;
		private final Animation pick = new Animation(0);

		Swatch(int color, String name) {
			this.color = color;
			this.name = name;
		}

		@Override
		protected void draw(GuiGraphicsExtractor g, float mx, float my, float fade) {
			boolean on = (ClientSettings.INSTANCE.accent.argb() | 0xFF000000) == color;
			pick.animateTo(on ? 1 : 0, 220);
			float p = pick.value();
			float hv = hover.value();
			float cx = x + w / 2;
			float cy = y + w / 2;
			float r = w / 2 - 6 + hv * 2;
			Shapes.shadow(g, cx - r, cy - r, r * 2, r * 2, r, 14 + 10 * p, Colors.multiplyAlpha(Colors.withAlpha(color, 0.35f + 0.35f * p), fade));
			Shapes.circle(g, cx, cy, r, Colors.multiplyAlpha(color, fade));
			if (p > 0.01f) {
				Shapes.ring(g, cx, cy, r + 5, 2f, Colors.multiplyAlpha(Colors.withAlpha(0xFFFFFFFF, p), fade));
			}
			Fonts.drawCentered(g, Typeface.OUTFIT_MEDIUM, name, cx, y + w + 12, 11, Theme.text(0.45f + 0.4f * Math.max(p, hv), fade));
		}

		@Override
		public boolean mouseClicked(float mx, float my, int button) {
			if (button != InputConstants.MOUSE_BUTTON_LEFT || !contains(mx, my)) {
				return false;
			}
			UiSounds.click();
			ClientSettings.INSTANCE.accent.set(color);
			ClientSettings.INSTANCE.accentOn.set(true);
			return true;
		}
	}
}
