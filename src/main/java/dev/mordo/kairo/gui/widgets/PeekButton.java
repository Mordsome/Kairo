package dev.mordo.kairo.gui.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.gui.preview.Peek;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import dev.mordo.kairo.gui.Icon;
import dev.mordo.kairo.gui.IconRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Hold to see the effect on the world: the menu fades out until you let go. */
public final class PeekButton extends Widget {
	public static final String LABEL = "Hold to peek";
	private boolean down;

	public PeekButton() {
		this.h = 30;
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
		if (down) {
			Peek.buttonDrawn();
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
		if (button != InputConstants.MOUSE_BUTTON_LEFT) {
			return false;
		}
		down = true;
		Peek.hold(true);
		return true;
	}

	@Override
	public boolean mouseReleased(float mx, float my, int button) {
		boolean was = down;
		down = false;
		Peek.hold(false);
		return was;
	}
}
