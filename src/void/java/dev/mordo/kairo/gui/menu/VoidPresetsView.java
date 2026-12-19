package dev.mordo.kairo.gui.menu;

import com.google.gson.JsonElement;
import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.core.VoidLevels;
import dev.mordo.kairo.core.VoidPresetStore;
import dev.mordo.kairo.core.VoidPresets;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.core.settings.EnumSetting;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.core.settings.SliderSetting;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.IconRenderer;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.Toasts;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.gui.pictures.Pictures;
import dev.mordo.kairo.gui.preview.Peek;
import dev.mordo.kairo.gui.widgets.Button;
import dev.mordo.kairo.gui.widgets.ScrollState;
import dev.mordo.kairo.gui.widgets.Segmented;
import dev.mordo.kairo.gui.widgets.TextField;
import dev.mordo.kairo.gui.widgets.Widget;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.SkyPreview;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Visuals → Presets in Kairo Void: three tabs (Effect levels, Moods, Yours) of cards on the left; the one picked on the
 * right with what it does to every Visuals row, and its buttons. Levels read {@link VoidLevels}, the same list as the
 * quick buttons at the top of Visuals; moods are the atmosphere and crystal half of {@link VoidPresets}; yours live in
 * {@link VoidPresetStore}.
 */
final class VoidPresetsView {
	/** A Visuals row: its name, its group and its settings. */
	record Row(String name, String group, List<Setting<?>> settings) {
	}

	/** Places a widget for this frame (the page's own put). */
	interface Placer {
		void put(Widget widget, GuiGraphicsExtractor g, float mx, float my, float fade, boolean live);
	}

	private enum Tab {
		LEVELS("Effect levels"),
		MOODS("Moods"),
		MINE("Yours");

		final String label;

		Tab(String label) {
			this.label = label;
		}
	}

	/** One preset of any kind. */
	private interface Preset {
		String name();

		String kind();

		String line();

		String cardLine();

		/** What it sets: each setting and its value ({@code null}: leaves yours). */
		Map<Setting<?>, @Nullable Object> changes();

		boolean inUse();

		void apply();

		void art(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float alpha);
	}

	private final java.util.function.Supplier<List<Row>> rows;
	/** Every Visuals setting, the effect level last (so putting yours back ends on your level). */
	private final java.util.function.Supplier<List<Setting<?>>> visuals;
	private Tab tab = Tab.LEVELS;
	private final Map<Tab, Integer> picked = new java.util.EnumMap<>(Tab.class);
	private final Segmented tabs;
	private final Button paste;
	private final Button newPreset;
	private final Button use;
	private final TryButton tryIt = new TryButton();
	private final Button copy;
	private final Button rename;
	private final Button update;
	private final Button retake;
	private final Button share;
	private final Button delete;
	private final TextField nameField;
	private boolean renaming;
	private long deleteArmedUntil;
	private final ScrollState cardScroll = new ScrollState();
	private final ScrollState detailScroll = new ScrollState();
	private final List<Card> cards = new ArrayList<>();
	private final Map<Object, SkyPreview> skies = new java.util.HashMap<>();
	private float gridX;
	private float gridW;
	private float gridTop;
	private float gridBottom;
	private float detailX;
	private float detailW;
	private float detailTop;
	private float detailBottom;

	VoidPresetsView(java.util.function.Supplier<List<Row>> rows, java.util.function.Supplier<List<Setting<?>>> visuals) {
		this.rows = rows;
		this.visuals = visuals;
		tabs = new Segmented(List.of(Tab.LEVELS.label, Tab.MOODS.label, Tab.MINE.label), () -> tab.ordinal(), i -> {
			tab = Tab.values()[i];
			renaming = false;
			cardScroll.reset();
			detailScroll.reset();
		});
		paste = new Button("Paste a code", Icon.NOTE, Button.Style.SUBTLE, this::paste).textSize(11.5f);
		newPreset = new Button("New preset", Icon.PLUS, Button.Style.GHOST, this::newPreset).textSize(11.5f);
		use = new Button("Use this preset", Icon.CHECK, Button.Style.PRIMARY, () -> {
			Preset p = selected();
			if (p != null) {
				p.apply();
				VoidPresetStore.used(kindId(), p.name());
				dev.mordo.kairo.sound.UiSounds.click();
			}
		}).textSize(12);
		copy = new Button("Copy to Yours", Icon.COPY, Button.Style.GHOST, this::copyToYours).textSize(11.5f);
		rename = new Button("Rename", Icon.PENCIL, Button.Style.SUBTLE, () -> {
			VoidPresetStore.Mine m = selectedMine();
			if (m != null) {
				startRename(m);
			}
		}).textSize(11.5f);
		update = new Button("Update from what I have on", Icon.REFRESH, Button.Style.SUBTLE, () -> {
			VoidPresetStore.Mine m = selectedMine();
			if (m != null) {
				VoidPresetStore.update(m, visuals.get());
				Toasts.show("Updated " + m.name + " from your visuals", Theme.accent());
			}
		}).textSize(11.5f);
		retake = new Button("Retake picture", Icon.CAMERA, Button.Style.SUBTLE, () -> {
			VoidPresetStore.Mine m = selectedMine();
			if (m != null) {
				VoidPresetStore.takePicture(m);
				Toasts.show(Minecraft.getInstance().level == null ? "No world open: it shows the sky instead" : "Picture taken", Theme.accent());
			}
		}).textSize(11.5f);
		share = new Button("Share code", Icon.LINK, Button.Style.SUBTLE, () -> {
			VoidPresetStore.Mine m = selectedMine();
			if (m != null) {
				Minecraft.getInstance().keyboardHandler.setClipboard(VoidPresetStore.code(m.name, m.values));
				Toasts.show("Preset code copied. Others paste it in Visuals → Presets", Theme.accent());
			}
		}).textSize(11.5f);
		delete = new Button("Delete", Icon.TRASH, Button.Style.SUBTLE, this::delete).textSize(11.5f);
		nameField = new TextField("Name", null).maxLength(40).onSubmit(text -> {
			VoidPresetStore.Mine m = selectedMine();
			if (m != null) {
				VoidPresetStore.rename(m, text);
			}
			renaming = false;
		});
	}

	private void startRename(VoidPresetStore.Mine m) {
		renaming = true;
		nameField.setText(m.name);
	}

	// ---- the presets ----

	private List<Preset> presets(Tab t) {
		List<Preset> list = new ArrayList<>();
		switch (t) {
			case LEVELS -> VoidLevels.LEVELS.forEach(q -> list.add(level(q)));
			case MOODS -> VoidPresets.ALL.forEach(p -> list.add(mood(p)));
			case MINE -> VoidPresetStore.mine().forEach(m -> list.add(mine(m)));
		}
		return list;
	}

	private Preset level(VoidSettings.Quality q) {
		return new Preset() {
			public String name() {
				return q.label();
			}

			public String kind() {
				return "Effect level";
			}

			public String line() {
				return switch (q) {
					case LOW -> "The essentials: blades, flashes and totem blasts. Runs on any PC";
					case MEDIUM -> "Adds shockwaves, hit stop and the cosmic night. Most PCs";
					case HIGH -> "Adds the planet, aurora, shooting stars and the sky's answers. Good PCs";
					default -> "Everything at full strength, with death and respawn effects. Strong PCs";
				};
			}

			public String cardLine() {
				return VoidLevels.suits(q);
			}

			public Map<Setting<?>, @Nullable Object> changes() {
				Map<Setting<?>, @Nullable Object> map = new LinkedHashMap<>();
				for (VoidLevels.Entry<?> e : VoidLevels.entries()) {
					map.put(e.setting(), e.result(q));
				}
				return map;
			}

			public boolean inUse() {
				return VoidSettings.INSTANCE.quality.get() == q;
			}

			public void apply() {
				VoidSettings.INSTANCE.chooseQuality(q);
			}

			public void art(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float alpha) {
				Pictures.draw(g, dev.mordo.kairo.gui.pictures.VoidPictures.level(q), x, y, w, h, radius, alpha);
			}
		};
	}

	private Preset mood(VoidPresets.Preset p) {
		return new Preset() {
			public String name() {
				return p.name();
			}

			public String kind() {
				return "Mood";
			}

			public String line() {
				return p.description() + ". Its colour, HUD style and corners are the " + p.name() + " theme in Look";
			}

			public String cardLine() {
				return VoidPresets.moodLine(p);
			}

			public Map<Setting<?>, @Nullable Object> changes() {
				VoidSettings s = VoidSettings.INSTANCE;
				Map<Setting<?>, @Nullable Object> map = new LinkedHashMap<>();
				map.put(s.atmosphere, p.atmosphere());
				map.put(s.crystalStyle, p.crystal());
				map.put(s.master, true);
				return map;
			}

			public boolean inUse() {
				return VoidPresets.moodActive(p);
			}

			public void apply() {
				VoidPresets.applyMood(p);
			}

			public void art(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float alpha) {
				Pictures.draw(g, dev.mordo.kairo.gui.pictures.VoidPictures.mood(p), x, y, w, h, radius, alpha);
			}
		};
	}

	private Preset mine(VoidPresetStore.Mine m) {
		return new Preset() {
			public String name() {
				return m.name;
			}

			public String kind() {
				return "Yours";
			}

			public String line() {
				return "Every Visuals setting as you had it when you saved it. Nothing from Look, mods, the HUD layout or keys";
			}

			public String cardLine() {
				int on = onRows(this);
				return on + (on == 1 ? " visual on" : " visuals on");
			}

			public Map<Setting<?>, @Nullable Object> changes() {
				Map<Setting<?>, @Nullable Object> map = new LinkedHashMap<>();
				for (Setting<?> s : visuals.get()) {
					JsonElement v = m.values.get(VoidPresetStore.key(s));
					if (v != null) {
						try {
							map.put(s, s.fromJson(v));
						} catch (RuntimeException ignored) {
							// Unreadable here: left as you have it.
						}
					}
				}
				return map;
			}

			public boolean inUse() {
				return VoidPresetStore.matches(m.values);
			}

			public void apply() {
				VoidPresetStore.apply(m.values);
			}

			public void art(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float alpha) {
				var texture = m.texture();
				if (texture != null) {
					Shapes.image(g, texture.getTextureView(), x, y, w, h, radius, alpha, false);
					return;
				}
				// Made from the main menu: a still of the live sky, with its atmosphere.
				VoidSettings.Atmosphere atmosphere = VoidSettings.Atmosphere.NONE;
				JsonElement a = m.values.get(VoidPresetStore.key(VoidSettings.INSTANCE.atmosphere));
				if (a != null) {
					try {
						atmosphere = VoidSettings.INSTANCE.atmosphere.fromJson(a);
					} catch (RuntimeException ignored) {
					}
				}
				skies.computeIfAbsent(m, k -> new SkyPreview(true)).draw(g, SkyPreview.Shot.NIGHT.with(atmosphere), x, y, w, h, radius, alpha,
					Pictures.key("atmosphere", atmosphere));
			}
		};
	}

	private int onRows(Preset p) {
		Map<Setting<?>, @Nullable Object> changes = p.changes();
		int n = 0;
		for (Row row : rows.get()) {
			Effect e = effect(row, changes);
			if (e.kind == EffectKind.ON) {
				n++;
			}
		}
		return n;
	}

	private @Nullable Preset selected() {
		List<Preset> list = presets(tab);
		if (list.isEmpty()) {
			return null;
		}
		Integer at = picked.get(tab);
		if (at == null) {
			at = 0;
			for (int i = 0; i < list.size(); i++) {
				if (list.get(i).inUse()) {
					at = i;
					break;
				}
			}
			picked.put(tab, at);
		}
		return list.get(Math.clamp(at, 0, list.size() - 1));
	}

	private VoidPresetStore.@Nullable Mine selectedMine() {
		if (tab != Tab.MINE) {
			return null;
		}
		List<VoidPresetStore.Mine> mine = VoidPresetStore.mine();
		Integer at = picked.get(Tab.MINE);
		return mine.isEmpty() ? null : mine.get(Math.clamp(at == null ? 0 : at, 0, mine.size() - 1));
	}

	private String kindId() {
		return switch (tab) {
			case LEVELS -> "level";
			case MOODS -> "mood";
			case MINE -> "mine";
		};
	}

	/** The Presets row's line: the preset you used last, with "(edited)" once you've changed something since. */
	static String rowLabel() {
		String name = VoidPresetStore.lastName();
		if (name.isEmpty()) {
			VoidSettings.Quality q = VoidSettings.INSTANCE.quality.get();
			return q == VoidSettings.Quality.CUSTOM ? "Custom" : q.label();
		}
		boolean same = switch (VoidPresetStore.lastKind()) {
			case "level" -> VoidSettings.INSTANCE.quality.get().label().equals(name);
			case "mood" -> VoidPresets.ALL.stream().anyMatch(p -> p.name().equals(name) && VoidPresets.moodActive(p));
			default -> VoidPresetStore.mine().stream().anyMatch(m -> m.name.equals(name) && VoidPresetStore.matches(m.values));
		};
		return same ? name : name + " (edited)";
	}

	// ---- buttons ----

	private void newPreset() {
		VoidPresetStore.Mine m = VoidPresetStore.add(VoidPresetStore.nextName(), visuals.get());
		tab = Tab.MINE;
		picked.put(Tab.MINE, VoidPresetStore.mine().indexOf(m));
		renaming = true;
		nameField.setText(m.name);
		Toasts.show("Saved " + m.name + ". Type a name and press Enter", Theme.accent());
	}

	private void copyToYours() {
		Preset p = selected();
		if (p == null) {
			return;
		}
		// What you'd have with it on: your settings with its changes.
		Map<String, JsonElement> values = VoidPresetStore.capture(visuals.get());
		p.changes().forEach((s, v) -> {
			if (v != null) {
				values.put(VoidPresetStore.key(s), json(s, v));
			}
		});
		String name = VoidPresetStore.mine().stream().anyMatch(m -> m.name.equalsIgnoreCase(p.name())) ? VoidPresetStore.nextName() : p.name();
		VoidPresetStore.Mine m = VoidPresetStore.add(name, values);
		Toasts.show("Copied to Yours as " + m.name, Theme.accent());
	}

	@SuppressWarnings("unchecked")
	private static <T> JsonElement json(Setting<T> s, Object v) {
		return s.toJson((T) v);
	}

	private void delete() {
		VoidPresetStore.Mine m = selectedMine();
		if (m == null) {
			return;
		}
		long now = System.currentTimeMillis();
		if (now > deleteArmedUntil) {
			deleteArmedUntil = now + 3000;
			return;
		}
		deleteArmedUntil = 0;
		SkyPreview sky = skies.remove(m);
		if (sky != null) {
			sky.free();
		}
		VoidPresetStore.delete(m);
		picked.put(Tab.MINE, 0);
		Toasts.show("Deleted " + m.name, Theme.accent());
	}

	private void paste() {
		String text = Minecraft.getInstance().keyboardHandler.getClipboard();
		switch (VoidPresetStore.parse(text, visuals.get())) {
			case VoidPresetStore.Code code -> {
				VoidPresetStore.Mine m = VoidPresetStore.add(code.name(), code.values());
				tab = Tab.MINE;
				picked.put(Tab.MINE, VoidPresetStore.mine().indexOf(m));
				Toasts.show("Added " + m.name + " to Yours", Theme.accent());
			}
			case VoidPresetStore.LookCode look -> Toasts.show("That's a look code. Paste it in Look → Share look", 0xFFFF7A7A);
			case VoidPresetStore.NotACode none -> Toasts.show("No preset code on the clipboard. Copy one first", 0xFFFF7A7A);
		}
	}

	// ---- what a preset does to a row ----

	private enum EffectKind {
		ON, OFF, LEAVES
	}

	private record Effect(EffectKind kind, String text) {
	}

	private static boolean offLike(@Nullable Object v) {
		if (v instanceof Boolean b) {
			return !b;
		}
		if (v instanceof Double d) {
			return d < 0.001;
		}
		if (v instanceof Enum<?> e) {
			return e.name().equals("NONE") || e.name().equals("VANILLA") || e.name().equals("OFF");
		}
		return false;
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static String label(Setting<?> s, Object v) {
		if (v instanceof Boolean b) {
			return b ? "On" : "Off";
		}
		if (s instanceof dev.mordo.kairo.core.settings.ColorSetting && v instanceof Integer c) {
			return dev.mordo.kairo.core.settings.ColorSetting.toHex(c, false);
		}
		if (s instanceof SliderSetting slider && v instanceof Double d) {
			return slider.format(d);
		}
		if (v instanceof EnumSetting.Labeled labeled) {
			return labeled.label();
		}
		return String.valueOf(v);
	}

	private Effect effect(Row row, Map<Setting<?>, @Nullable Object> changes) {
		List<String> parts = new ArrayList<>();
		boolean any = false;
		boolean allOff = true;
		for (Setting<?> s : row.settings()) {
			if (!changes.containsKey(s) || changes.get(s) == null) {
				continue;
			}
			Object v = changes.get(s);
			any = true;
			allOff &= offLike(v);
			if (parts.size() < 2) {
				String name = s.name().equals(row.name()) || row.settings().size() == 1 ? "" : s.name() + " ";
				parts.add(name + label(s, v));
			} else if (parts.size() == 2) {
				parts.add("…");
			}
		}
		if (!any) {
			return new Effect(EffectKind.LEAVES, "As you have it");
		}
		return new Effect(allOff ? EffectKind.OFF : EffectKind.ON, String.join(", ", parts));
	}

	// ---- drawing ----

	void render(GuiGraphicsExtractor g, float x, float top, float w, float bottom, float mx, float my, float fade, boolean live, Placer put) {
		// Tabs on the left; New preset and Paste a code on the right.
		tabs.bounds(x, top, Math.min(360, w * 0.5f), 32);
		put.put(tabs, g, mx, my, fade, live);
		float right = x + w;
		float pw = paste.preferredWidth();
		paste.bounds(right - pw, top, pw, 32);
		put.put(paste, g, mx, my, fade, live);
		if (tab == Tab.MINE) {
			float nw = newPreset.preferredWidth();
			newPreset.bounds(right - pw - 8 - nw, top, nw, 32);
			put.put(newPreset, g, mx, my, fade, live);
		}
		float bodyTop = top + 48;
		gridX = x;
		gridW = Math.round(w * 0.5f);
		gridTop = bodyTop;
		gridBottom = bottom;
		detailX = x + gridW + 26;
		detailW = right - detailX;
		detailTop = bodyTop;
		detailBottom = bottom;
		Shapes.rect(g, detailX - 13, bodyTop, 1, bottom - bodyTop, 0, Colors.argb(0.07f * fade, 0xFFFFFF));
		renderCards(g, mx, my, fade, live, put);
		Preset p = selected();
		if (p != null) {
			renderDetail(g, p, mx, my, fade, live, put);
		} else {
			Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, "No presets of yours yet", detailX, detailTop + 14, 15, Theme.text(1, fade));
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, "New preset saves every Visuals setting as you have it now.", detailX, detailTop + 38, 11.5f,
				Theme.text(0.6f, fade));
		}
	}

	private void renderCards(GuiGraphicsExtractor g, float mx, float my, float fade, boolean live, Placer put) {
		List<Preset> list = presets(tab);
		while (cards.size() < list.size()) {
			cards.add(new Card(cards.size()));
		}
		int columns = 2;
		float gap = 12;
		float cw = (gridW - gap) / columns;
		float ch = Math.round((cw - 10) * 9 / 16f) + 58;
		int rowsN = (list.size() + columns - 1) / columns;
		cardScroll.setSizes(rowsN * (ch + gap), gridBottom - gridTop);
		Preset current = selected();
		g.enableScissor((int) Math.floor(gridX - 4), (int) Math.floor(gridTop - 4), (int) Math.ceil(gridX + gridW + 4), (int) Math.ceil(gridBottom));
		try {
			for (int i = 0; i < list.size(); i++) {
				Card card = cards.get(i);
				card.preset = list.get(i);
				card.selected = current != null && current.name().equals(list.get(i).name());
				float cx = gridX + (i % columns) * (cw + gap);
				float cy = gridTop + (i / columns) * (ch + gap) - cardScroll.value();
				card.bounds(cx, cy, cw, ch);
				if (cy + ch > gridTop && cy < gridBottom) {
					put.put(card, g, mx, my, fade, live && my >= gridTop && my <= gridBottom);
				}
			}
		} finally {
			g.disableScissor();
		}
		cardScroll.drawBar(g, gridX + gridW + 6, gridTop, fade);
	}

	private void renderDetail(GuiGraphicsExtractor g, Preset p, float mx, float my, float fade, boolean live, Placer put) {
		float x = detailX;
		float y = detailTop;
		float w = detailW;
		Fonts.draw(g, Typeface.MONO_BOLD, p.kind().toUpperCase(java.util.Locale.ROOT), x, y + 6, 8.5f, Theme.text(0.45f, fade), Fonts.Align.LEFT, 2f, false);
		if (renaming && tab == Tab.MINE) {
			nameField.bounds(x, y + 16, Math.min(320, w), 32);
			put.put(nameField, g, mx, my, fade, live);
		} else {
			Fonts.draw(g, Typeface.OUTFIT_BOLD, Fonts.ellipsize(Typeface.OUTFIT_BOLD, p.name(), 20, w - 90), x, y + 32, 20, Theme.text(1, fade));
			if (p.inUse()) {
				pill(g, x + Math.min(w - 90, Fonts.width(Typeface.OUTFIT_BOLD, p.name(), 20)) + 12, y + 24, fade);
			}
		}
		y += 56;
		y = wrap(g, p.line(), x, y, w, 11.5f, Theme.text(0.62f, fade)) + 10;
		// Buttons.
		float bx = x;
		bx = place(use, bx, y, g, mx, my, fade, live, put);
		bx = place(tryIt, bx, y, g, mx, my, fade, live, put);
		tryIt.preset = p;
		if (tab != Tab.MINE) {
			place(copy, bx, y, g, mx, my, fade, live, put);
			y += 42;
		} else {
			y += 40;
			bx = x;
			delete.setLabel(System.currentTimeMillis() < deleteArmedUntil ? "Click again to delete" : "Delete");
			for (Button b : List.of(rename, update, retake, share, delete)) {
				if (bx + b.preferredWidth() > x + w) {
					bx = x;
					y += 36;
				}
				bx = place(b, bx, y, g, mx, my, fade, live, put);
			}
			y += 42;
		}
		// Every Visuals row, in its group, with what the preset does to it.
		Map<Setting<?>, @Nullable Object> changes = p.changes();
		float listTop = y;
		float lineH = 26;
		List<Row> all = tab == Tab.MINE ? rows.get() : withLoose(rows.get(), changes);
		float content = 0;
		String group = "";
		for (Row row : all) {
			if (!row.group().equals(group)) {
				group = row.group();
				content += 24;
			}
			content += lineH;
		}
		detailScroll.setSizes(content, detailBottom - listTop);
		g.enableScissor((int) Math.floor(x - 4), (int) Math.floor(listTop), (int) Math.ceil(x + w + 4), (int) Math.ceil(detailBottom));
		try {
			float ry = listTop - detailScroll.value();
			group = "";
			int accent = Theme.accent() | 0xFF000000;
			for (Row row : all) {
				if (!row.group().equals(group)) {
					group = row.group();
					Fonts.draw(g, Typeface.MONO_BOLD, group.toUpperCase(java.util.Locale.ROOT), x, ry + 14, 8.5f, Theme.text(0.4f, fade), Fonts.Align.LEFT,
						2f, false);
					ry += 24;
				}
				Effect e = effect(row, changes);
				float alpha = e.kind == EffectKind.LEAVES ? 0.38f : 1;
				int nameColor = Theme.text(alpha, fade);
				Fonts.draw(g, Typeface.OUTFIT_MEDIUM, row.name(), x, ry + lineH / 2, 12, nameColor);
				float nw = Fonts.width(Typeface.OUTFIT_MEDIUM, row.name(), 12);
				if (e.kind == EffectKind.OFF) {
					Shapes.rect(g, x, ry + lineH / 2, nw, 1.2f, 0, Theme.text(0.7f, fade));
				}
				int valueColor = switch (e.kind) {
					case ON -> Colors.multiplyAlpha(accent, fade);
					case OFF -> Theme.text(0.5f, fade);
					case LEAVES -> Theme.text(0.3f, fade);
				};
				String text = Fonts.ellipsize(Typeface.OUTFIT_REGULAR, e.text, 11.5f, w - nw - 40);
				float tw = Fonts.width(Typeface.OUTFIT_REGULAR, text, 11.5f);
				Fonts.draw(g, Typeface.OUTFIT_REGULAR, text, x + w - tw, ry + lineH / 2, 11.5f, valueColor);
				if (e.kind == EffectKind.OFF) {
					Shapes.rect(g, x + w - tw, ry + lineH / 2, tw, 1.2f, 0, Theme.text(0.5f, fade));
				}
				ry += lineH;
			}
		} finally {
			g.disableScissor();
		}
		detailScroll.drawBar(g, x + w + 8, listTop, fade);
	}

	/** The rows, then a line for each setting the preset changes that no row shows ("More"). */
	private static List<Row> withLoose(List<Row> rows, Map<Setting<?>, @Nullable Object> changes) {
		java.util.Set<Setting<?>> shown = new java.util.HashSet<>();
		rows.forEach(r -> shown.addAll(r.settings()));
		List<Row> all = new ArrayList<>(rows);
		for (Map.Entry<Setting<?>, @Nullable Object> e : changes.entrySet()) {
			Setting<?> s = e.getKey();
			if (e.getValue() == null || shown.contains(s) || s.id().equals("master") || s.id().equals("quality")) {
				continue;
			}
			// A row's own switch (Shield flare, Mace slam) goes on that row; the rest under More.
			int at = -1;
			for (int i = 0; i < all.size(); i++) {
				if (all.get(i).name().equalsIgnoreCase(s.name())) {
					at = i;
					break;
				}
			}
			if (at >= 0) {
				Row r = all.get(at);
				List<Setting<?>> with = new ArrayList<>(r.settings());
				with.addFirst(s);
				all.set(at, new Row(r.name(), r.group(), with));
			} else {
				all.add(new Row(s.name(), "More", List.of(s)));
			}
		}
		return all;
	}

	private float place(Widget b, float bx, float y, GuiGraphicsExtractor g, float mx, float my, float fade, boolean live, Placer put) {
		float bw = b.preferredWidth();
		b.bounds(bx, y, bw, 32);
		put.put(b, g, mx, my, fade, live);
		return bx + bw + 8;
	}

	private static float wrap(GuiGraphicsExtractor g, String text, float x, float y, float w, float size, int color) {
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			String next = line.isEmpty() ? word : line + " " + word;
			if (Fonts.width(Typeface.OUTFIT_REGULAR, next, size) > w && !line.isEmpty()) {
				Fonts.draw(g, Typeface.OUTFIT_REGULAR, line.toString(), x, y + size / 2, size, color);
				y += size + 5;
				line = new StringBuilder(word);
			} else {
				line = new StringBuilder(next);
			}
		}
		if (!line.isEmpty()) {
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, line.toString(), x, y + size / 2, size, color);
			y += size + 5;
		}
		return y;
	}

	private static void pill(GuiGraphicsExtractor g, float x, float y, float fade) {
		String text = "IN USE";
		float pw = Fonts.width(Typeface.MONO_BOLD, text, 8.5f) + 20;
		int accent = Theme.accent() | 0xFF000000;
		Shapes.rect(g, x, y, pw, 17, 8.5f, Colors.multiplyAlpha(accent, fade));
		Fonts.draw(g, Typeface.MONO_BOLD, text, x + pw / 2, y + 8.5f, 8.5f, Colors.multiplyAlpha(Theme.inkOn(accent), fade), Fonts.Align.CENTER, 2f, false);
	}

	boolean mouseScrolled(float mx, float my, float amount) {
		if (mx >= gridX && mx <= gridX + gridW && my >= gridTop && my <= gridBottom) {
			cardScroll.scroll(amount);
			return true;
		}
		if (mx >= detailX && mx <= detailX + detailW && my >= detailTop && my <= detailBottom) {
			detailScroll.scroll(amount);
			return true;
		}
		return false;
	}

	/** Lets go of the sky stills of your presets. */
	void free() {
		skies.values().forEach(SkyPreview::free);
	}

	// ---- widgets ----

	/** A preset's card: its picture, name and one line (levels: a 1 to 4 meter too). */
	private final class Card extends Widget {
		private final int index;
		private @Nullable Preset preset;
		private boolean selected;
		private final Animation pick = new Animation(0);

		Card(int index) {
			this.index = index;
		}

		@Override
		protected void draw(GuiGraphicsExtractor g, float mx, float my, float fade) {
			if (preset == null) {
				return;
			}
			pick.animateTo(selected ? 1 : 0, 200);
			float p = pick.value();
			float hv = hover.value();
			int accent = Theme.accent() | 0xFF000000;
			int fill = Colors.lerp(Colors.lerp(Theme.SURFACE, Theme.SURFACE_HOVER, hv), Colors.withAlpha(accent, 0.12f), p);
			int stroke = Colors.lerp(Colors.lerp(Theme.BORDER, Theme.BORDER_HOVER, hv), Colors.withAlpha(accent, 0.85f), p);
			Shapes.surface(g, x, y, w, h, 14, fill, stroke, 1 + 0.75f * p, fade);
			float aw = w - 10;
			float ah = Math.round(aw * 9 / 16f);
			preset.art(g, x + 5, y + 5, aw, ah, 10, fade);
			Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, Fonts.ellipsize(Typeface.OUTFIT_SEMIBOLD, preset.name(), 13, w - 90), x + 12, y + ah + 22, 13,
				Theme.text(1, fade));
			Fonts.draw(g, Typeface.OUTFIT_REGULAR, Fonts.ellipsize(Typeface.OUTFIT_REGULAR, preset.cardLine(), 11, w - 70), x + 12, y + ah + 41, 11,
				Theme.text(0.55f, fade));
			if (tab == Tab.LEVELS) {
				// The meter: how heavy the level is, 1 to 4.
				int filled = index + 1;
				for (int i = 0; i < 4; i++) {
					float bx = x + w - 14 - (4 - i) * 9;
					float bh = 6 + i * 3;
					int c = i < filled ? Colors.multiplyAlpha(accent, fade) : Colors.argb(0.14f * fade, 0xFFFFFF);
					Shapes.rect(g, bx, y + ah + 46 - bh, 6, bh, 2, c);
				}
			}
			if (preset.inUse()) {
				pill(g, x + w - 70, y + ah + 14, fade);
			}
		}

		@Override
		public boolean mouseClicked(float mx, float my, int button) {
			if (button != InputConstants.MOUSE_BUTTON_LEFT || !contains(mx, my)) {
				return false;
			}
			dev.mordo.kairo.sound.UiSounds.click();
			picked.put(tab, index);
			renaming = false;
			deleteArmedUntil = 0;
			detailScroll.reset();
			return true;
		}
	}

	/**
	 * Hold to try: the menu fades out and your world shows the preset while you hold it; on letting go everything is
	 * put back exactly. Nothing is saved: your values wait in a file too, so a game closed while holding puts them back.
	 */
	private final class TryButton extends Widget {
		private static final String LABEL = "Hold to try";
		private @Nullable Preset preset;
		private @Nullable Map<String, JsonElement> yours;

		TryButton() {
			this.h = 32;
		}

		@Override
		public boolean actsOnPress() {
			return true;
		}

		@Override
		public float preferredWidth() {
			return Fonts.width(Typeface.OUTFIT_SEMIBOLD, LABEL, 12) + 52;
		}

		@Override
		protected void draw(GuiGraphicsExtractor g, float mx, float my, float fade) {
			boolean down = yours != null;
			if (down) {
				if (!Minecraft.getInstance().mouseHandler.isLeftPressed() && !Peek.testHold) {
					end();
				} else {
					Peek.buttonDrawn();
				}
			}
			float hv = Math.max(hover.value(), down ? 1 : 0);
			int fill = Colors.lerp(Theme.SURFACE, Colors.withAlpha(Theme.accent(), 0.35f), hv);
			int stroke = Colors.lerp(Theme.BORDER, Colors.withAlpha(Theme.accent(), 0.7f), hv);
			Shapes.surface(g, x, y, w, h, h / 2, fill, stroke, 1, fade);
			int color = Colors.multiplyAlpha(Theme.text(1f), fade);
			IconRenderer.draw(g, Icon.EYE, x + 20, y + h / 2, 15, color, 2f);
			Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, LABEL, x + 34, y + h / 2, 12, color);
		}

		@Override
		public boolean mouseClicked(float mx, float my, int button) {
			if (button != InputConstants.MOUSE_BUTTON_LEFT || preset == null || yours != null) {
				return false;
			}
			yours = VoidPresetStore.capture(visuals.get());
			VoidPresetStore.beginTrying(yours);
			preset.apply();
			Peek.hold(true);
			return true;
		}

		@Override
		public boolean mouseReleased(float mx, float my, int button) {
			if (yours == null) {
				return false;
			}
			end();
			return true;
		}

		private void end() {
			Map<String, JsonElement> back = yours;
			yours = null;
			Peek.hold(false);
			if (back != null) {
				VoidPresetStore.endTrying(back);
			}
		}
	}

	/**
	 * Keys: the arrows move between cards, Tab (Shift+Tab back) switches between Effect levels, Moods and Yours,
	 * Enter uses the picked preset. The narrator says each one.
	 */
	boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if (renaming) {
			return false;
		}
		List<Preset> list = presets(tab);
		if (event.isCycleFocus()) {
			tab = Tab.values()[Math.floorMod(tab.ordinal() + (event.hasShiftDown() ? -1 : 1), Tab.values().length)];
			cardScroll.reset();
			detailScroll.reset();
			deleteArmedUntil = 0;
			dev.mordo.kairo.sound.UiSounds.hover();
			Preset p = selected();
			say(tab.label + " tab" + (p == null ? ", no presets yet" : ", " + spoken(p)));
			return true;
		}
		if (list.isEmpty()) {
			return false;
		}
		int at = Math.clamp(picked.getOrDefault(tab, 0), 0, list.size() - 1);
		int to = at;
		switch (event.key()) {
			case InputConstants.KEY_LEFT -> to = at - 1;
			case InputConstants.KEY_RIGHT -> to = at + 1;
			case InputConstants.KEY_UP -> to = at - 2;
			case InputConstants.KEY_DOWN -> to = at + 2;
			default -> {
				if (event.isConfirmation()) {
					Preset p = list.get(at);
					p.apply();
					VoidPresetStore.used(kindId(), p.name());
					dev.mordo.kairo.sound.UiSounds.click();
					say("Using " + p.name());
					return true;
				}
				return false;
			}
		}
		to = Math.clamp(to, 0, list.size() - 1);
		if (to != at) {
			picked.put(tab, to);
			deleteArmedUntil = 0;
			detailScroll.reset();
			dev.mordo.kairo.sound.UiSounds.hover();
			// Keep the card in view.
			if (!cards.isEmpty()) {
				Card c = cards.get(Math.min(to, cards.size() - 1));
				float rowH = c.h + 12;
				float top = (to / 2) * rowH;
				float view = gridBottom - gridTop;
				if (top < cardScroll.value()) {
					cardScroll.jumpTo(top);
				} else if (top + rowH > cardScroll.value() + view) {
					cardScroll.jumpTo(top + rowH - view);
				}
			}
		}
		say(spoken(list.get(to)));
		return true;
	}

	/** "Night out, mood, in use: Starfall, aurora..." for the narrator. */
	private String spoken(Preset p) {
		return p.name() + ", " + p.kind().toLowerCase(java.util.Locale.ROOT) + (p.inUse() ? ", in use" : "") + ". " + p.line()
			+ ". Enter uses it.";
	}

	private static void say(String text) {
		var narrator = net.minecraft.client.Minecraft.getInstance().getNarrator();
		if (narrator.isActive()) {
			narrator.saySystemNow(net.minecraft.network.chat.Component.literal(text));
		}
	}

	/** For the tours: "MOODS:1", the tab and the picked card. */
	String testState() {
		return tab.name() + ":" + picked.getOrDefault(tab, 0);
	}

	/** For the tours: which tab and card. */
	void show(int tabIndex, int card) {
		tab = Tab.values()[tabIndex];
		picked.put(tab, card);
	}

	/** For the tours: starts and ends Hold to try without the mouse. */
	void testTry(boolean on) {
		if (on) {
			tryIt.preset = selected();
			if (tryIt.preset != null && tryIt.yours == null) {
				tryIt.yours = VoidPresetStore.capture(visuals.get());
				VoidPresetStore.beginTrying(tryIt.yours);
				tryIt.preset.apply();
				Peek.testHold = true;
			}
		} else if (tryIt.yours != null) {
			Map<String, JsonElement> back = tryIt.yours;
			tryIt.yours = null;
			Peek.testHold = false;
			VoidPresetStore.endTrying(back);
		}
	}

	/** For the tours: a new preset of what you have now. */
	void testNewPreset() {
		newPreset();
		renaming = false;
	}
}
