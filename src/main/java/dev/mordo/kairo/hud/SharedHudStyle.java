package dev.mordo.kairo.hud;

import dev.mordo.kairo.core.Category;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Module;
import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.ColorSetting;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.core.settings.SliderSetting;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.widgets.Button;
import dev.mordo.kairo.gui.widgets.SettingsList;
import dev.mordo.kairo.gui.widgets.WidgetHost;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The HUD style: one style for all HUD mods (its switch on), or each mod its own (off, as before 0.5). Holds the seven
 * shared settings; Scale stays per mod (it's layout). HUD mods read these while it's on and they have no style of their
 * own, and keep their own saved values all along.
 */
public final class SharedHudStyle extends Module implements SettingsList.HasSection {
	private static @Nullable SharedHudStyle instance;

	public final BooleanSetting background = add(new BooleanSetting("background", "Background", true));
	public final ColorSetting backgroundColor = add(new ColorSetting("background_color", "Background colour", 0x73000000).themeBackground()
		.visibleWhen(background::isOn));
	public final SliderSetting cornerRadius = add(new SliderSetting("corner_radius", "Corner radius", 0, 0, 8, 0.5).unit("px")
		.visibleWhen(background::isOn));
	public final ColorSetting textColor = add(new ColorSetting("text_color", "Label colour", 0xFFFFFFFF).themeText());
	public final ColorSetting valueColor = add(new ColorSetting("value_color", "Value colour", 0xFF7FD8FF).followsAccent());
	public final BooleanSetting textShadow = add(new BooleanSetting("text_shadow", "Text shadow", true));
	public final SliderSetting padding = add(new SliderSetting("padding", "Padding", 3, 0, 10, 1).unit("px"));
	/** Set once 0.5's move to the shared style has run. */
	public final BooleanSetting moved = add(new BooleanSetting("moved", "Moved to the HUD style", false).<BooleanSetting>hidden());

	public SharedHudStyle() {
		super("hud_style", "HUD style", "One style for all HUD mods, or each mod its own", Category.HUD, Icon.BRUSH, true);
		instance = this;
	}

	@Override
	public boolean countsAsMod() {
		return false;
	}

	public static @Nullable SharedHudStyle get() {
		return instance;
	}

	/** One style for all HUD mods. */
	public static boolean on() {
		return instance != null && instance.enabled.get();
	}

	/** The seven style settings, in the same order as {@link HudElement#style()}. */
	public List<Setting<?>> style() {
		return List.of(background, backgroundColor, cornerRadius, textColor, valueColor, textShadow, padding);
	}

	@Override
	public void init() {
		if (!moved.getNormal()) {
			move();
			moved.set(true);
		}
		// A HUD mod that came later (an addon) decides once: its own style if it was designed apart, else the shared one.
		for (HudElement element : HudManager.elements()) {
			if (!element.ownStyleDecided.getNormal()) {
				element.ownStyle.set(element.designedApart());
				element.ownStyleDecided.set(true);
			}
		}
	}

	/**
	 * 0.5's first start. A new player starts shared. A player whose HUD mods all share one style starts shared with
	 * those values; anyone else keeps each mod's own, so nobody's HUD changes. A mod designed with its own defaults (the
	 * Music Visualiser's has no background) and never changed keeps its own style either way.
	 */
	public void move() {
		List<HudElement> all = HudManager.elements();
		boolean newPlayer = !ClientSettings.INSTANCE.onboarded.getNormal();
		HudElement model = null;
		boolean same = true;
		for (HudElement element : all) {
			if (element.designedApart() && element.untouched()) {
				continue;
			}
			if (model == null) {
				model = element;
			} else if (!sameStyle(model, element)) {
				same = false;
			}
		}
		boolean shared = newPlayer || same;
		if (shared && model != null && !newPlayer) {
			List<Setting<?>> from = model.style();
			List<Setting<?>> to = style();
			for (int i = 0; i < to.size(); i++) {
				copy(from.get(i), to.get(i));
			}
		}
		enabled.set(shared);
		for (HudElement element : all) {
			element.ownStyle.set(element.designedApart() && element.untouched());
			element.ownStyleDecided.set(true);
		}
	}

	private static boolean sameStyle(HudElement a, HudElement b) {
		List<Setting<?>> x = a.style();
		List<Setting<?>> y = b.style();
		for (int i = 0; i < x.size(); i++) {
			if (!saved(x.get(i)).equals(saved(y.get(i)))) {
				return false;
			}
		}
		return true;
	}

	/** A setting's saved value, PvP override included, for comparing. */
	static String saved(Setting<?> s) {
		return s.normalJson() + "|" + (s.shouldWritePvp() ? s.pvpJson().toString() : "");
	}

	/** Copies one setting's saved value (and PvP override) to another of the same kind. */
	static void copy(Setting<?> from, Setting<?> to) {
		to.loadNormal(from.normalJson());
		if (from.shouldWritePvp()) {
			to.loadPvp(from.pvpJson());
		} else {
			to.loadPvp(com.google.gson.JsonNull.INSTANCE);
		}
		to.notifyEffectiveChanged();
	}

	// ---- its page: the switch, and a live preview of several HUD mods together ----

	@Override
	public SettingsList.Section settingsSection(WidgetHost host) {
		Button shared = new Button("One style for all HUD mods", Icon.CHECK, Button.Style.PRIMARY, () -> enabled.set(true)).textSize(12);
		Button sharedOff = new Button("One style for all HUD mods", null, Button.Style.SUBTLE, () -> enabled.set(true)).textSize(12);
		Button own = new Button("Each mod its own style", Icon.CHECK, Button.Style.PRIMARY, () -> enabled.set(false)).textSize(12);
		Button ownOff = new Button("Each mod its own style", null, Button.Style.SUBTLE, () -> enabled.set(false)).textSize(12);
		return (g, x, y, w, mx, my, fade, put) -> {
			boolean on = enabled.getNormal();
			Button a = on ? shared : sharedOff;
			Button b = on ? ownOff : own;
			float aw = a.preferredWidth() + 24;
			float bw = b.preferredWidth() + 24;
			a.bounds(x, y, aw, 36);
			b.bounds(x + aw + 10, y, bw, 36);
			put.accept(a);
			put.accept(b);
			String line = on ? "Every HUD mod uses the settings below, unless you give one its own style."
				: "Each HUD mod keeps its own Background, colours, corners, shadow and padding.";
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, line, x, y + 54, 11.5f, Theme.text(0.6f, fade));
			// Several HUD mods together, as they look now.
			float py = y + 72;
			float ph = 92;
			Shapes.rect(g, x, py, w, ph, 14, Colors.argb(0.22f * fade, 0x000000), Colors.argb(0.08f * fade, 0xFFFFFF), 1);
			String[] ids = {"fps", "ping", "cps", "coordinates"};
			float cell = w / ids.length;
			float unit = net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof dev.mordo.kairo.gui.KairoScreen screen ? screen.unit() : 1;
			for (int i = 0; i < ids.length; i++) {
				for (HudElement element : HudManager.elements()) {
					if (element.id().equals(ids[i])) {
						HudManager.renderPreview(g, element, x + cell * (i + 0.5f), py + ph / 2, cell - 20, ph - 20, unit);
					}
				}
			}
			return 72 + ph + 18;
		};
	}
}
