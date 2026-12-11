package dev.mordo.kairo.gui.preview;

import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A framed 3D preview for a settings page: the box, its backdrop and the stage, with drag to turn. */
public final class PreviewBox {
	private final PreviewStage stage = new PreviewStage();

	public void render(GuiGraphicsExtractor g, PreviewScene scene, float x, float y, float w, float h, float unit, float fade) {
		Shapes.rect(g, x, y, w, h, 14, Colors.multiplyAlpha(PreviewRenderer.BACKDROP, fade), Colors.multiplyAlpha(Theme.BORDER, fade), 1);
		stage.render(g, scene, x + 3, y + 3, w - 6, h - 6, unit, fade);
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
