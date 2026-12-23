package dev.mordo.kairo.gui.preview;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.mixin.GuiGraphicsExtractorAccessor;
import dev.mordo.kairo.render.Animation;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.jspecify.annotations.Nullable;

/**
 * The 3D preview in a settings page: a looping scene with a camera that slowly turns round it (still with Reduce
 * motion) and that you can drag to turn. Only one runs at a time and only while it's drawn: a scene that wasn't drawn
 * for a moment starts again from the beginning.
 */
public final class PreviewStage {
	private static @Nullable PreviewStage running;

	private @Nullable PreviewScene scene;
	private float yaw = 30;
	private float pitch = 24;
	private long started;
	private long lastDrawn;
	private boolean dragging;
	private float dragX;
	private float dragY;
	private float x;
	private float y;
	private float w;
	private float h;

	/**
	 * Draws {@code scene} into (x, y, w, h), in the menu's reference units ({@code unit} GUI pixels each). Below about
	 * half {@code fade} nothing is drawn (a picture can't fade), so pages sliding in and out don't flash it.
	 */
	public void render(GuiGraphicsExtractor g, PreviewScene scene, float x, float y, float w, float h, float unit, float fade) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
		long now = System.nanoTime();
		if (this.scene != scene || running != this || now - lastDrawn > 250_000_000L) {
			if (this.scene != null) {
				this.scene.reset();
			}
			if (this.scene != scene) {
				yaw = 30;
				pitch = 24;
			}
			scene.reset();
			this.scene = scene;
			started = now;
		}
		running = this;
		float dt = lastDrawn == 0 ? 0 : Math.min(0.1f, (now - lastDrawn) / 1e9f);
		lastDrawn = now;
		if (!scene.turns()) {
			yaw = scene.view()[0];
			pitch = scene.view()[1];
		} else if (!dragging && !Animation.reduceMotion()) {
			yaw = (yaw + dt * 9) % 360;
		}
		if (fade < 0.5f) {
			return;
		}
		int x0 = Math.round(x * unit);
		int y0 = Math.round(y * unit);
		int x1 = Math.round((x + w) * unit);
		int y1 = Math.round((y + h) * unit);
		// The scene's span fits the width or the height, whichever is tighter.
		float scale = Math.min((x1 - x0) / scene.span(), (y1 - y0) / (scene.span() * 0.62f));
		ScreenRectangle bounds = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0);
		// Scrolled partly out of its list, only the part inside shows.
		ScreenRectangle clip = g.scissorStack.peek();
		if (clip != null) {
			bounds = bounds.intersection(clip);
			if (bounds == null) {
				return;
			}
		}
		g.pose().pushMatrix();
		g.pose().identity();
		((GuiGraphicsExtractorAccessor) g).kairo$guiRenderState().addPicturesInPictureState(new PreviewState(scene, yaw, pitch,
			(now - started) / 1e9f, x0, y0, x1, y1, scale, clip, bounds));
		g.pose().popMatrix();
		float time = (now - started) / 1e9f;
		float cx = (x0 + x1) / 2f;
		float cy = (y0 + y1) / 2f;
		// The same turn as PreviewRenderer: the view, then upside down (the picture's y runs down).
		Quaternionf view = new Quaternionf().rotateZ((float) Math.PI)
			.mul(new Quaternionf().rotateX((float) Math.toRadians(-pitch)).rotateY((float) Math.toRadians(yaw)));
		Vec3 target = scene.target();
		g.enableScissor(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h));
		scene.overlay(g, pos -> {
			Vector3f v = view.transform(new Vector3f((float) (pos.x - target.x), (float) (pos.y - target.y), (float) (pos.z - target.z)));
			return new float[] {(cx + v.x * scale) / unit, (cy + v.y * scale) / unit, 3};
		}, x, y, w, h, time);
		g.disableScissor();
		if (fade > 0.8f && scene.turns()) {
			// A small chip in the corner, never written on the scene.
			String chip = "Drag to turn";
			float cw = Fonts.width(Typeface.OUTFIT_MEDIUM, chip, 9.5f) + 16;
			float chx = x + w - cw - 8;
			float chy = y + h - 26;
			dev.mordo.kairo.render.Shapes.rect(g, chx, chy, cw, 18, 9, dev.mordo.kairo.render.Colors.multiplyAlpha(0x99000000, fade),
				dev.mordo.kairo.render.Colors.multiplyAlpha(0x22FFFFFF, fade), 1);
			Fonts.drawCentered(g, Typeface.OUTFIT_MEDIUM, chip, chx + cw / 2, chy + 9, 9.5f, Theme.text(0.7f, fade));
		}
	}

	public boolean contains(float mx, float my) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}

	/** A press on the picture starts turning it. */
	public boolean mouseClicked(float mx, float my) {
		if (!contains(mx, my) || scene == null || !scene.turns()) {
			return false;
		}
		dragging = true;
		dragX = mx;
		dragY = my;
		return true;
	}

	public void mouseDragged(float mx, float my) {
		if (dragging) {
			yaw = (yaw + (mx - dragX) * 0.6f) % 360;
			pitch = Math.clamp(pitch + (my - dragY) * 0.4f, -10, 70);
			dragX = mx;
			dragY = my;
		}
	}

	public void mouseReleased() {
		dragging = false;
	}
}
