package dev.mordo.kairo.hud;

import dev.mordo.kairo.core.ClientInfo;
import dev.mordo.kairo.core.Module;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.core.PvpMode;
import dev.mordo.kairo.gui.layout.LayoutScreen;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.Easing;
import dev.mordo.kairo.render.UiScale;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Draws every enabled {@link HudElement} as one layer on top of the vanilla HUD. */
public final class HudManager {
	private static final List<HudElement> ELEMENTS = new ArrayList<>();
	private static KeystrokesHud keystrokes;
	private static CpsHud cps;

	private HudManager() {
	}

	public static void init() {
		for (Module module : ModuleManager.modules()) {
			if (module instanceof HudElement element) {
				ELEMENTS.add(element);
			}
		}
		keystrokes = ModuleManager.get(KeystrokesHud.class);
		cps = ModuleManager.get(CpsHud.class);
		// Normal and PvP layouts can differ: slide elements across instead of jumping.
		PvpMode.addListener(active -> startGlide());
		HudElementRegistry.addLast(ClientInfo.id("hud"), (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			// The layout editor draws the elements itself (with outlines and dragging).
			if (mc.player != null && !mc.gui.hud.isHidden() && !(mc.gui.screen() instanceof LayoutScreen)) {
				renderAll(g, false);
			}
		});
	}

	public static List<HudElement> elements() {
		return Collections.unmodifiableList(ELEMENTS);
	}

	/** On, and not stepping aside (CPS hides while the Keystrokes mouse buttons show it, if the player wants that). */
	public static boolean isShown(HudElement element) {
		return element.isEnabled() && !isCovered(element);
	}

	/** CPS is on but hidden because Keystrokes shows the CPS (in the mode the player is in). */
	public static boolean isCovered(HudElement element) {
		return element == cps && cps.coveredByKeystrokes();
	}

	public static void renderAll(GuiGraphicsExtractor g, boolean preview) {
		dev.mordo.kairo.gui.Theme.clearSurface();
		for (HudElement element : ELEMENTS) {
			if (isShown(element)) {
				prepare(element, preview);
				float[] p = place(element, g.guiWidth(), g.guiHeight());
				render(g, element, p[0], p[1], p[2], preview);
			} else {
				element.drawnLastFrame = false;
			}
		}
	}

	// ---- vanilla effect icons ----

	private static long effectsFrame = -1;
	private static float effectIconsBottomCache;
	private static float effectIconsWidth;

	/**
	 * Bottom edge (GUI px) of the effect icons vanilla draws in the top-right corner (0 if none), worked out once
	 * per frame: beneficial effects take the first row, harmful ones a second row, 25 px per icon.
	 */
	private static float effectIconsBottom() {
		Minecraft mc = Minecraft.getInstance();
		long frame = mc.getFrameTimeNs();
		if (frame == effectsFrame) {
			return effectIconsBottomCache;
		}
		effectsFrame = frame;
		int good = 0;
		int bad = 0;
		if (mc.player != null && !(mc.gui.screen() instanceof LayoutScreen)) {
			for (var effect : mc.player.getActiveEffects()) {
				if (effect.showIcon()) {
					if (effect.getEffect().value().isBeneficial()) {
						good++;
					} else {
						bad++;
					}
				}
			}
		}
		effectIconsWidth = Math.max(good, bad) * 25 + 2;
		// Harmful effects always use the second row, even when the first is empty.
		effectIconsBottomCache = bad > 0 ? 52 : good > 0 ? 26 : 0;
		return effectIconsBottomCache;
	}

	// ---- gliding between layouts ----

	private static final float GLIDE_MS = 340;
	private static final float[] PLACE = new float[3];
	private static long glideStart;
	private static boolean gliding;

	/**
	 * Makes every element that is on screen now slide to wherever its (new) position is.
	 * Called when PvP mode flips and when the layout editor resets positions.
	 */
	public static void startGlide() {
		if (Animation.reduceMotion()) {
			return;
		}
		for (HudElement element : ELEMENTS) {
			element.glides = element.drawnLastFrame;
			element.fromX = element.lastX;
			element.fromY = element.lastY;
			element.fromScale = element.lastScale;
		}
		glideStart = Animation.now();
		gliding = true;
	}

	/**
	 * Where to draw an element this frame: x, y and scale in GUI pixels, mid-glide if one is running.
	 * Call after {@link #prepare}. Returns a shared array (read it right away).
	 */
	public static float[] place(HudElement element, float guiWidth, float guiHeight) {
		float x = x(element, guiWidth);
		float y = y(element, guiHeight);
		float s = scale(element);
		// Never off screen, whatever the sizes multiply out to.
		x = Math.clamp(x, 0, Math.max(0, guiWidth - element.width() * s));
		y = Math.clamp(y, 0, Math.max(0, guiHeight - element.height() * s));
		// Step out of the way of vanilla's potion effect icons (top-right corner).
		float effectsBottom = effectIconsBottom();
		if (effectsBottom > 0 && y < effectsBottom && x + element.width() * s > guiWidth - effectIconsWidth) {
			y = effectsBottom + 2;
		}
		if (gliding) {
			float t = (Animation.now() - glideStart) / 1e6f / (GLIDE_MS / Animation.speed());
			if (t >= 1) {
				gliding = false;
			} else if (element.glides) {
				float e = Easing.UI.apply(Math.max(0, t));
				x = Animation.lerp(element.fromX, x, e);
				y = Animation.lerp(element.fromY, y, e);
				s = Animation.lerp(element.fromScale, s, e);
			}
		}
		element.lastX = x;
		element.lastY = y;
		element.lastScale = s;
		element.drawnLastFrame = true;
		PLACE[0] = x;
		PLACE[1] = y;
		PLACE[2] = s;
		return PLACE;
	}

	/** Runs layout for this frame (call before reading width/height or position). */
	public static void prepare(HudElement element, boolean preview) {
		if (element == cps && isCpsAttached()) {
			keystrokes.layout(preview);
		}
		element.layout(preview);
	}

	/** Draws an element with its top-left at (x, y) in GUI pixels. */
	public static void render(GuiGraphicsExtractor g, HudElement element, float x, float y, float scale, boolean preview) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		UiScale.push(Minecraft.getInstance().getWindow().getGuiScale() * scale);
		try {
			element.draw(g, preview);
		} finally {
			UiScale.pop();
			g.pose().popMatrix();
		}
	}

	/**
	 * Draws an element centred on (cx, cy) inside a screen using reference units ({@code unit} GUI pixels each),
	 * at its real on-screen size, shrunk only if it wouldn't fit in maxW x maxH.
	 */
	private static boolean inSettingsPreview;

	/**
	 * Whether a mod's settings preview is drawing: it shows your real values, but an element with nothing to show
	 * (no armour on, no song playing) shows a sample instead of an empty box.
	 */
	public static boolean inSettingsPreview() {
		return inSettingsPreview;
	}

	public static void renderPreview(GuiGraphicsExtractor g, HudElement element, float cx, float cy, float maxW, float maxH, float unit) {
		inSettingsPreview = true;
		try {
			renderPreviewNow(g, element, cx, cy, maxW, maxH, unit);
		} finally {
			inSettingsPreview = false;
		}
	}

	private static void renderPreviewNow(GuiGraphicsExtractor g, HudElement element, float cx, float cy, float maxW, float maxH, float unit) {
		prepare(element, false);
		float scale = scale(element);
		float w = element.width() * scale / unit;
		float h = element.height() * scale / unit;
		float fit = Math.min(1, Math.min(maxW / Math.max(w, 1), maxH / Math.max(h, 1)));
		float local = scale * fit / unit; // reference units per HUD unit
		g.pose().pushMatrix();
		g.pose().translate(cx - w * fit / 2, cy - h * fit / 2);
		g.pose().scale(local, local);
		UiScale.push(Minecraft.getInstance().getWindow().getGuiScale() * scale * fit);
		try {
			element.draw(g, false);
		} finally {
			UiScale.pop();
			g.pose().popMatrix();
		}
	}

	// ---- positions (the CPS counter can sit right under Keystrokes) ----

	public static boolean isCpsAttached() {
		return cps.attachToKeystrokes.isOn() && keystrokes.isEnabled();
	}

	public static boolean isAttached(HudElement element) {
		return element == cps && isCpsAttached();
	}

	public static float x(HudElement element, float guiWidth) {
		return isAttached(element) ? keystrokes.screenX(guiWidth) : element.screenX(guiWidth);
	}

	public static float y(HudElement element, float guiHeight) {
		if (isAttached(element)) {
			return baseY(keystrokes, guiHeight) + (keystrokes.height() + keystrokes.gap.floatValue()) * scale(keystrokes);
		}
		return baseY(element, guiHeight);
	}

	/** Where an element sits up or down: its own place, or (still at its default place) stacked clear of the others. */
	private static float baseY(HudElement element, float guiHeight) {
		Float stacked = stackedY(element, guiHeight);
		return stacked != null ? stacked : element.screenY(guiHeight);
	}

	// ---- default places never overlap ----

	private static final java.util.Map<HudElement, Float> STACKED = new java.util.IdentityHashMap<>();
	private static long stackFrame = -1;
	private static float stackW = -1;
	private static float stackH = -1;
	private static boolean stacking;

	/** Still where it came: its anchor and offsets are the defaults (in the mode the player is in). */
	static boolean atDefault(HudElement e) {
		return e.anchor.get() == e.anchor.getDefault() && e.offsetX.get().equals(e.offsetX.getDefault())
			&& e.offsetY.get().equals(e.offsetY.getDefault());
	}

	/**
	 * Default places are shares of the screen while boxes grow with the HUD size, so at some sizes neighbours would
	 * overlap (Ping and FPS at 130%). Elements still at their default place are stacked, the one nearest its edge
	 * first, each moved just clear of those before it. Moved elements stay exactly where the player put them.
	 */
	private static @org.jspecify.annotations.Nullable Float stackedY(HudElement element, float guiHeight) {
		if (stacking || !atDefault(element)) {
			return null;
		}
		Minecraft mc = Minecraft.getInstance();
		float guiWidth = mc.getWindow().getGuiScaledWidth();
		long frame = mc.getFrameTimeNs();
		if (frame != stackFrame || guiWidth != stackW || guiHeight != stackH) {
			stackFrame = frame;
			stackW = guiWidth;
			stackH = guiHeight;
			stacking = true;
			try {
				restack(guiWidth, guiHeight);
			} finally {
				stacking = false;
			}
		}
		return STACKED.get(element);
	}

	private static void restack(float guiWidth, float guiHeight) {
		STACKED.clear();
		List<HudElement> list = new java.util.ArrayList<>();
		for (HudElement e : ELEMENTS) {
			if (isShown(e) && !isAttached(e) && atDefault(e)) {
				list.add(e);
			}
		}
		list.sort(java.util.Comparator.comparingDouble(e -> Math.abs(e.offsetY.floatValue()) + (e.anchor.get().fy == 0.5f ? 10 : 0)));
		List<float[]> placed = new java.util.ArrayList<>();
		for (HudElement e : list) {
			float s = e.scaleValue();
			float w = e.width() * s;
			float h = e.height() * s;
			float x = Math.clamp(e.screenX(guiWidth), 0, Math.max(0, guiWidth - w));
			float y = e.screenY(guiHeight);
			boolean up = e.anchor.get().fy == 1;
			for (int pass = 0; pass <= placed.size(); pass++) {
				boolean moved = false;
				for (float[] r : placed) {
					if (x < r[0] + r[2] && x + w > r[0] && y < r[1] + r[3] && y + h > r[1]) {
						y = up ? r[1] - h - 2 : r[1] + r[3] + 2;
						moved = true;
					}
				}
				if (!moved) {
					break;
				}
			}
			STACKED.put(e, y);
			placed.add(new float[] {x, y, w, h});
			if (e == keystrokes && isCpsAttached() && isShown(cps)) {
				// CPS hangs under Keystrokes: it takes room too.
				float cy = y + (keystrokes.height() + keystrokes.gap.floatValue()) * s;
				placed.add(new float[] {x, cy, keystrokes.width() * s, cps.height() * s});
			}
		}
	}

	public static float scale(HudElement element) {
		return isAttached(element) ? keystrokes.scaleValue() : element.scaleValue();
	}

	/** Width CPS should use when attached (the Keystrokes box width), else 0. */
	static float attachedWidth() {
		return isCpsAttached() ? keystrokes.width() : 0;
	}
}
