package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.mods.BlockOutline;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

/** Block Outline round the block in a {@link BlockScene}, drawn by the mod's own code (as if you looked at it). */
public final class OutlinePreview implements BlockScene.Effects {
	@Override
	public void broke(AABB box, BlockState state, int color) {
	}

	@Override
	public void placed(AABB box, BlockState state) {
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time, boolean present) {
		if (!present) {
			return;
		}
		pose.pushPose();
		pose.translate((float) -cam.x, (float) -cam.y, (float) -cam.z);
		ModuleManager.get(BlockOutline.class).submit(pose, collector, Shapes.block(), false);
		pose.popPose();
	}

	@Override
	public void reset() {
	}
}
