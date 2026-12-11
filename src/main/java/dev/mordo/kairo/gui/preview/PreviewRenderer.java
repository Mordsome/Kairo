package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Draws a {@link PreviewScene} into its own texture for the menus (Minecraft's picture-in-picture, like the player in
 * Cosmetics): an orthographic camera tilted down at the scene and turned round it.
 */
public final class PreviewRenderer extends PictureInPictureRenderer<PreviewState> {
	/** How far back the camera sits; only the direction matters to an orthographic camera. */
	private static final float DISTANCE = 24;
	/** The colour behind every scene (drawn under the picture by the page). */
	public static final int BACKDROP = 0xFF110F18;

	@Override
	public Class<PreviewState> getRenderStateClass() {
		return PreviewState.class;
	}

	@Override
	protected void renderToTexture(PreviewState state, PoseStack pose, SubmitNodeCollector collector) {
		PreviewScene scene = state.scene();
		Minecraft.getInstance().gameRenderer.lighting().setupFor(scene.lighting());
		// Picture y runs down: turn it over, then tilt and turn the world under the camera.
		Quaternionf view = new Quaternionf().rotateX((float) Math.toRadians(-state.pitch())).rotateY((float) Math.toRadians(state.yaw()));
		pose.rotate(new Quaternionf().rotateZ((float) Math.PI));
		pose.rotate(view);
		// Where the camera is in the scene: back along the way it looks, so things that face it (shards, sparks) do.
		Vector3f back = new Quaternionf(view).conjugate().transform(new Vector3f(0, 0, DISTANCE));
		Vec3 target = scene.target();
		Vec3 cam = target.add(back.x, back.y, back.z);
		pose.translate((float) (cam.x - target.x), (float) (cam.y - target.y), (float) (cam.z - target.z));
		// Before the first world Minecraft can't make items yet: then only your player (no floor, nothing held) draws.
		if (scene instanceof PlayerScene || itemsReady()) {
			scene.submit(pose, collector, cam, state.time());
		}
	}

	/** Whether Minecraft can make items yet (not before the first world on a fresh start). */
	public static boolean itemsReady() {
		return net.minecraft.world.item.Items.STONE.builtInRegistryHolder().areComponentsBound();
	}

	@Override
	protected float getTranslateY(int height, int guiScale) {
		return height / 2f;
	}

	@Override
	protected String getTextureLabel() {
		return "kairo preview";
	}
}
