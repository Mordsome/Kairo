package dev.mordo.kairo.render;

import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;

/**
 * The projection the world is really drawn with this frame: the camera's, with the hurt tilt, view bobbing and the
 * nausea warp Minecraft adds in renderLevel. {@code CameraRenderState.projectionMatrix} has none of those, so anything
 * drawn on its own over the world (a custom sky) must use this one to move with the camera.
 */
public final class LevelProjection {
	private static final Matrix4f CURRENT = new Matrix4f();
	private static boolean set;

	private LevelProjection() {
	}

	/** Called by GameRendererMixin with the matrix renderLevel hands to the GPU. */
	public static void capture(Matrix4f projection) {
		CURRENT.set(projection);
		set = true;
	}

	/** A copy of this frame's world projection (the camera's own before the first frame). */
	public static Matrix4f of(CameraRenderState camera) {
		return new Matrix4f(set ? CURRENT : camera.projectionMatrix);
	}
}
