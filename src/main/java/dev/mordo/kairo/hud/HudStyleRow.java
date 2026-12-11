package dev.mordo.kairo.hud;

import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.IconRenderer;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.widgets.Button;
import dev.mordo.kairo.gui.widgets.SettingsList;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import org.jspecify.annotations.Nullable;

/**
 * On a HUD mod's page while the HUD style is shared: "Style: shared" with Edit shared style and Give this mod its own
 * style; or, once it has its own, a banner saying only this mod changes, with Use the shared style again.
 */
public final class HudStyleRow {
	private HudStyleRow() {
	}

	/** The row above {@code inner} (the mod's own section, if it has one). */
	public static SettingsList.Section wrap(HudElement element, SettingsList.@Nullable Section inner, Runnable editShared) {
		Button edit = new Button("Edit shared style", Icon.BRUSH, Button.Style.SUBTLE, editShared).textSize(11.5f);
		Button own = new Button("Give this mod its own style", null, Button.Style.GHOST, element::takeOwnStyle).textSize(11.5f);
		Button back = new Button("Use the shared style again", Icon.UNDO, Button.Style.SUBTLE, () -> element.ownStyle.set(false)).textSize(11.5f);
		return (g, x, y, w, mx, my, fade, put) -> {
			float used = 0;
			if (SharedHudStyle.on()) {
				int accent = Theme.accent() | 0xFF000000;
				if (element.shares()) {
					Shapes.rect(g, x, y, w, 52, 12, Colors.argb(0.05f * fade, 0xFFFFFF), Colors.argb(0.1f * fade, 0xFFFFFF), 1);
					IconRenderer.draw(g, Icon.BRUSH, x + 22, y + 26, 15, Colors.multiplyAlpha(accent, fade), 1.8f);
					Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, "Style: shared", x + 42, y + 26, 13.5f, Theme.text(1, fade));
					float ow = own.preferredWidth() + 20;
					float ew = edit.preferredWidth() + 24;
					own.bounds(x + w - 10 - ow, y + 9, ow, 34);
					edit.bounds(x + w - 18 - ow - ew, y + 9, ew, 34);
					put.accept(edit);
					put.accept(own);
				} else {
					Shapes.rect(g, x, y, w, 52, 12, Colors.multiplyAlpha(Colors.withAlpha(accent, 0.12f), fade),
						Colors.multiplyAlpha(Colors.withAlpha(accent, 0.45f), fade), 1);
					IconRenderer.draw(g, Icon.INFO, x + 22, y + 26, 14, Colors.multiplyAlpha(accent, fade), 2f);
					float bw = back.preferredWidth() + 24;
					String text = "You're changing only " + element.name() + ". The other HUD mods keep the shared style.";
					text = Fonts.ellipsize(Typeface.OUTFIT_MEDIUM, text, 12, w - bw - 64);
					Fonts.draw(g, Typeface.OUTFIT_MEDIUM, text, x + 40, y + 26, 12, Theme.text(0.9f, fade));
					back.bounds(x + w - 10 - bw, y + 9, bw, 34);
					put.accept(back);
				}
				used = 52 + 14;
			}
			if (inner != null) {
				used += inner.render(g, x, y + used, w, mx, my, fade, put);
			}
			return used;
		};
	}
}
