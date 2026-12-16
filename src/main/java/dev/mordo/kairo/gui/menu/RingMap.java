package dev.mordo.kairo.gui.menu;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.gui.IconRenderer;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.Toasts;
import dev.mordo.kairo.gui.widgets.Widget;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Look → Ring and corners: the real ring screen, drawn small by the ring's own code with your settings, over the same
 * blurred backdrop. Drag a segment or a corner button to another spot (the places you can drop it light up), drag inside
 * the ring to change its order, or click one (Enter, without a mouse) for a small menu. A tray under it holds the
 * hidden sections.
 */
public final class RingMap {
	private final MenuScreen menu;
	private final RingPage ring;

	// Where the map was drawn last (page units) and its scale (page units per ring view unit).
	private float mapX;
	private float mapY;
	private float mapW;
	private float mapH;
	private float k = 0.5f;
	private float trayY;
	private float trayH;
	private final List<Chip> chips = new ArrayList<>();

	// Dragging.
	private @Nullable RingSection pressed;
	private float pressX;
	private float pressY;
	private boolean dragging;
	private float dragX;
	private float dragY;
	private RingCorners.@Nullable Spot dropSpot;
	private int dropIndex;

	// The small menu (a click, or Enter on the focused one).
	private @Nullable RingSection menuFor;
	private float menuX;
	private float menuY;
	private int menuHover = -1;
	private int menuFocus;
	private static final String[] MENU = {"On the ring", "Top left", "Top right", "Bottom left", "Bottom right", "Hidden", "Move earlier", "Move later"};
	private static final float MENU_W = 170;
	private static final float MENU_ROW = 28;

	// Keyboard: which section Tab moved to on the map.
	private int keyFocus = -1;

	RingMap(MenuScreen menu) {
		this.menu = menu;
		this.ring = new RingPage(menu).asPreview();
	}

	/** As the page's header: the map, the hidden tray and a line on how it works. */
	float section(GuiGraphicsExtractor g, float x, float y, float w, float mx, float my, float fade, Consumer<Widget> put) {
		float viewW = Math.max(1080, menu.viewWidth());
		float viewH = Math.max(810, menu.viewHeight());
		// As big as fits: the whole width, or a height that leaves room for the tray and the rows under it.
		k = Math.min(w / viewW, Math.max(260, menu.viewHeight() * 0.5f) / viewH);
		mapW = viewW * k;
		mapH = viewH * k;
		mapX = x + (w - mapW) / 2;
		mapY = y;
		drawMap(g, mx, my, fade);

		// Hidden sections.
		trayY = y + mapH + 12;
		trayH = 46;
		Shapes.rect(g, x, trayY, w, trayH, 12, Colors.argb(0.04f * fade, 0xFFFFFF), dropSpot == RingCorners.Spot.HIDDEN && dragging
			? Colors.multiplyAlpha(Theme.accent(), fade) : Colors.argb(0.12f * fade, 0xFFFFFF), dragging ? 1.5f : 1);
		Fonts.draw(g, Typeface.MONO_BOLD, "HIDDEN", x + 16, trayY + trayH / 2, 8.5f, Theme.text(0.45f, fade), Fonts.Align.LEFT, 2f, false);
		List<RingSection> hidden = RingCorners.hidden();
		while (chips.size() < hidden.size()) {
			chips.add(new Chip());
		}
		float cx = x + 92;
		for (int i = 0; i < hidden.size(); i++) {
			Chip chip = chips.get(i);
			chip.section = hidden.get(i);
			float cw = Fonts.width(Typeface.OUTFIT_SEMIBOLD, chip.section.title, 12) + 28;
			chip.bounds(cx, trayY + 8, cw, trayH - 16);
			chip.draw(g, fade, chip.section == pressed && dragging, keyFocus >= 0 && order().indexOf(chip.section) == keyFocus);
			cx += cw + 8;
		}
		if (hidden.isEmpty()) {
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, "Nothing hidden", x + 92, trayY + trayH / 2, 11.5f, Theme.text(0.4f, fade));
		}
		Fonts.draw(g, Typeface.OUTFIT_REGULAR, "Drag a name to move it, or click it for a menu. The ring holds 3 to 8, and number keys follow its order.",
			x + w - 16, trayY + trayH / 2, 11, Theme.text(0.5f, fade), Fonts.Align.RIGHT, 0, false);

		if (menuFor != null) {
			drawMenu(g, mx, my, fade);
		}
		return mapH + 12 + trayH + 22;
	}

	private void drawMap(GuiGraphicsExtractor g, float mx, float my, float fade) {
		Shapes.rect(g, mapX, mapY, mapW, mapH, 14, Colors.argb(0.22f * fade, 0), Colors.argb(0.12f * fade, 0xFFFFFF), 1);
		g.enableScissor(Math.round(mapX), Math.round(mapY), Math.round(mapX + mapW), Math.round(mapY + mapH));
		try {
			g.pose().pushMatrix();
			g.pose().translate(mapX, mapY);
			g.pose().scale(k, k);
			float vw = mapW / k;
			float vh = mapH / k;
			ring.lift(dragging ? pressed : null);
			ring.render(g, (mx - mapX) / k, (my - mapY) / k, vw, vh, false);
			if (dragging) {
				drawDropZones(g, vw, vh, fade);
			}
			drawKeyFocus(g, fade);
			g.pose().popMatrix();
		} finally {
			g.disableScissor();
		}
		if (dragging && pressed != null) {
			// The section being dragged follows the mouse.
			String label = pressed.title;
			float w = Fonts.width(Typeface.OUTFIT_SEMIBOLD, label, 12) + 40;
			Shapes.rect(g, dragX - w / 2, dragY - 15, w, 30, 15, Colors.multiplyAlpha(Theme.accent() | 0xFF000000, fade));
			IconRenderer.draw(g, pressed.icon, dragX - w / 2 + 16, dragY, 14, Colors.multiplyAlpha(Theme.inkOn(Theme.accent()), fade), 1.8f);
			Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, label, dragX - w / 2 + 28, dragY, 12, Colors.multiplyAlpha(Theme.inkOn(Theme.accent()), fade));
		}
	}

	/** Where a dragged section can go: the ring and the four corners light up, the one under the mouse brightest. */
	private void drawDropZones(GuiGraphicsExtractor g, float vw, float vh, float fade) {
		int accent = Theme.accent();
		float cx = vw / 2;
		float cy = vh / 2;
		boolean overRing = dropSpot == RingCorners.Spot.RING;
		Shapes.ring(g, cx, cy, 300, overRing ? 4 : 2, Colors.withAlpha(accent, (overRing ? 0.9f : 0.4f) * fade));
		for (RingCorners.Spot spot : RingCorners.Spot.CORNERS) {
			float[] r = zone(spot, vw, vh);
			boolean over = dropSpot == spot;
			Shapes.rect(g, r[0], r[1], r[2], r[3], 18, Colors.withAlpha(accent, (over ? 0.14f : 0.05f) * fade),
				Colors.withAlpha(accent, (over ? 0.9f : 0.35f) * fade), over ? 3 : 2);
			String label = spot.label.toUpperCase(java.util.Locale.ROOT);
			Fonts.draw(g, Typeface.MONO_BOLD, label, spot.right() ? r[0] + r[2] - 18 : r[0] + 18, spot.bottom() ? r[1] + 22 : r[1] + r[3] - 22, 16,
				Colors.withAlpha(accent, 0.8f * fade), spot.right() ? Fonts.Align.RIGHT : Fonts.Align.LEFT, 3f, false);
		}
	}

	/** A corner's drop area in ring view units: x, y, w, h. */
	private static float[] zone(RingCorners.Spot spot, float vw, float vh) {
		float w = Math.max(200, vw / 2 - 300 - 30);
		float h = vh / 2 - 20;
		float x = spot.right() ? vw - w - 8 : 8;
		float y = spot.bottom() ? vh / 2 + 12 : 8;
		return new float[]{x, y, w, h};
	}

	private void drawKeyFocus(GuiGraphicsExtractor g, float fade) {
		if (keyFocus < 0) {
			return;
		}
		List<RingSection> order = order();
		if (keyFocus >= order.size()) {
			keyFocus = -1;
			return;
		}
		RingSection s = order.get(keyFocus);
		for (RingPage.CornerButton b : ring.cornerButtons()) {
			if (b.section() == s) {
				Shapes.rect(g, b.x() - 4, b.y() - 4, b.w() + 8, b.h() + 8, 12, 0, Colors.withAlpha(Theme.accent(), fade), 3);
				return;
			}
		}
		RingSection[] active = RingSection.active();
		for (int i = 0; i < active.length; i++) {
			if (active[i] == s) {
				float vw = mapW / k;
				float vh = mapH / k;
				double mid = -Math.PI / 2 + i * Math.PI * 2 / active.length;
				float lx = vw / 2 + (float) Math.cos(mid) * 201;
				float ly = vh / 2 + (float) Math.sin(mid) * 201;
				Shapes.ring(g, lx, ly, 62, 3, Colors.withAlpha(Theme.accent(), fade));
				return;
			}
		}
	}

	/** Every section in map order: the ring, the corners, the hidden ones (what Tab walks through). */
	private static List<RingSection> order() {
		List<RingSection> all = new ArrayList<>(List.of(RingSection.active()));
		for (RingCorners.Spot spot : RingCorners.Spot.CORNERS) {
			all.addAll(RingCorners.in(spot));
		}
		all.addAll(RingCorners.hidden());
		return all;
	}

	// ---- the small menu ----

	private void openMenu(RingSection section, float x, float y) {
		menuFor = section;
		menuX = Math.min(x, mapX + mapW - MENU_W);
		menuY = Math.min(y, mapY + mapH + 60 - MENU.length * MENU_ROW);
		menuFocus = 0;
		dev.mordo.kairo.sound.UiSounds.click();
	}

	private void drawMenu(GuiGraphicsExtractor g, float mx, float my, float fade) {
		float h = MENU.length * MENU_ROW + 12;
		Shapes.shadow(g, menuX, menuY + 6, MENU_W, h, 12, 18, Colors.argb(0.4f * fade, 0));
		Shapes.glassRect(g, menuX, menuY, MENU_W, h, 12, Theme.glassTint(), Theme.PANEL_BORDER, 1.25f, fade);
		RingCorners.Spot now = RingCorners.spotOf(menuFor);
		menuHover = -1;
		for (int i = 0; i < MENU.length; i++) {
			float ry = menuY + 6 + i * MENU_ROW;
			boolean over = mx >= menuX && mx <= menuX + MENU_W && my >= ry && my < ry + MENU_ROW;
			if (over) {
				menuHover = i;
			}
			boolean here = i < 6 && RingCorners.Spot.values()[i] == now;
			if (over || i == menuFocus) {
				Shapes.rect(g, menuX + 6, ry, MENU_W - 12, MENU_ROW, 7, Colors.argb(0.10f * fade, 0xFFFFFF));
			}
			Fonts.draw(g, Typeface.OUTFIT_MEDIUM, MENU[i], menuX + 18, ry + MENU_ROW / 2, 12,
				here ? Colors.multiplyAlpha(Theme.accent(), fade) : Theme.text(i >= 6 ? 0.75f : 0.95f, fade));
			if (i == 5) {
				Shapes.rect(g, menuX + 12, ry + MENU_ROW + 1, MENU_W - 24, 1, 0, Colors.argb(0.10f * fade, 0xFFFFFF));
			}
		}
	}

	private void choose(int option) {
		RingSection section = menuFor;
		menuFor = null;
		if (section == null) {
			return;
		}
		String problem;
		if (option < 6) {
			problem = RingCorners.move(section, RingCorners.Spot.values()[option], -1);
		} else {
			problem = RingCorners.shift(section, option == 6 ? -1 : 1);
		}
		feedback(problem);
	}

	private static void feedback(@Nullable String problem) {
		if (problem != null) {
			Toasts.show(problem, Theme.accent());
		} else {
			dev.mordo.kairo.sound.UiSounds.click();
		}
	}

	// ---- input ----

	private boolean inMap(float x, float y) {
		return x >= mapX && x <= mapX + mapW && y >= mapY && y <= mapY + mapH;
	}

	private @Nullable RingSection sectionAt(float x, float y) {
		for (Chip chip : chips) {
			if (chip.section != null && chip.contains(x, y) && RingCorners.spotOf(chip.section) == RingCorners.Spot.HIDDEN) {
				return chip.section;
			}
		}
		if (!inMap(x, y)) {
			return null;
		}
		float vx = (x - mapX) / k;
		float vy = (y - mapY) / k;
		for (RingPage.CornerButton b : ring.cornerButtons()) {
			if (b.contains(vx, vy)) {
				return b.section();
			}
		}
		int seg = ring.segmentAt(vx, vy);
		RingSection[] active = RingSection.active();
		return seg >= 0 && seg < active.length ? active[seg] : null;
	}

	boolean onClick(float x, float y, int button) {
		if (menuFor != null) {
			float h = MENU.length * MENU_ROW + 12;
			if (x >= menuX && x <= menuX + MENU_W && y >= menuY && y <= menuY + h) {
				if (menuHover >= 0) {
					choose(menuHover);
				}
			} else {
				menuFor = null;
			}
			return true;
		}
		if (button != InputConstants.MOUSE_BUTTON_LEFT) {
			return false;
		}
		RingSection hit = sectionAt(x, y);
		if (hit == null) {
			return false;
		}
		pressed = hit;
		pressX = x;
		pressY = y;
		dragging = false;
		keyFocus = -1;
		return true;
	}

	boolean onDrag(float x, float y, int button) {
		if (pressed == null) {
			return false;
		}
		if (!dragging && Math.abs(x - pressX) + Math.abs(y - pressY) > 6) {
			dragging = true;
		}
		dragX = x;
		dragY = y;
		if (dragging) {
			findDrop(x, y);
		}
		return true;
	}

	private void findDrop(float x, float y) {
		dropSpot = null;
		dropIndex = -1;
		if (y >= trayY && y <= trayY + trayH) {
			dropSpot = RingCorners.Spot.HIDDEN;
			return;
		}
		if (!inMap(x, y)) {
			return;
		}
		float vx = (x - mapX) / k;
		float vy = (y - mapY) / k;
		float vw = mapW / k;
		float vh = mapH / k;
		if (ring.onRing(vx, vy)) {
			dropSpot = RingCorners.Spot.RING;
			dropIndex = ring.ringSlotAt(vx, vy);
			return;
		}
		for (RingCorners.Spot spot : RingCorners.Spot.CORNERS) {
			float[] r = zone(spot, vw, vh);
			if (vx >= r[0] && vx <= r[0] + r[2] && vy >= r[1] && vy <= r[1] + r[3]) {
				dropSpot = spot;
				// Its place in the corner: before the first button whose middle is past the mouse.
				dropIndex = RingCorners.in(spot).size();
				for (RingPage.CornerButton b : ring.cornerButtons()) {
					if (b.spot() == spot && b.section() != pressed) {
						float middle = b.y() + b.h() / 2;
						if (spot.bottom() ? vy > middle : vy < middle) {
							dropIndex = Math.min(dropIndex, b.index());
						}
					}
				}
				return;
			}
		}
	}

	boolean onRelease(float x, float y, int button) {
		if (pressed == null) {
			return false;
		}
		RingSection section = pressed;
		pressed = null;
		if (!dragging) {
			openMenu(section, x, y);
			return true;
		}
		dragging = false;
		if (dropSpot != null) {
			int index = dropIndex;
			if (dropSpot.corner() && RingCorners.spotOf(section) == dropSpot && index > RingCorners.in(dropSpot).indexOf(section)) {
				index--; // taking it out first moves everything after it up one
			}
			feedback(RingCorners.move(section, dropSpot, index));
		}
		dropSpot = null;
		return true;
	}

	boolean keyPressed(KeyEvent event) {
		if (menuFor != null) {
			if (event.key() == InputConstants.KEY_ESCAPE) {
				menuFor = null;
				return true;
			}
			if (event.isDown()) {
				menuFocus = (menuFocus + 1) % MENU.length;
				return true;
			}
			if (event.isUp()) {
				menuFocus = Math.floorMod(menuFocus - 1, MENU.length);
				return true;
			}
			if (event.isConfirmation() || event.isSelection()) {
				choose(menuFocus);
				return true;
			}
			return true;
		}
		if (event.isCycleFocus() && mapH > 0) {
			List<RingSection> order = order();
			keyFocus = keyFocus < 0 ? 0 : Math.floorMod(keyFocus + (event.hasShiftDown() ? -1 : 1), order.size());
			RingSection s = order.get(keyFocus);
			var narrator = net.minecraft.client.Minecraft.getInstance().getNarrator();
			if (narrator.isActive()) {
				narrator.saySystemNow(net.minecraft.network.chat.Component.literal(s.title + ", " + RingCorners.spotOf(s).label.toLowerCase(java.util.Locale.ROOT)
					+ ". Enter for where it goes"));
			}
			return true;
		}
		if ((event.isConfirmation() || event.isSelection()) && keyFocus >= 0) {
			List<RingSection> order = order();
			if (keyFocus < order.size()) {
				openMenu(order.get(keyFocus), mapX + mapW / 2 - MENU_W / 2, mapY + 30);
			}
			return true;
		}
		return false;
	}

	/** A hidden section in the tray. */
	private static final class Chip {
		@Nullable RingSection section;
		float x;
		float y;
		float w;
		float h;

		void bounds(float x, float y, float w, float h) {
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
		}

		boolean contains(float px, float py) {
			return px >= x && px <= x + w && py >= y && py <= y + h;
		}

		void draw(GuiGraphicsExtractor g, float fade, boolean lifted, boolean focused) {
			if (section == null) {
				return;
			}
			float a = fade * (lifted ? 0.3f : 1);
			Shapes.rect(g, x, y, w, h, h / 2, Colors.argb(0.08f * a, 0xFFFFFF), focused ? Colors.withAlpha(Theme.accent(), a) : Colors.argb(0.22f * a, 0xFFFFFF),
				focused ? 2 : 1);
			Fonts.drawCentered(g, Typeface.OUTFIT_SEMIBOLD, section.title, x + w / 2, y + h / 2, 12, Theme.text(0.95f, a));
		}
	}

	/** For the tours: the map's scale and where it is. */
	public float[] bounds() {
		return new float[]{mapX, mapY, mapW, mapH, k};
	}
}
