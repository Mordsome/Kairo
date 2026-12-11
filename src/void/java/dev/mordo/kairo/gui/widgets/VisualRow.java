package dev.mordo.kairo.gui.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.IconRenderer;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.Nullable;

import java.util.function.BooleanSupplier;

/**
 * One row in Kairo Void's Visuals list: a small icon, the name, a switch and a heart. Clicking the row shows the visual
 * beside the list; the switch and the heart work right there. Right-click also stars it.
 */
public final class VisualRow extends Widget {
	public static final float HEIGHT = 40;
	private static final float RADIUS = 10;

	private final String name;
	private final Icon icon;
	private final @Nullable ToggleSwitch toggle;
	private final @Nullable Binding<Boolean> value;
	private final BooleanSupplier selected;
	private final Runnable select;
	private final BooleanSupplier favourite;
	private final Runnable toggleFavourite;
	private final Animation picked = new Animation(0);
	private final Animation on;
	private final Animation heartHover = new Animation(0);
	public final Animation appear = new Animation(1);

	/** {@code value} null: a row without a switch (always on, or something you pick inside). */
	public VisualRow(String name, Icon icon, @Nullable Binding<Boolean> value, BooleanSupplier selected, Runnable select,
					 BooleanSupplier favourite, Runnable toggleFavourite) {
		this.name = name;
		this.icon = icon;
		this.value = value;
		this.toggle = value == null ? null : new ToggleSwitch(value);
		this.selected = selected;
		this.select = select;
		this.favourite = favourite;
		this.toggleFavourite = toggleFavourite;
		this.on = new Animation(value != null && value.get() ? 1 : 0);
	}

	public String name() {
		return name;
	}

	private float heartX() {
		return x + w - 22;
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, float mx, float my, float fade) {
		float a = appear.value() * fade;
		if (a <= 0.002f) {
			return;
		}
		picked.animateTo(selected.getAsBoolean() ? 1 : 0, 200);
		on.animateTo(value != null && value.get() ? 1 : 0, 240);
		float p = picked.value();
		float t = on.value();
		float hv = hover.value();
		int accent = Theme.accent() | 0xFF000000;
		int fill = Colors.lerp(Colors.lerp(0x00FFFFFF, Theme.SURFACE_HOVER, hv), Colors.withAlpha(accent, 0.15f), p);
		int stroke = Colors.lerp(Colors.lerp(0x00FFFFFF, Theme.BORDER, hv), Colors.withAlpha(accent, 0.4f), p);
		Shapes.surface(g, x, y, w, h, RADIUS, fill, stroke, stroke == 0x00FFFFFF ? 0 : 1, a);

		float cy = y + h / 2;
		// The icon, on a little disc that takes your colour when the visual is on.
		Shapes.circle(g, x + 22, cy, 13, Colors.multiplyAlpha(Colors.lerp(0x12FFFFFF, Colors.withAlpha(accent, 0.22f), t), a));
		int iconColor = Colors.lerp(Theme.text(0.62f), Colors.lerp(accent, 0xFFFFFFFF, 0.25f), Math.max(t, p * 0.6f));
		IconRenderer.draw(g, icon, x + 22, cy, 14, Colors.multiplyAlpha(iconColor, a), 2f);

		float right = heartX() - 14;
		if (toggle != null) {
			toggle.bounds(right - ToggleSwitch.WIDTH, cy - ToggleSwitch.HEIGHT / 2, ToggleSwitch.WIDTH, ToggleSwitch.HEIGHT);
			toggle.render(g, mx, my, a, hv > 0);
			right = toggle.x - 10;
		}
		Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, Fonts.ellipsize(Typeface.OUTFIT_SEMIBOLD, name, 12.5f, right - (x + 44)), x + 44, cy, 12.5f,
			Colors.multiplyAlpha(Colors.lerp(Theme.text(0.85f), Theme.text(1f), Math.max(p, hv)), a));

		boolean starred = favourite.getAsBoolean();
		boolean overHeart = Math.abs(mx - heartX()) <= 11 && Math.abs(my - cy) <= 11;
		heartHover.animateTo(overHeart ? 1 : 0, 140);
		float hh = heartHover.value();
		// A heart on every row: outlined, filled when it's a favourite.
		float size = 12 + hh * 1.5f;
		if (starred) {
			int heart = Colors.lerp(accent, 0xFFFFFFFF, 0.3f);
			IconRenderer.draw(g, Icon.HEART, heartX(), cy + 0.5f, size, Colors.multiplyAlpha(heart, a), 7f);
		} else {
			float heartA = 0.3f + 0.2f * Math.max(hv, p) + 0.4f * hh;
			IconRenderer.draw(g, Icon.HEART, heartX(), cy + 0.5f, size, Colors.multiplyAlpha(Theme.text(1), a * heartA), 1.8f);
		}
	}

	@Override
	public boolean mouseClicked(float mx, float my, int button) {
		if (!contains(mx, my)) {
			return false;
		}
		if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
			toggleFavourite.run();
			return true;
		}
		if (button != InputConstants.MOUSE_BUTTON_LEFT) {
			return false;
		}
		if (Math.abs(mx - heartX()) <= 13) {
			toggleFavourite.run();
			return true;
		}
		if (toggle != null && mx >= toggle.x - 6 && mx <= toggle.x + toggle.w + 6) {
			return toggle.mouseClicked(mx, my, button);
		}
		if (!selected.getAsBoolean()) {
			dev.mordo.kairo.sound.UiSounds.click();
		}
		select.run();
		return true;
	}
}
