package dev.mordo.kairo.gui.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Easing;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** A row of two to four choices side by side, one of them lit (Glass / Solid / Flat dark). */
public final class Segmented extends Widget {
	private final List<String> labels;
	private final IntSupplier selected;
	private final IntConsumer pick;
	private final Animation slide;
	private float width = 300;

	public Segmented(List<String> labels, IntSupplier selected, IntConsumer pick) {
		this.labels = labels;
		this.selected = selected;
		this.pick = pick;
		this.slide = new Animation(Math.max(0, selected.getAsInt()));
		this.h = 32;
	}

	/** For an enum setting: its labels, in order. */
	@SuppressWarnings({"unchecked", "rawtypes"})
	public static Segmented of(EnumSetting setting, Binding binding) {
		Enum[] values = (Enum[]) setting.values();
		List<String> labels = new java.util.ArrayList<>();
		for (Enum value : values) {
			labels.add(value instanceof EnumSetting.Labeled l ? l.label() : value.name());
		}
		return new Segmented(labels, () -> ((Enum) binding.get()).ordinal(), i -> {
			binding.set(values[i]);
			dev.mordo.kairo.sound.UiSounds.click();
		});
	}

	public Segmented width(float width) {
		this.width = width;
		return this;
	}

	@Override
	public float preferredWidth() {
		return width;
	}

	@Override
	public float preferredHeight() {
		return h;
	}

	@Override
	protected void draw(GuiGraphicsExtractor g, float mx, float my, float fade) {
		int n = labels.size();
		float cell = w / n;
		int at = selected.getAsInt();
		slide.animateTo(Math.max(0, at), 220, Easing.UI);
		float alpha = fade * (enabled ? 1 : 0.4f);
		Shapes.rect(g, x, y, w, h, Math.min(8, h / 2), Colors.argb(0.30f * alpha, 0), Colors.argb(0.10f * alpha, 0xFFFFFF), 1);
		if (at >= 0) {
			float sx = x + 3 + slide.value() * cell;
			Shapes.rect(g, sx, y + 3, cell - 6, h - 6, Math.min(6, (h - 6) / 2), Colors.multiplyAlpha(Theme.accent() | 0xFF000000, alpha));
		}
		int hoverAt = contains(mx, my) ? (int) Math.clamp((mx - x) / cell, 0, n - 1) : -1;
		for (int i = 0; i < n; i++) {
			boolean lit = i == at;
			int ink = lit ? Theme.inkOn(Theme.accent()) : Theme.text(i == hoverAt ? 1f : 0.82f, 1);
			Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, Fonts.ellipsize(Typeface.OUTFIT_SEMIBOLD, labels.get(i), 12, cell - 12), x + cell * i + cell / 2,
				y + h / 2, 12, Colors.multiplyAlpha(ink, alpha), Fonts.Align.CENTER, 0, false);
		}
	}

	@Override
	public boolean mouseClicked(float mx, float my, int button) {
		if (button != InputConstants.MOUSE_BUTTON_LEFT || !enabled) {
			return false;
		}
		int i = (int) Math.clamp((mx - x) / (w / labels.size()), 0, labels.size() - 1);
		if (i != selected.getAsInt()) {
			pick.accept(i);
		}
		return true;
	}
}
