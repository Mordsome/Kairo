package dev.mordo.kairo.gui.menu;

import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.core.settings.SliderSetting;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.IconRenderer;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.widgets.Binding;
import dev.mordo.kairo.gui.widgets.Button;
import dev.mordo.kairo.gui.widgets.Dropdown;
import dev.mordo.kairo.gui.widgets.Slider;
import dev.mordo.kairo.gui.widgets.ToggleSwitch;
import dev.mordo.kairo.gui.widgets.Widget;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.function.Consumer;

/**
 * Look → Menus: a real Kairo panel built from the real widgets (a title, a switch, a slider, a picker and two buttons),
 * drawn with your settings over your world, so every change shows as you make it. Its values are its own and never
 * saved.
 */
final class MenuSample {
	private final MenuScreen menu;
	private final BooleanSetting show = new BooleanSetting("sample_show", "Show in HUD", true);
	private final BooleanSetting shadow = new BooleanSetting("sample_shadow", "Text shadow", true);
	private final SliderSetting scale = new SliderSetting("sample_scale", "Scale", 1.0, 0.5, 2.0, 0.05).multiplier();
	private final EnumSetting<ClientSettings.HudFont> font = new EnumSetting<>("sample_font", "Font", ClientSettings.HudFont.MINECRAFT);
	private final ToggleSwitch showSwitch = new ToggleSwitch(Binding.normal(show));
	private final ToggleSwitch shadowSwitch = new ToggleSwitch(Binding.normal(shadow));
	private final Slider slider = new Slider(scale, Binding.normal(scale));
	private final Dropdown<ClientSettings.HudFont> picker;
	private final Button done = new Button("Done", null, Button.Style.PRIMARY, () -> { }).textSize(12);
	private final Button edit = new Button("Edit HUD style", null, Button.Style.SUBTLE, () -> { }).textSize(12);
	private final Button reset = new Button("Reset", null, Button.Style.SUBTLE, () -> {
		show.reset();
		shadow.reset();
		scale.reset();
		font.reset();
	}).textSize(11.5f);

	MenuSample(MenuScreen menu) {
		this.menu = menu;
		picker = new Dropdown<>(ClientSettings.HudFont.values(), Binding.normal(font), menu.host());
	}

	float section(GuiGraphicsExtractor g, float x, float y, float w, float mx, float my, float fade, Consumer<Widget> put) {
		float h = 420;
		Fonts.draw(g, Typeface.MONO_BOLD, "LIVE PREVIEW", x + 2, y + 8, 8.5f, Theme.text(0.45f, fade), Fonts.Align.LEFT, 2f, false);
		Fonts.draw(g, Typeface.OUTFIT_REGULAR, "A sample menu, drawn with your settings", x + w, y + 8, 11, Theme.text(0.5f, fade), Fonts.Align.RIGHT, 0, false);
		float top = y + 24;
		// The world behind, as the menus see it.
		Shapes.rect(g, x, top, w, h - 24, 14, Colors.argb(0.10f * fade, 0), Colors.argb(0.10f * fade, 0xFFFFFF), 1);
		float pw = Math.min(560, w - 60);
		float px = x + (w - pw) / 2;
		float py = top + 20;
		float ph = h - 64;
		Shapes.shadow(g, px, py + 10, pw, ph, 18, 24, Colors.argb(0.30f * fade, 0));
		Shapes.glassRect(g, px, py, pw, ph, 18, Theme.glassTint(), Theme.PANEL_BORDER, 1.25f, fade);
		Shapes.rect(g, px + 22, py + 20, 36, 36, 10, Colors.withAlpha(Theme.accent(), 0.18f * fade));
		IconRenderer.draw(g, Icon.GRID, px + 40, py + 38, 18, Colors.multiplyAlpha(Theme.accent(), fade), 1.8f);
		Fonts.draw(g, Typeface.OUTFIT_BOLD, "FPS counter", px + 70, py + 32, 17, Theme.text(1, fade));
		Fonts.draw(g, Typeface.OUTFIT_REGULAR, "HUD · Mods", px + 70, py + 50, 11, Theme.text(0.55f, fade));
		reset.bounds(px + pw - 22 - reset.preferredWidth() - 16, py + 22, reset.preferredWidth() + 16, 30);
		put.accept(reset);
		float ry = py + 74;
		row(g, "Show in HUD", "Top left, under the coordinates", px, ry, pw, fade);
		showSwitch.bounds(px + pw - 22 - ToggleSwitch.WIDTH, ry + 12, ToggleSwitch.WIDTH, ToggleSwitch.HEIGHT);
		put.accept(showSwitch);
		ry += 48;
		row(g, "Text shadow", "Easier to read on snow and sand", px, ry, pw, fade);
		shadowSwitch.bounds(px + pw - 22 - ToggleSwitch.WIDTH, ry + 12, ToggleSwitch.WIDTH, ToggleSwitch.HEIGHT);
		put.accept(shadowSwitch);
		ry += 48;
		row(g, "Font", "", px, ry, pw, fade);
		float dw = Math.max(140, picker.preferredWidth());
		picker.bounds(px + pw - 22 - dw, ry + 6, dw, 32);
		put.accept(picker);
		ry += 48;
		Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, "Scale", px + 22, ry + 12, 12.5f, Theme.text(1, fade));
		slider.bounds(px + 22, ry + 26, pw - 44, 18);
		put.accept(slider);
		ry += 56;
		done.bounds(px + 22, ry, done.preferredWidth() + 30, 34);
		edit.bounds(px + 22 + done.preferredWidth() + 40, ry, edit.preferredWidth() + 26, 34);
		put.accept(done);
		put.accept(edit);
		return h + 12;
	}

	private static void row(GuiGraphicsExtractor g, String name, String line, float px, float y, float pw, float fade) {
		Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, name, px + 22, line.isEmpty() ? y + 22 : y + 16, 12.5f, Theme.text(1, fade));
		if (!line.isEmpty()) {
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, line, px + 22, y + 33, 10.5f, Theme.text(0.55f, fade));
		}
		Shapes.rect(g, px + 22, y + 44, pw - 44, 1, 0, Colors.argb(0.08f * fade, 0xFFFFFF));
	}
}
