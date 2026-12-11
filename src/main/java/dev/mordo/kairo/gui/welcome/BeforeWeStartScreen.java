package dev.mordo.kairo.gui.welcome;

import dev.mordo.kairo.core.ClientInfo;
import dev.mordo.kairo.core.Edition;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.main.MainMenuBase;
import dev.mordo.kairo.gui.widgets.Button;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.Easing;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

import java.util.List;

/**
 * "Before we start": a calm warning before the intro, which has flashing lights, fast motion and loud sound. It takes
 * the place of Minecraft's own first screen and keeps what that screen offers: language, accessibility settings and
 * the narrator, which it reads out by itself.
 */
public final class BeforeWeStartScreen extends MainMenuBase {
	private static final int BACK = 0xFF111113;

	private final Animation column = new Animation(0);
	private final Button play;
	private final Button skip;
	private final Button language;
	private final Button accessibility;
	private final Button narrator;
	private long shownAt;
	private boolean spoke;

	BeforeWeStartScreen() {
		super(Component.literal("Before we start"), null);
		play = new Button("Play the intro", Icon.ARROW_RIGHT, Button.Style.PRIMARY, () -> leave(true)).textSize(13.5f);
		skip = new Button("Skip the intro", null, Button.Style.SUBTLE, () -> leave(false)).textSize(13.5f);
		Minecraft mc = Minecraft.getInstance();
		language = new Button("Language", Icon.GLOBE, Button.Style.GHOST,
			() -> mc.gui.setScreen(new LanguageSelectScreen(this, mc.options, mc.getLanguageManager()))).textSize(12);
		accessibility = new Button("Accessibility settings", Icon.EYE, Button.Style.GHOST,
			() -> mc.gui.setScreen(new AccessibilityOptionsScreen(this, mc.options))).textSize(12);
		narrator = new Button("Narrator · Ctrl + B", Icon.VOLUME, Button.Style.GHOST, BeforeWeStartScreen::cycleNarrator).textSize(12);
		IntroScreen.prepare();
	}

	private static String name() {
		return Edition.isVoid() ? "Kairo Void" : ClientInfo.NAME;
	}

	private static String title() {
		return name() + " starts with a short intro.";
	}

	private static final String BODY = "It has flashing lights, fast motion and loud sound. If that isn't for you, skip it: "
		+ "you'll go straight to a calm setup and won't miss anything.";
	private static final String FOOT = "Shows once. Play it again any time from Settings → About.";

	/** What the narrator reads. */
	private String spoken() {
		return "Before we start. " + title() + " " + BODY + " Press Enter to play the intro, or Escape to skip it. " + FOOT;
	}

	/** The narrator button does what Ctrl + B does: the next narrator mode. */
	private static void cycleNarrator() {
		Minecraft mc = Minecraft.getInstance();
		NarratorStatus now = mc.options.narrator().get();
		NarratorStatus next = NarratorStatus.byId((now.getId() + 1) % NarratorStatus.values().length);
		mc.options.narrator().set(next);
		mc.options.save();
	}

	@Override
	protected void onShown() {
		if (shownAt == 0) {
			shownAt = System.nanoTime();
		}
		column.set(0).animateTo(1, 900, Easing.OUT_CUBIC, 150);
	}

	@Override
	protected boolean drawsPanorama() {
		return false;
	}

	@Override
	protected boolean blurredBackdrop() {
		return false;
	}

	@Override
	protected void drawBackground(GuiGraphicsExtractor g, float partialTick) {
		g.fill(0, 0, g.guiWidth(), g.guiHeight(), BACK);
	}

	@Override
	public Component getNarrationMessage() {
		return Component.literal(spoken());
	}

	private void narrate() {
		if (spoke || shownAt == 0 || System.nanoTime() - shownAt < 1_500_000_000L) {
			return;
		}
		spoke = true;
		Minecraft mc = Minecraft.getInstance();
		if (mc.getNarrator().isActive()) {
			mc.getNarrator().saySystemNow(spoken());
			return;
		}
		// Like Minecraft's own first screen: with the narrator off, say once how to switch it on, if the PC can speak.
		com.mojang.text2speech.Narrator speech = com.mojang.text2speech.Narrator.getNarrator();
		if (speech.active()) {
			speech.say("Before we start. " + title() + " Press Control and B to switch on the narrator.", false,
				mc.options.getFinalSoundSourceVolume(SoundSource.VOICE));
		}
	}

	@Override
	protected void drawContent(GuiGraphicsExtractor g, float mx, float my, float fade, boolean live) {
		narrate();
		float cx = viewWidth / 2;
		float cy = viewHeight / 2;
		// A faint lift of light in the middle.
		Shapes.shadow(g, cx - 420, cy - 260, 840, 520, 260, 320, Colors.argb(0.07f * fade, 0xFFFFFF));
		float k = column.value();
		float a = fade * k;
		float rise = Animation.motion((1 - k) * 14, 0);
		float y = cy - 150 + rise;
		int dot = Edition.isVoid() ? 0xFFB07BFF : Theme.accent() | 0xFF000000;
		float labelW = Fonts.width(Typeface.MONO_BOLD, "BEFORE WE START", 10, 2.5f);
		Shapes.circle(g, cx - labelW / 2 - 12, y, 3.5f, Colors.multiplyAlpha(dot, a));
		Fonts.draw(g, Typeface.MONO_BOLD, "BEFORE WE START", cx + 4, y, 10, Colors.argb(0.6f * a, 0xFFFFFF), Fonts.Align.CENTER, 2.5f, false);
		y += 50;
		Fonts.draw(g, Typeface.OUTFIT_BOLD, title(), cx, y, 36, Colors.argb(a, 0xFFFFFF), Fonts.Align.CENTER, 0, false);
		y += 50;
		List<String> lines = Fonts.wrap(Typeface.OUTFIT_REGULAR, BODY, 17, 600);
		for (String line : lines) {
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, line, cx, y, 17, Colors.argb(0.78f * a, 0xFFFFFF), Fonts.Align.CENTER, 0, false);
			y += 27;
		}
		y += 30;
		float pw = play.preferredWidth() + 36;
		float sw = skip.preferredWidth() + 36;
		float gap = 14;
		float bx = cx - (pw + sw + gap) / 2;
		play.bounds(bx, y, pw, 46);
		skip.bounds(bx + pw + gap, y, sw, 46);
		put(play, g, mx, my, a, live);
		put(skip, g, mx, my, a, live);
		Fonts.draw(g, Typeface.MONO_MEDIUM, "ENTER", bx + pw / 2, y + 62, 8.5f, Colors.argb(0.35f * a, 0xFFFFFF), Fonts.Align.CENTER, 1.5f, false);
		Fonts.draw(g, Typeface.MONO_MEDIUM, "ESC", bx + pw + gap + sw / 2, y + 62, 8.5f, Colors.argb(0.35f * a, 0xFFFFFF), Fonts.Align.CENTER, 1.5f, false);
		// Minecraft's own screens, along the bottom.
		float fy = viewHeight - 96;
		Button[] foot = {language, accessibility, narrator};
		float total = 0;
		for (Button b : foot) {
			total += b.preferredWidth() + 20;
		}
		float fx = cx - (total + 24 * (foot.length - 1)) / 2;
		for (int i = 0; i < foot.length; i++) {
			float w = foot[i].preferredWidth() + 20;
			foot[i].bounds(fx, fy, w, 34);
			put(foot[i], g, mx, my, a, live);
			if (i < foot.length - 1) {
				Fonts.draw(g, Typeface.OUTFIT_MEDIUM, "·", fx + w + 12, fy + 17, 14, Colors.argb(0.3f * a, 0xFFFFFF), Fonts.Align.CENTER, 0, false);
			}
			fx += w + 24;
		}
		Fonts.draw(g, Typeface.OUTFIT_REGULAR, FOOT, cx, viewHeight - 38, 12, Colors.argb(0.42f * a, 0xFFFFFF), Fonts.Align.CENTER, 0, false);
	}

	private void leave(boolean playIntro) {
		Minecraft.getInstance().gui.setScreen(FirstStart.afterWarning(playIntro));
	}

	@Override
	protected boolean onKey(KeyEvent event) {
		if (event.isConfirmation()) {
			leave(true);
			return true;
		}
		return false;
	}

	/** Esc skips the intro. */
	@Override
	public void onClose() {
		leave(false);
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return true;
	}
}
