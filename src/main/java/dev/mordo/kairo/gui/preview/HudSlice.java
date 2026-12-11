package dev.mordo.kairo.gui.preview;

import dev.mordo.kairo.gui.Previewable;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A piece of your real HUD, zoomed: Minecraft draws its whole HUD as in game, clipped to one corner of the screen
 * (the hotbar, the hunger bar...). So what you see is exactly what the mod draws. Needs a world to show your stats.
 */
public class HudSlice implements Previewable {
	private final float anchorX;
	private final float anchorY;
	private final float offsetX;
	private final float offsetY;
	private final float width;
	private final float height;
	private final float zoom;

	/**
	 * The slice: its top-left corner at (anchorX × screen width + offsetX, anchorY × screen height + offsetY), in GUI
	 * pixels, {@code width} by {@code height}; shown at most {@code zoom} times its size.
	 */
	public HudSlice(float anchorX, float anchorY, float offsetX, float offsetY, float width, float height, float zoom) {
		this.anchorX = anchorX;
		this.anchorY = anchorY;
		this.offsetX = offsetX;
		this.offsetY = offsetY;
		this.width = width;
		this.height = height;
		this.zoom = zoom;
	}

	@Override
	public String previewLabel() {
		return "PREVIEW · YOUR HUD";
	}

	/** Draws what this slice shows, in GUI pixels (the screen's own coordinates). */
	protected void drawSlice(GuiGraphicsExtractor g, Minecraft mc) {
		mc.gui.hud.extractRenderState(g, mc.getDeltaTracker());
	}

	@Override
	public void drawPreview(GuiGraphicsExtractor g, float cx, float cy, float maxW, float maxH, float unit) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			Fonts.drawCentered(g, Typeface.OUTFIT_MEDIUM, "Join a world to see it on your own HUD", cx, cy - 4, 11, Theme.text(0.45f, 1));
			return;
		}
		float x0 = anchorX * g.guiWidth() + offsetX;
		float y0 = anchorY * g.guiHeight() + offsetY;
		// No size: the whole screen.
		float width = this.width > 0 ? this.width : g.guiWidth();
		float height = this.height > 0 ? this.height : g.guiHeight();
		// Reference units per GUI pixel, fitted to the box.
		float fit = Math.min(zoom / unit, Math.min(maxW / width, maxH / height));
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().scale(fit, fit);
		g.pose().translate(-(x0 + width / 2), -(y0 + height / 2));
		g.enableScissor(Math.round(x0), Math.round(y0), Math.round(x0 + width), Math.round(y0 + height));
		try {
			drawSlice(g, mc);
		} finally {
			g.disableScissor();
			g.pose().popMatrix();
		}
	}
}
