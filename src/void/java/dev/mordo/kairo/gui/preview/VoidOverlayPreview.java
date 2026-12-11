package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.cosmetics.Geo;
import dev.mordo.kairo.render.VoidWorldFx;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.joml.Vector3f;

/** Block overlay on the block of a {@link BlockScene}, as if you looked at it: VoidWorldFx draws it in its own scope. */
public final class VoidOverlayPreview implements BlockScene.Effects {
	private static final BlockOutlineRenderState LOOKED_AT = new BlockOutlineRenderState(BlockPos.ZERO, false, false, Shapes.block());

	private final PreviewShow show;
	private final PreviewWorld at = new PreviewWorld();
	private float lastTime = -1;

	public VoidOverlayPreview(PreviewShow show) {
		this.show = show;
	}

	@Override
	public void broke(AABB box, BlockState state, int color) {
	}

	@Override
	public void placed(AABB box, BlockState state) {
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time, boolean present) {
		float dt = lastTime < 0 ? 0 : Math.clamp(time - lastTime, 0, 0.1f);
		lastTime = time;
		collector.submitCustomGeometry(pose, Geo.glowType(), (p, b) -> show.during(() -> at.within(() -> {
			Vector3f you = new Vector3f((float) (3 - cam.x), (float) -cam.y, (float) -cam.z);
			VoidWorldFx.draw(p, b, cam, you, VoidWorldFx.now(), VoidSettings.INSTANCE, true, false, 1, null, null, present ? LOOKED_AT : null, dt);
		})));
	}

	@Override
	public void reset() {
		at.clear();
		lastTime = -1;
	}
}
