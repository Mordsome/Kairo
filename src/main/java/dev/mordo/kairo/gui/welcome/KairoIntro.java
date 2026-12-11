package dev.mordo.kairo.gui.welcome;

import dev.mordo.kairo.core.ClientInfo;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.gui.IconRenderer;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.menu.RingSection;
import dev.mordo.kairo.hud.HudElement;
import dev.mordo.kairo.hud.HudManager;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.GlobalFade;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;

import java.util.ArrayList;
import java.util.List;

import static dev.mordo.kairo.gui.welcome.Intro.outCubic;
import static dev.mordo.kairo.gui.welcome.Intro.ramp;
import static dev.mordo.kairo.gui.welcome.Intro.smooth;

/**
 * Kairo's intro. The spark (0-2.6 s) draws the logo; the ring (2.6-6 s) builds the real Right Shift ring from six
 * glass panes; the burst (6-7.5 s) throws them out to become the HUD; the title (7.5-11 s) brings the world into focus.
 */
public final class KairoIntro implements Intro {
	private static final RingSection[] SIX = {RingSection.MODS, RingSection.SETTINGS, RingSection.PVP, RingSection.VISUALS,
		RingSection.LAYOUT, RingSection.COSMETICS};
	// The ring's own sizes (RingPage).
	private static final float OUTER = 262;
	private static final float INNER = 140;
	private static final float LABEL = (INNER + OUTER) / 2;
	private static final float GAP = 10;
	private static final float CORNER = 7;
	private static final float HALF = (float) (Math.PI / SIX.length);
	private static final float TAU = (float) (Math.PI * 2);
	private static final List<String> HUD = List.of("keystrokes", "direction", "cps", "fps", "ping", "coordinates", "armor_status");
	private static final Identifier HOTBAR = Identifier.withDefaultNamespace("hud/hotbar");
	private static final Identifier HOTBAR_SELECTION = Identifier.withDefaultNamespace("hud/hotbar_selection");

	private final List<Cue> cues = new ArrayList<>();

	public KairoIntro() {
		cues.add(new Cue(0f, SoundEvents.BEACON_AMBIENT, 0.5f, 0.55f));
		cues.add(new Cue(0.9f, SoundEvents.BEACON_AMBIENT, 0.62f, 0.6f));
		cues.add(new Cue(1.7f, SoundEvents.BEACON_ACTIVATE, 1f, 0.75f));
		for (int i = 0; i < SIX.length; i++) {
			// One step higher each time (a whole tone).
			cues.add(new Cue(lock(i), SoundEvents.AMETHYST_BLOCK_HIT, 0.75f * (float) Math.pow(2, i * 2 / 12.0), 0.9f));
		}
		cues.add(new Cue(6.6f, SoundEvents.GENERIC_EXPLODE.value(), 0.5f, 0.3f));
		cues.add(new Cue(7.6f, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.85f, 0.9f));
	}

	/** When pane {@code i} locks into the ring. */
	private static float lock(int i) {
		return 3.1f + i * 0.42f;
	}

	@Override
	public float ctaAt() {
		return 8f;
	}

	@Override
	public String cta() {
		return "Let's make it yours";
	}

	@Override
	public boolean panorama() {
		return true;
	}

	@Override
	public List<Cue> cues() {
		return cues;
	}

	@Override
	public void background(GuiGraphicsExtractor g, float t, Flags f) {
		// The world fades in through the blur with the ring, then comes into focus with the title (100% to 15%).
		float world = smooth(2.6f, 5.2f, t);
		float blur = 1 - 0.85f * smooth(7.5f, 9.5f, t);
		if (f.lite()) {
			g.fill(0, 0, g.guiWidth(), g.guiHeight(), Colors.argb(0.35f * blur, 0x06080C));
		} else {
			Shapes.backdrop(g, blur, 0.25f, 0.6f);
		}
		if (world < 1) {
			g.fill(0, 0, g.guiWidth(), g.guiHeight(), Colors.argb(1 - world, 0x050507));
		}
	}

	@Override
	public void draw(GuiGraphicsExtractor g, float t, float w, float h, float unit, Flags f) {
		float cx = w / 2;
		float cy = h / 2;
		g.pose().pushMatrix();
		if (!f.still() && t > 6.6f && t < 7.2f) {
			// A small camera shake with the burst.
			float k = 1 - ramp(6.6f, 7.2f, t);
			g.pose().translate((float) Math.sin(t * 91) * 7 * k, (float) Math.cos(t * 77) * 5 * k);
		}
		try {
			hud(g, t, unit, f);
			shockwave(g, t, cx, cy, w, h, f);
			for (int i = 0; i < SIX.length; i++) {
				pane(g, i, t, cx, cy, w, h, f);
			}
			rightShift(g, t, cx, cy);
			// The logo: big in the spark, small in the middle of the ring, then above the title.
			float toTitle = smooth(7.3f, 7.9f, t);
			float r = lerp(lerp(70, 46, smooth(2.6f, 3.2f, t)), 24, toTitle);
			float ly = lerp(cy, cy - 118, toTitle);
			logo(g, cx, ly, r, t, f);
			title(g, t, cx, cy, f);
		} finally {
			g.pose().popMatrix();
		}
	}

	private static float lerp(float a, float b, float k) {
		return a + (b - a) * k;
	}

	// ---- the spark: a point of light that draws the logo ----

	private static void logo(GuiGraphicsExtractor g, float x, float y, float r, float t, Flags f) {
		int accent = Theme.accent() | 0xFF000000;
		float pi = (float) Math.PI;
		float gap = 0.82f;
		float start = -pi / 2 + gap;
		float total = pi * 2 - gap * 2;
		float sweep = smooth(0.9f, 2.2f, t);
		if (sweep <= 0) {
			// One point where the ring starts, breathing.
			float breathe = 0.5f + 0.5f * (float) Math.sin(t * 6);
			float a = smooth(0, 0.35f, t);
			float px = x + (float) Math.cos(start) * r;
			float py = y + (float) Math.sin(start) * r;
			if (!f.lite()) {
				Shapes.shadow(g, px - 22, py - 22, 44, 44, 22, 26, Colors.withAlpha(accent, (0.35f + 0.35f * breathe) * a));
			}
			Shapes.circle(g, px, py, 2.6f + 1.6f * breathe, Colors.withAlpha(Colors.lerp(accent, 0xFFFFFFFF, 0.6f), a));
			return;
		}
		if (!f.lite()) {
			Shapes.shadow(g, x - r, y - r, r * 2, r * 2, r, r * 0.5f, Colors.withAlpha(accent, 0.3f * sweep));
		}
		Shapes.arc(g, x, y, r, r * 0.17f, start, total * sweep, accent);
		if (sweep < 1) {
			// The bright head.
			float hx = x + (float) Math.cos(start + total * sweep) * r;
			float hy = y + (float) Math.sin(start + total * sweep) * r;
			if (!f.lite()) {
				Shapes.shadow(g, hx - 18, hy - 18, 36, 36, 18, 22, Colors.withAlpha(accent, 0.7f));
			}
			Shapes.circle(g, hx, hy, r * 0.11f, 0xFFFFFFFF);
		}
		float orange = smooth(2.15f, 2.4f, t);
		if (orange > 0) {
			float rr = r * (1 + 0.45f * (1 - outCubic(orange)));
			Shapes.arc(g, x, y, rr, r * 0.17f, -pi / 2 - 0.3f, 0.6f, Colors.withAlpha(Theme.pvpAccent() | 0xFF000000, orange));
		}
		float dot = smooth(2.35f, 2.6f, t);
		if (dot > 0) {
			Shapes.circle(g, x, y, r * 0.32f * outCubic(dot), accent);
		}
	}

	// ---- the ring: six glass panes that fly in and lock ----

	private static void pane(GuiGraphicsExtractor g, int i, float t, float cx, float cy, float w, float h, Flags f) {
		float lockAt = lock(i);
		float from = lockAt - 0.55f;
		float fly = f.still() ? 1 : outCubic(ramp(from, lockAt, t));
		float appear = f.still() ? smooth(lockAt - 0.3f, lockAt, t) : ramp(from, from + 0.2f, t);
		float out = 1 - smooth(6.75f, 7.2f, t);
		float alpha = appear * out;
		if (alpha <= 0.005f) {
			return;
		}
		float spinAll = f.still() ? 0 : smooth(5.9f, 6.6f, t) * TAU;
		float burst = f.still() ? 0 : (float) Math.pow(ramp(6.6f, 7.15f, t), 2);
		float mid = (float) (-Math.PI / 2 + i * TAU / SIX.length) + spinAll;
		float far = Math.max(w, h) * 0.8f;
		float off = (1 - fly) * far + burst * far * 0.9f;
		float spin = (1 - fly) * 2.6f * (i % 2 == 0 ? 1 : -1);
		float pulse = t >= lockAt ? 1 - ramp(lockAt, lockAt + 0.35f, t) : 0;
		int accent = Theme.accent() | 0xFF000000;
		int tint = ClientSettings.INSTANCE.glassTint.argb();
		int stroke = Colors.lerp(0x4DFFFFFF, accent, pulse);
		float dx = (float) Math.cos(mid);
		float dy = (float) Math.sin(mid);
		g.pose().pushMatrix();
		g.pose().translate(cx + dx * (LABEL + off), cy + dy * (LABEL + off));
		g.pose().rotate(spin);
		if (pulse > 0 && !f.lite()) {
			Shapes.shadow(g, -70, -70, 140, 140, 70, 60, Colors.withAlpha(accent, (f.calm() ? 0.1f : 0.28f) * pulse * alpha));
		}
		Shapes.glassSector(g, -dx * LABEL, -dy * LABEL, INNER, OUTER, mid, HALF, GAP, CORNER, tint, stroke, 1.25f, alpha, 1.4f);
		int text = Colors.withAlpha(0xFFF4F8FB, alpha);
		RingSection section = SIX[i];
		IconRenderer.draw(g, section.icon, 0, -14, 26, text, 1.8f);
		Fonts.drawCentered(g, Typeface.OUTFIT_SEMIBOLD, section.title, 0, 14, 17, text);
		g.pose().popMatrix();
	}

	private static void rightShift(GuiGraphicsExtractor g, float t, float cx, float cy) {
		float a = smooth(4.4f, 5f, t) * (1 - smooth(5.9f, 6.3f, t));
		if (a <= 0) {
			return;
		}
		String key = "RIGHT SHIFT";
		float kw = Fonts.width(Typeface.MONO_BOLD, key, 10, 2) + 28;
		float y = cy + OUTER + 40;
		Shapes.rect(g, cx - kw / 2, y - 13, kw, 26, 7, Colors.argb(0.12f * a, 0xFFFFFF), Colors.argb(0.35f * a, 0xFFFFFF), 1);
		Fonts.draw(g, Typeface.MONO_BOLD, key, cx, y, 10, Colors.argb(0.8f * a, 0xFFFFFF), Fonts.Align.CENTER, 2, false);
	}

	// ---- the burst: a shockwave, and the panes become the HUD ----

	private static void shockwave(GuiGraphicsExtractor g, float t, float cx, float cy, float w, float h, Flags f) {
		float k = ramp(6.6f, 7.35f, t);
		if (k <= 0 || k >= 1) {
			return;
		}
		int accent = Theme.accent() | 0xFF000000;
		float fadeOut = (float) Math.pow(1 - k, 1.5);
		if (!f.lite()) {
			float glow = 1 - ramp(6.6f, 7f, t);
			Shapes.shadow(g, cx - 220, cy - 220, 440, 440, 220, 200, Colors.withAlpha(Colors.lerp(accent, 0xFFFFFFFF, 0.5f), (f.calm() ? 0.12f : 0.4f) * glow));
		}
		float radius = INNER + k * Math.max(w, h) * 0.75f;
		Shapes.ring(g, cx, cy, radius, 14 * (1 - k) + 1.5f, Colors.withAlpha(Colors.lerp(accent, 0xFFFFFFFF, 0.4f), (f.calm() ? 0.35f : 0.75f) * fadeOut));
	}

	/** The real HUD elements, with sample values, in their real places; they settle at 35%. */
	private static void hud(GuiGraphicsExtractor g, float t, float unit, Flags f) {
		if (t < 6.8f) {
			return;
		}
		float dim = 1 - 0.65f * smooth(8.3f, 9.3f, t);
		g.pose().pushMatrix();
		g.pose().scale(1 / unit, 1 / unit);
		try {
			int j = 0;
			for (HudElement element : HudManager.elements()) {
				if (!HUD.contains(element.id())) {
					continue;
				}
				float k = outCubic(ramp(6.8f + j * 0.05f, 7.25f + j * 0.05f, t));
				j++;
				if (k <= 0) {
					continue;
				}
				HudManager.prepare(element, true);
				float[] p = HudManager.place(element, g.guiWidth(), g.guiHeight());
				float x = p[0];
				float y = p[1];
				float s = p[2];
				float ew = element.width() * s;
				float eh = element.height() * s;
				float pop = f.still() ? 1 : 0.8f + 0.2f * k;
				GlobalFade.value = k * dim;
				g.pose().pushMatrix();
				g.pose().translate(x + ew / 2, y + eh / 2);
				g.pose().scale(pop, pop);
				HudManager.render(g, element, -ew / 2, -eh / 2, s, true);
				g.pose().popMatrix();
			}
			// The hotbar, Minecraft's own.
			float k = outCubic(ramp(6.9f, 7.35f, t));
			if (k > 0) {
				int hx = g.guiWidth() / 2 - 91;
				int hy = g.guiHeight() - 22;
				int color = ARGB.white(k * dim);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR, hx, hy, 182, 22, color);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SELECTION, hx - 1, hy - 1, 24, 23, color);
			}
		} finally {
			GlobalFade.value = 1;
			g.pose().popMatrix();
		}
	}

	// ---- the title ----

	private static void title(GuiGraphicsExtractor g, float t, float cx, float cy, Flags f) {
		float k = smooth(7.5f, 8.2f, t);
		if (k <= 0) {
			return;
		}
		float rise = f.still() ? 0 : (1 - k) * 36;
		String word = "KAIRO";
		float size = 118;
		float y = cy - 10 + rise;
		Fonts.draw(g, Typeface.OUTFIT_BOLD, word, cx, y, size, Colors.withAlpha(0xFFDCE4EC, k), Fonts.Align.CENTER, 6, false);
		float s = ramp(7.8f, 8.9f, t);
		if (s > 0 && s < 1 && !f.lite()) {
			// A light sweeping across it.
			float tw = Fonts.width(Typeface.OUTFIT_BOLD, word, size, 6);
			float left = cx - tw / 2;
			float bx = left - 90 + s * (tw + 180);
			int accent = Theme.accent() | 0xFF000000;
			g.enableScissor(Math.round(bx - 70), Math.round(y - 80), Math.round(bx + 70), Math.round(y + 80));
			Fonts.draw(g, Typeface.OUTFIT_BOLD, word, cx, y, size, Colors.withAlpha(Colors.lerp(accent, 0xFFFFFFFF, 0.55f), 0.7f * k), Fonts.Align.CENTER, 6, false);
			g.disableScissor();
			g.enableScissor(Math.round(bx - 24), Math.round(y - 80), Math.round(bx + 24), Math.round(y + 80));
			Fonts.draw(g, Typeface.OUTFIT_BOLD, word, cx, y, size, Colors.withAlpha(0xFFFFFFFF, k), Fonts.Align.CENTER, 6, false);
			g.disableScissor();
		}
		float m = smooth(7.9f, 8.5f, t);
		Fonts.draw(g, Typeface.MONO_BOLD, "VISUAL CLIENT · MINECRAFT " + ClientInfo.MC_VERSION, cx, cy + 72, 13,
			Colors.argb(0.85f * m, 0xFFFFFF), Fonts.Align.CENTER, 3, true);
	}
}
