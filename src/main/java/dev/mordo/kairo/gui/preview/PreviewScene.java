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
}
