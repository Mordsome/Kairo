package dev.mordo.kairo.gui.preview;

import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The one preview frame, used everywhere (mod settings, Kairo's Visuals sections, Kairo Void's Visuals detail): the
 * same rounded frame and dark backdrop, the same strip height, the stage inside with drag to turn.
 */
public final class PreviewBox {
	public static final float RADIUS = 12;
	/** The stage's inset inside the frame. */
	public static final float INSET = 3;
	private final PreviewStage stage = new PreviewStage();

	/** How tall a preview strip is at this width (Kairo Void's detail is 16:9 instead). */
	public static float stripHeight(float w) {
		return Math.min(210, Math.round(w * 9 / 21f));
	}

	/** The frame and backdrop, for 3D and 2D previews alike. */
	public static void frame(GuiGraphicsExtractor g, float x, float y, float w, float h, float fade) {
		Shapes.rect(g, x, y, w, h, RADIUS, Colors.multiplyAlpha(PreviewRenderer.BACKDROP, fade), Colors.multiplyAlpha(Theme.BORDER, fade), 1);
	}

	public void render(GuiGraphicsExtractor g, PreviewScene scene, float x, float y, float w, float h, float unit, float fade) {
		frame(g, x, y, w, h, fade);
		stage.render(g, scene, x + INSET, y + INSET, w - INSET * 2, h - INSET * 2, unit, fade);
	}

	public boolean mouseClicked(float mx, float my) {
		return stage.mouseClicked(mx, my);
	}

	public void mouseDragged(float mx, float my) {
		stage.mouseDragged(mx, my);
	}

	public void mouseReleased() {
		stage.mouseReleased();
	}
}
