package dev.mordo.kairo.voidfx;

import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.pictures.Pictures;
import dev.mordo.kairo.gui.welcome.Intro;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static dev.mordo.kairo.gui.welcome.Intro.outCubic;
import static dev.mordo.kairo.gui.welcome.Intro.ramp;
import static dev.mordo.kairo.gui.welcome.Intro.smooth;

/**
 * Kairo Void's intro. The rift (0-2.5 s) tears open, drawn as the Rift sky effect is; through it, five hard cuts through
 * the atmospheres on a quickening heartbeat (2.5-4 s), real pictures of each; a blade slashes the last one, everything
 * is pulled into the middle, one flash, and KAIRO VOID slams in over the turning galaxy (4-8 s).
 */
final class VoidIntro implements Intro {
	private static final VoidSettings.Atmosphere[] CUTS = {VoidSettings.Atmosphere.BLIZZARD, VoidSettings.Atmosphere.INFERNO,
		VoidSettings.Atmosphere.SAKURA, VoidSettings.Atmosphere.SYNTHWAVE, VoidSettings.Atmosphere.BLOOD_MOON};
	/** How long each cut holds: every one is shorter than the last. */
	private static final float[] CUT_LENGTHS = {0.45f, 0.35f, 0.3f, 0.25f, 0.2f};
	private static final int LAST = CUTS.length - 1;
	private static final float CUTS_FROM = 2.5f;
	private static final float CUTS_TO = cutAt(CUTS.length);
	private static final float SLAM = CUTS_TO + 0.35f;
	/** The blade crosses the last cut and runs on into the slam. */
	private static final float BLADE = cutAt(LAST) + 0.03f;
	private static final float BLADE_TIME = 0.3f;
	/** The first cut opens out of the rift over this long. */
	private static final float OPENING = 0.12f;
	private static final int STARS = 140;
	private static final int RIFT_POINTS = 15;

	private final List<Cue> cues = new ArrayList<>();
	private final float[] starX = new float[STARS];
	private final float[] starY = new float[STARS];
	private final float[] jag = new float[RIFT_POINTS];

	VoidIntro() {
		cues.add(new Cue(0.3f, SoundEvents.END_PORTAL_SPAWN, 1f, 0.5f));
		for (int i = 0; i < CUTS.length; i++) {
			cues.add(new Cue(cutAt(i), SoundEvents.WARDEN_HEARTBEAT, 1f, 1f));
		}
		cues.add(new Cue(BLADE, SoundEvents.PLAYER_ATTACK_SWEEP, 1.1f, 0.8f));
		cues.add(new Cue(SLAM, SoundEvents.TOTEM_USE, 1f, 0.8f));
		cues.add(new Cue(SLAM, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6f, 0.25f));
		Random random = new Random(0x5EED);
		for (int i = 0; i < STARS; i++) {
			starX[i] = random.nextFloat();
			starY[i] = random.nextFloat();
		}
		for (int i = 0; i < RIFT_POINTS; i++) {
			jag[i] = random.nextFloat() - 0.5f;
		}
	}

	/** When cut {@code i} starts ({@code CUTS.length}: when the last one ends). */
	private static float cutAt(int i) {
		float at = CUTS_FROM;
		for (int k = 0; k < i; k++) {
			at += CUT_LENGTHS[k];
		}
		return at;
	}

	@Override
	public float ctaAt() {
		return 5f;
	}

	@Override
	public String cta() {
		return "Choose your look";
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
	public void prepare() {
		var window = Minecraft.getInstance().getWindow();
		float aspect = window.getGuiScaledWidth() / (float) Math.max(1, window.getGuiScaledHeight());
		for (VoidSettings.Atmosphere a : CUTS) {
			Pictures.warm(dev.mordo.kairo.gui.pictures.VoidPictures.full(Pictures.key("atmosphere", a)), aspect * 100, 100, 0);
		}
	}

	@Override
	public void background(GuiGraphicsExtractor g, float t, Flags f) {
		// Black until the slam; then the galaxy shows through, a little dimmed.
		float cover = t < SLAM ? 1 : 1 - 0.65f * smooth(SLAM, SLAM + 0.7f, t);
		g.fill(0, 0, g.guiWidth(), g.guiHeight(), Colors.argb(cover, 0x050308));
	}

	@Override
	public void draw(GuiGraphicsExtractor g, float t, float w, float h, float unit, Flags f) {
		float cx = w / 2;
		float cy = h / 2;
		g.pose().pushMatrix();
		if (!f.still() && t > SLAM && t < SLAM + 0.4f) {
			float k = 1 - ramp(SLAM, SLAM + 0.4f, t);
			g.pose().translate((float) Math.sin(t * 97) * 9 * k, (float) Math.cos(t * 71) * 6 * k);
		}
		try {
			if (t < CUTS_FROM + OPENING) {
				if (!f.lite()) {
					stars(g, t, w, h);
				}
				rift(g, t, cx, cy, h, f);
			}
			if (t >= CUTS_FROM - 0.15f && t < CUTS_TO) {
				cuts(g, t, w, h, f);
			}
			if (t >= CUTS_TO && t < SLAM) {
				implode(g, t, cx, cy, w, h, f);
			}
			if (t >= BLADE && t < BLADE + BLADE_TIME) {
				blade(g, t - BLADE, w, h, f);
			}
			if (t >= SLAM - 0.1f) {
				slam(g, t, cx, cy, w, h, f);
			}
		} finally {
			g.pose().popMatrix();
		}
	}

	// ---- the rift ----

	private void stars(GuiGraphicsExtractor g, float t, float w, float h) {
		float a = smooth(0, 0.6f, t);
		for (int i = 0; i < STARS; i++) {
			float tw = 0.5f + 0.5f * (float) Math.sin(t * 2 + i * 1.7);
			Shapes.circle(g, starX[i] * w, starY[i] * h, 0.7f + (i % 3) * 0.35f, Colors.argb((0.15f + 0.35f * tw) * a, 0xFFFFFF));
		}
	}

	/** The Rift sky effect, flat: a jagged crack with a dark gap, bright edges in three glows, rings leaning in, shards. */
	private void rift(GuiGraphicsExtractor g, float t, float cx, float cy, float h, Flags f) {
		float open = smooth(0.3f, 1.6f, t);
		float through = smooth(CUTS_FROM - 0.15f, CUTS_FROM + OPENING, t);
		float a = smooth(0.25f, 0.6f, t) * (1 - through);
		if (a <= 0.01f) {
			return;
		}
		int col = Theme.accent() | 0xFF000000;
		int bright = Colors.lerp(col, 0xFFFFFFFF, 0.7f);
		float tall = h * 0.72f * (0.35f + 0.65f * open);
		float wide = 26 + 400 * through;
		float[] lx = new float[RIFT_POINTS];
		float[] rx = new float[RIFT_POINTS];
		float[] ys = new float[RIFT_POINTS];
		float[] mid = new float[RIFT_POINTS];
		for (int i = 0; i < RIFT_POINTS; i++) {
			float u = i / (float) (RIFT_POINTS - 1);
			float taper = (float) Math.sin(u * Math.PI);
			float x = cx + jag[i] * 70 * taper + (float) Math.sin(t * 1.3 + i * 1.9) * 4 * taper;
			float gap = taper * open * wide;
			mid[i] = x;
			lx[i] = x - gap;
			rx[i] = x + gap;
			ys[i] = cy + (u - 0.5f) * tall;
		}
		if (!f.lite()) {
			Shapes.shadow(g, cx - 160, cy - tall / 2, 320, tall, 160, 160, Colors.withAlpha(col, 0.22f * a * open));
		}
		for (int i = 1; i < RIFT_POINTS; i++) {
			// The dark inside.
			float gw = (rx[i] - lx[i] + rx[i - 1] - lx[i - 1]) / 2;
			if (gw > 0.5f) {
				Shapes.line(g, mid[i - 1], ys[i - 1], mid[i], ys[i], gw, Colors.withAlpha(0xFF05010D, 0.9f * a));
			}
		}
		for (int edge = 0; edge < 2; edge++) {
			float[] xs = edge == 0 ? lx : rx;
			for (int i = 1; i < RIFT_POINTS; i++) {
				if (!f.lite()) {
					Shapes.line(g, xs[i - 1], ys[i - 1], xs[i], ys[i], 22, Colors.withAlpha(col, 0.07f * a));
					Shapes.line(g, xs[i - 1], ys[i - 1], xs[i], ys[i], 8, Colors.withAlpha(col, 0.25f * a));
				}
				Shapes.line(g, xs[i - 1], ys[i - 1], xs[i], ys[i], 2.2f, Colors.withAlpha(bright, 0.95f * a));
			}
		}
		if (f.lite()) {
			return;
		}
		// Light leaning in round it.
		for (int ring = 0; ring < 3; ring++) {
			float turn = t * (0.5f + ring * 0.2f) + ring * 2;
			float tilt = 0.25f + ring * 0.3f;
			float r = 120 + ring * 55;
			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().rotate(tilt - 0.5f);
			g.pose().scale(1, 0.32f);
			for (int part = 0; part < 3; part++) {
				float a0 = (float) (part * Math.PI * 2 / 3) + turn;
				Shapes.arc(g, 0, 0, r, 5, a0, 1.5f, Colors.withAlpha(col, 0.5f * a * open));
			}
			g.pose().popMatrix();
		}
		// Shards circling.
		for (int shard = 0; shard < 9; shard++) {
			double angle = t * (0.9 + (shard % 3) * 0.3) + shard * Math.PI * 2 / 9;
			float r = 150 + (shard % 4) * 30;
			float sx = cx + (float) Math.cos(angle) * r;
			float sy = cy + (float) Math.sin(angle) * r * 0.3f + (float) Math.sin(t * 0.8 + shard * 1.7) * tall * 0.2f;
			Shapes.line(g, sx, sy - 9, sx, sy + 9, 3, Colors.withAlpha(bright, 0.85f * a * open));
		}
	}

	// ---- the cuts ----

	private void cuts(GuiGraphicsExtractor g, float t, float w, float h, Flags f) {
		int i = 0;
		while (i < LAST && t >= cutAt(i + 1)) {
			i++;
		}
		float since = t - cutAt(i);
		String key = dev.mordo.kairo.gui.pictures.VoidPictures.full(Pictures.key("atmosphere", CUTS[i]));
		float punch = f.still() ? 1 : 1 + 0.05f * (1 - outCubic(ramp(0, CUT_LENGTHS[i], since)));
		g.pose().pushMatrix();
		g.pose().translate(w / 2, h / 2);
		g.pose().scale(punch, punch);
		g.pose().translate(-w / 2, -h / 2);
		if (i == 0 && t < CUTS_FROM + OPENING) {
			// Through the rift: the first one opens out from the middle.
			float half = smooth(CUTS_FROM - 0.15f, CUTS_FROM + OPENING, t) * w / 2;
			g.enableScissor(Math.round(w / 2 - half), 0, Math.round(w / 2 + half), Math.round(h));
			Pictures.draw(g, key, 0, 0, w, h, 0, 1);
			g.disableScissor();
		} else {
			Pictures.draw(g, key, 0, 0, w, h, 0, 1);
		}
		g.pose().popMatrix();
		// Darker edges, and a short lift of light on the cut.
		Shapes.gradientRect(g, 0, 0, w, h * 0.3f, 0, Colors.argb(0.45f, 0x050308), Colors.argb(0, 0x050308));
		Shapes.gradientRect(g, 0, h * 0.7f, w, h * 0.3f, 0, Colors.argb(0, 0x050308), Colors.argb(0.5f, 0x050308));
		if (!f.calm() && i > 0) {
			float lift = 1 - ramp(0, 0.1f, since);
			if (lift > 0) {
				g.fill(0, 0, Math.round(w) + 1, Math.round(h) + 1, Colors.argb(0.14f * lift, 0xFFFFFF));
			}
		}
	}

	/** An energy blade slashing across the screen. */
	private static void blade(GuiGraphicsExtractor g, float s, float w, float h, Flags f) {
		float k = ramp(0, BLADE_TIME, s);
		if (s < 0 || k >= 1) {
			return;
		}
		int col = Theme.accent() | 0xFF000000;
		float x0 = -w * 0.1f;
		float y0 = h * 0.15f;
		float x1 = w * 1.1f;
		float y1 = h * 0.85f;
		float head = outCubic(k);
		float tail = Math.max(0, head - 0.45f);
		float hx = x0 + (x1 - x0) * head;
		float hy = y0 + (y1 - y0) * head;
		float tx = x0 + (x1 - x0) * tail;
		float ty = y0 + (y1 - y0) * tail;
		float a = (1 - k * k) * (f.calm() ? 0.45f : 1);
		if (!f.lite()) {
			Shapes.line(g, tx, ty, hx, hy, 34, Colors.withAlpha(col, 0.12f * a));
			Shapes.line(g, tx, ty, hx, hy, 12, Colors.withAlpha(col, 0.4f * a));
		}
		Shapes.line(g, tx, ty, hx, hy, 3.5f, Colors.withAlpha(Colors.lerp(col, 0xFFFFFFFF, 0.75f), a));
	}

	// ---- the implosion and the slam ----

	private void implode(GuiGraphicsExtractor g, float t, float cx, float cy, float w, float h, Flags f) {
		float k = ramp(CUTS_TO, SLAM - 0.05f, t);
		float s = Math.max(0.001f, 1 - k * k);
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().scale(s, s);
		g.pose().translate(-cx, -cy);
		Pictures.draw(g, dev.mordo.kairo.gui.pictures.VoidPictures.full(Pictures.key("atmosphere", CUTS[LAST])), 0, 0, w, h, 0,
			1 - 0.4f * k);
		g.pose().popMatrix();
		if (f.lite()) {
			return;
		}
		// Streaks of light pulled into the middle.
		int col = Theme.accent() | 0xFF000000;
		float far = Math.max(w, h) * 0.75f;
		for (int i = 0; i < 40; i++) {
			double angle = i * 2.399963;
			float phase = (k * 1.6f + (i % 7) / 7f) % 1;
			float r1 = far * (1 - phase);
			float r0 = r1 * (0.55f + 0.2f * (i % 3) / 3f);
			float dx = (float) Math.cos(angle);
			float dy = (float) Math.sin(angle);
			Shapes.line(g, cx + dx * r1, cy + dy * r1, cx + dx * r0, cy + dy * r0, 2, Colors.withAlpha(Colors.lerp(col, 0xFFFFFFFF, 0.5f), 0.6f * phase * k));
		}
	}

	private void slam(GuiGraphicsExtractor g, float t, float cx, float cy, float w, float h, Flags f) {
		int col = Theme.accent() | 0xFF000000;
		// One flash (a soft fade with Fewer flashes).
		float flash = f.calm() ? 0.3f * (smooth(SLAM - 0.2f, SLAM, t) - smooth(SLAM, SLAM + 0.6f, t))
			: 1 - ramp(SLAM, SLAM + 0.35f, t);
		if (t >= SLAM - 0.2f && flash > 0.005f) {
			g.fill(0, 0, Math.round(w) + 1, Math.round(h) + 1, Colors.argb(flash, Colors.lerp(col, 0xFFFFFFFF, 0.8f) & 0xFFFFFF));
		}
		if (t < SLAM) {
			return;
		}
		// Shockwave rings.
		for (int ring = 0; ring < 2; ring++) {
			float k = ramp(SLAM + ring * 0.12f, SLAM + ring * 0.12f + 0.75f, t);
			if (k > 0 && k < 1) {
				Shapes.ring(g, cx, cy - 10, 80 + k * Math.max(w, h) * 0.7f, 10 * (1 - k) + 1.5f,
					Colors.withAlpha(Colors.lerp(col, 0xFFFFFFFF, 0.4f), (f.calm() ? 0.3f : 0.7f) * (1 - k)));
			}
		}
		String word = "KAIRO VOID";
		float size = 96;
		float in = ramp(SLAM, SLAM + 0.1f, t);
		float scale = f.still() ? 1 : 1 + 1.4f * (1 - outCubic(ramp(SLAM, SLAM + 0.18f, t)));
		float y = cy - 10;
		g.pose().pushMatrix();
		g.pose().translate(cx, y);
		g.pose().scale(scale, scale);
		float fringe = f.lite() ? 0 : 10 * (1 - outCubic(ramp(SLAM, SLAM + 0.7f, t)));
		if (fringe > 0.2f) {
			// Colour fringes, settling.
			Fonts.draw(g, Typeface.OUTFIT_BOLD, word, -fringe, 0, size, Colors.argb(0.55f * in, 0xFF3B6B), Fonts.Align.CENTER, 4, false);
			Fonts.draw(g, Typeface.OUTFIT_BOLD, word, fringe, 0, size, Colors.argb(0.55f * in, 0x3BE8FF), Fonts.Align.CENTER, 4, false);
		}
		Fonts.draw(g, Typeface.OUTFIT_BOLD, word, 0, 0, size, Colors.argb(in, 0xFFFFFF), Fonts.Align.CENTER, 4, false);
		g.pose().popMatrix();
	}
}
