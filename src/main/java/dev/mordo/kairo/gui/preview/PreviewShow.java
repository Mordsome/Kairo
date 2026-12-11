package dev.mordo.kairo.gui.preview;

import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.render.Visuals;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * What a preview shows. The settings of its own row are drawn as they are, unless every one of them is off: then the
 * picture shows them all (so you can see what switching the row on would do). Other rows' effects that would draw in the
 * same scene are kept out. Only while the preview draws ({@link #begin} to {@link #end}); nothing is saved.
 */
public final class PreviewShow {
	private record Item(Setting<Object> setting, Object off, Object on, boolean mine) {
	}

	private final List<Item> items = new ArrayList<>();

	/** A part of this row: {@code off} is its "off" value, {@code on} what to show when the row is all off. */
	@SuppressWarnings("unchecked")
	public <T> PreviewShow mine(Setting<T> setting, T off, T on) {
		items.add(new Item((Setting<Object>) setting, off, on, true));
		return this;
	}

	public PreviewShow mine(BooleanSetting setting) {
		return mine(setting, false, true);
	}

	/** Another row's effect drawn by the same code: kept off in this picture. */
	@SuppressWarnings("unchecked")
	public <T> PreviewShow hide(Setting<T> setting, T off) {
		items.add(new Item((Setting<Object>) setting, off, off, false));
		return this;
	}

	public PreviewShow hide(BooleanSetting setting) {
		return hide(setting, false);
	}

	/** Whether this setting is already part of the picture (shown or hidden). */
	public boolean has(Setting<?> setting) {
		for (Item i : items) {
			if (i.setting() == setting) {
				return true;
			}
		}
		return false;
	}

	/** True when a part of this row is switched on. */
	public boolean anyOn() {
		for (Item i : items) {
			if (i.mine() && !Objects.equals(i.setting().getNormal(), i.off())) {
				return true;
			}
		}
		return false;
	}

	public void begin() {
		boolean any = anyOn();
		Visuals.previewing = true;
		for (Item i : items) {
			if (!i.mine()) {
				i.setting().showInPreview(i.off());
			} else if (!any) {
				i.setting().showInPreview(i.on());
			}
		}
	}

	public void end() {
		Visuals.previewing = false;
		for (Item i : items) {
			i.setting().showInPreview(null);
		}
	}

	/** Runs {@code draw} between {@link #begin} and {@link #end}. */
	public void during(Runnable draw) {
		begin();
		try {
			draw.run();
		} finally {
			end();
		}
	}
}
