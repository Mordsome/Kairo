package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;

/**
 * A little looping 3D scene for a preview: a block on a floor, the player running, a hand, a dummy being hit. It
 * submits what it shows the same way the world does, with positions relative to {@code cam}, so an effect draws itself
 * here with the code it uses in the world.
 */
public interface PreviewScene {
	/** The point the camera turns round and looks at. */
	Vec3 target();

	/** How many blocks across the picture shows. */
	float span();

	/** Moves the scene on to {@code time} (seconds since the preview started) and submits it. */
	void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time);

	/** The preview stopped showing (scrolled away, another one picked): drop anything still flying about. */
	default void reset() {
	}

	/** False for a scene seen through your own eyes: the camera stays put and can't be dragged. */
	default boolean turns() {
		return true;
	}

	/** How the scene is lit. */
	default com.mojang.blaze3d.platform.Lighting.Entry lighting() {
		return com.mojang.blaze3d.platform.Lighting.Entry.ENTITY_IN_UI;
	}

	/** For a scene that doesn't turn: the way the camera looks, {yaw, pitch} in degrees. */
	default float[] view() {
		return new float[] {30, 24};
	}

	/** Where a point of the scene lands on screen: {x, y, depth} in the menu's reference units, or null. */
	interface Projector {
		float @org.jspecify.annotations.Nullable [] project(Vec3 pos);
	}

	/**
	 * Drawn over the picture, in the menu's reference units: things the world draws on the HUD (damage numbers) or round
	 * the screen's edges, here kept inside (x, y, w, h).
	 */
	default void overlay(net.minecraft.client.gui.GuiGraphicsExtractor g, Projector projector, float x, float y, float w, float h, float time) {
	}
}
