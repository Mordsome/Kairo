package dev.mordo.kairo.gui;

import dev.mordo.kairo.core.ClientInfo;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Easing;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.Nullable;

/**
 * Small animated notification pill at the top of the screen ("PvP mode ON").
 * Drawn by the HUD in-game, and by our own screens on top of their content.
 */
public final class Toasts {
	private static final float IN_MS = 280;
	private static final float HOLD_MS = 1400;
	private static final float OUT_MS = 320;

	private record Toast(String text, int dotColor, long startNanos, float holdMs, @Nullable String action, @Nullable Runnable onAction) {
	}

	private static @Nullable Toast current;
	/** Where the toast's button was last drawn (reference units), for clicks. */
	private static float actionX;
	private static float actionY;
	private static float actionW;
	private static float actionH;

	private Toasts() {
	}

	public static void register() {
		HudElementRegistry.addLast(ClientInfo.id("toasts"), (g, delta) -> {
			if (!(Minecraft.getInstance().gui.screen() instanceof KairoScreen)) {
				draw(g);
			}
		});
	}

	public static void pvpMode(boolean on) {
		ClientSettings s = ClientSettings.INSTANCE;
		show(on ? "PvP mode ON" : "PvP mode OFF", on ? s.pvpAccent.argb() : s.accent.argb());
	}

	public static void show(String text, int dotColor) {
		show(text, dotColor, HOLD_MS);
	}

	/** A toast that stays up for {@code holdMs} (for news worth reading, like an update). */
	public static void show(String text, int dotColor, float holdMs) {
		current = new Toast(text, dotColor, System.nanoTime(), holdMs, null, null);
	}

	/** A toast with a button ({@code Undo}) that runs {@code onAction} when clicked while it's up. */
	public static void show(String text, int dotColor, float holdMs, String action, Runnable onAction) {
		current = new Toast(text, dotColor, System.nanoTime(), holdMs, action, onAction);
		actionW = 0;
	}

	/** A click at GUI pixels (x, y): true if it hit the toast's button (which then ran). */
	public static boolean click(double guiX, double guiY, int guiWidth, int guiHeight) {
		Toast toast = current;
		if (toast == null || toast.onAction() == null || actionW <= 0) {
			return false;
		}
		float unit = RefSpace.unit(guiWidth, guiHeight);
		float x = (float) guiX / unit;
		float y = (float) guiY / unit;
		if (x < actionX || x > actionX + actionW || y < actionY || y > actionY + actionH) {
			return false;
		}
		current = null;
		actionW = 0;
		dev.mordo.kairo.sound.UiSounds.click();
		toast.onAction().run();
		return true;
	}

	public static void draw(GuiGraphicsExtractor g) {
		Toast toast = current;
		if (toast == null) {
			return;
		}
		float speed = Animation.speed();
		float elapsed = (System.nanoTime() - toast.startNanos()) / 1_000_000f * speed;
		float hold = toast.holdMs();
		if (elapsed > IN_MS + hold + OUT_MS) {
			current = null;
			return;
		}
		float in = Easing.UI.apply(Math.clamp(elapsed / IN_MS, 0f, 1f));
		float out = Easing.IN_CUBIC.apply(Math.clamp((elapsed - IN_MS - hold) / OUT_MS, 0f, 1f));
		float alpha = in * (1 - out);
		float slide = Animation.motion((1 - in) * -14 + out * -8, 0);

		RefSpace.push(g);
		try {
			float viewWidth = g.guiWidth() / RefSpace.unit(g.guiWidth(), g.guiHeight());
			float textSize = 12;
			float textWidth = Fonts.width(Typeface.OUTFIT_SEMIBOLD, toast.text(), textSize);
			float buttonW = toast.action() == null ? 0 : Fonts.width(Typeface.OUTFIT_SEMIBOLD, toast.action(), 11.5f) + 22;
			float w = textWidth + 46 + (buttonW > 0 ? buttonW + 10 : 0);
			float h = 32;
			float x = (viewWidth - w) / 2;
			float y = 28 + slide;
			Shapes.shadow(g, x, y + 4, w, h, h / 2, 12, Colors.argb(0.35f * alpha, 0));
			Shapes.surface(g, x, y, w, h, h / 2, Colors.argb(0.78f, Theme.tintBackground(0xFF0C1018)), 0x2EFFFFFF, 1.25f, alpha);
			float dotX = x + 18;
			float cy = y + h / 2;
			Shapes.shadow(g, dotX - 4, cy - 4, 8, 8, 4, 5, Colors.multiplyAlpha(toast.dotColor(), 0.6f * alpha));
			Shapes.circle(g, dotX, cy, 3.5f, Colors.multiplyAlpha(toast.dotColor(), alpha));
			Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, toast.text(), dotX + 12, cy, textSize, Theme.text(alpha));
			if (toast.action() != null) {
				float bx = x + w - buttonW - 6;
				float by = y + 5;
				int accent = Theme.accent();
				Shapes.rect(g, bx, by, buttonW, h - 10, (h - 10) / 2, Colors.withAlpha(accent, 0.9f * alpha));
				Fonts.draw(g, Typeface.OUTFIT_SEMIBOLD, toast.action(), bx + buttonW / 2, cy, 11.5f, Colors.multiplyAlpha(Theme.inkOn(accent), alpha),
					Fonts.Align.CENTER, 0, false);
				actionX = bx;
				actionY = by;
				actionW = alpha > 0.5f ? buttonW : 0;
				actionH = h - 10;
			}
		} finally {
			RefSpace.pop(g);
		}
	}
}
