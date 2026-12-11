package dev.mordo.kairo.gui.welcome;

import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.main.MainMenuBase;
import dev.mordo.kairo.gui.widgets.Button;
import dev.mordo.kairo.part.PartHooks;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Plays the edition's intro: Esc, Space or the Skip hint skips it at any point; at the end, a line, a Start setup
 * button and a 3-second bar, then it carries on to setup by itself.
 */
public final class IntroScreen extends MainMenuBase {
	private static final float BAR = 3;

	private static @org.jspecify.annotations.Nullable Intro prepared;
	/** Game tests: hold the intro at this many seconds (below 0: play normally). */
	public static volatile float testTime = -1;

	private final Intro intro;
	private final Button startSetup;
	private final List<SoundInstance> playing = new ArrayList<>();
	private long startedAt;
	private float t;
	private float lastT = -1;
	private int cue;
	private boolean lite;
	private int slowFrames;
	private int frames;
	private long lastFrame;
	private boolean leaving;
	private float skipX;
	private float skipY;
	private float skipW;

	IntroScreen() {
		super(Component.literal("Intro"), null);
		intro = prepared != null ? prepared : PartHooks.style.intro();
		prepared = null;
		startSetup = new Button("Start setup", Icon.ARROW_RIGHT, Button.Style.PRIMARY, this::toSetup).textSize(13.5f);
	}

	/** While the warning is up: build the intro and load its pictures, so it starts without a stutter. */
	static void prepare() {
		prepared = PartHooks.style.intro();
		prepared.prepare();
		SetupScreen.prepare();
	}

	private Intro.Flags flags() {
		ClientSettings s = ClientSettings.INSTANCE;
		return new Intro.Flags(s.reduceFlashing.isOn(), Animation.reduceMotion(), lite);
	}

	@Override
	protected boolean drawsPanorama() {
		return intro.panorama();
	}

	@Override
	protected boolean blurredBackdrop() {
		return false;
	}

	@Override
	protected void drawBackground(GuiGraphicsExtractor g, float partialTick) {
		advance();
		intro.background(g, t, flags());
	}

	/** The clock, the sounds, and a watch on the frame rate: a PC that can't keep up gets the light version. */
	private void advance() {
		long now = System.nanoTime();
		if (startedAt == 0) {
			startedAt = now;
		}
		if (lastFrame != 0 && t > 0.4f && !lite) {
			frames++;
			if ((now - lastFrame) / 1e9f > 1 / 24f) {
				slowFrames++;
			}
			if (frames >= 30) {
				lite = slowFrames > 12;
				frames = 0;
				slowFrames = 0;
			}
		}
		lastFrame = now;
		t = testTime >= 0 ? testTime : (now - startedAt) / 1e9f;
		List<Intro.Cue> cues = intro.cues();
		Minecraft mc = Minecraft.getInstance();
		while (cue < cues.size() && cues.get(cue).at() <= t) {
			Intro.Cue c = cues.get(cue++);
			if (c.at() >= lastT - 0.25f) {
				SoundInstance sound = SimpleSoundInstance.forUI(c.sound(), c.pitch(), c.volume());
				mc.getSoundManager().play(sound);
				playing.add(sound);
			}
		}
		lastT = t;
		if (!leaving && testTime < 0 && t >= intro.ctaAt() + BAR) {
			toSetup();
		}
	}

	@Override
	protected void drawContent(GuiGraphicsExtractor g, float mx, float my, float fade, boolean live) {
		float w = viewWidth;
		float h = viewHeight;
		intro.draw(g, t, w, h, unit, flags());
		float cx = w / 2;
		// The line, Start setup and the bar that carries on by itself.
		float c = Intro.smooth(intro.ctaAt(), intro.ctaAt() + 0.6f, t);
		if (c > 0) {
			float base = h / 2 + 150;
			float rise = Animation.motion((1 - c) * 10, 0);
			Fonts.draw(g, Typeface.OUTFIT_MEDIUM, intro.cta(), cx, base + rise, 18, Colors.argb(0.85f * c * fade, 0xFFFFFF), Fonts.Align.CENTER, 0, false);
			float bw = startSetup.preferredWidth() + 40;
			startSetup.bounds(cx - bw / 2, base + 26 + rise, bw, 44);
			put(startSetup, g, mx, my, c * fade, live && c > 0.5f);
			float barW = 150;
			float bx = cx - barW / 2;
			float by = base + 86 + rise;
			float fill = Intro.ramp(intro.ctaAt(), intro.ctaAt() + BAR, t);
			Shapes.rect(g, bx, by, barW, 3, 1.5f, Colors.argb(0.18f * c * fade, 0xFFFFFF));
			Shapes.rect(g, bx, by, barW * fill, 3, 1.5f, Colors.multiplyAlpha(Theme.accent() | 0xFF000000, c * fade));
		}
		// "Skip", bottom right, after a second.
		float s = Intro.smooth(1, 1.6f, t) * (1 - c);
		if (s > 0.01f) {
			String label = "Skip";
			skipW = Fonts.width(Typeface.OUTFIT_MEDIUM, label, 13) + 64;
			skipX = w - skipW - 28;
			skipY = h - 54;
			boolean hover = mx >= skipX && mx <= skipX + skipW && my >= skipY && my <= skipY + 30;
			Shapes.rect(g, skipX, skipY, skipW, 30, 15, Colors.argb((hover ? 0.22f : 0.1f) * s, 0xFFFFFF), Colors.argb(0.2f * s, 0xFFFFFF), 1);
			Fonts.draw(g, Typeface.OUTFIT_MEDIUM, label, skipX + 16, skipY + 15, 13, Colors.argb(0.85f * s, 0xFFFFFF));
			Shapes.rect(g, skipX + skipW - 44, skipY + 7, 32, 16, 5, Colors.argb(0.14f * s, 0xFFFFFF));
			Fonts.draw(g, Typeface.MONO_BOLD, "ESC", skipX + skipW - 28, skipY + 15, 8, Colors.argb(0.7f * s, 0xFFFFFF), Fonts.Align.CENTER, 1, false);
		} else {
			skipW = 0;
		}
	}

	@Override
	protected boolean onContentClick(float x, float y, int button) {
		if (skipW > 0 && x >= skipX && x <= skipX + skipW && y >= skipY && y <= skipY + 30) {
			toSetup();
			return true;
		}
		return false;
	}

	@Override
	protected boolean onKey(KeyEvent event) {
		if (event.input() == com.mojang.blaze3d.platform.InputConstants.KEY_SPACE || (event.isConfirmation() && t >= intro.ctaAt())) {
			toSetup();
			return true;
		}
		return false;
	}

	@Override
	public void onClose() {
		toSetup();
	}

	private void toSetup() {
		if (leaving) {
			return;
		}
		leaving = true;
		Minecraft mc = Minecraft.getInstance();
		for (SoundInstance sound : playing) {
			mc.getSoundManager().stop(sound);
		}
		playing.clear();
		close(new SetupScreen());
	}
}
