package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.cosmetics.Geo;
import dev.mordo.kairo.render.LightParticles;
import dev.mordo.kairo.render.VoidActionFx;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Block shatter and Place pulse in a {@link BlockScene}: its own shards and frames, drawn by {@link VoidActionFx.Blocks}
 * and {@link LightParticles.Pool}, the code the world uses. A part that's switched off stays off in the picture,
 * unless the whole row is off: then the picture shows everything the row can do.
 */
public final class VoidBlockPreview implements BlockScene.Effects {
	private final LightParticles.Pool particles = new LightParticles.Pool();
	private final VoidActionFx.Blocks blocks = new VoidActionFx.Blocks(particles);

	private static boolean shows(boolean part) {
		VoidSettings s = VoidSettings.INSTANCE;
		return part || !s.blockShatter.getNormal() && !s.placePulse.getNormal();
	}

	@Override
	public void broke(AABB box, BlockState state, int color) {
		if (shows(VoidSettings.INSTANCE.blockShatter.getNormal())) {
			blocks.shatter(box, color);
		}
	}

	@Override
	public void placed(AABB box, BlockState state) {
		if (shows(VoidSettings.INSTANCE.placePulse.getNormal())) {
			blocks.place(box);
		}
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time, boolean present) {
		collector.submitCustomGeometry(pose, Geo.glowType(), (p, b) -> {
			blocks.draw(p, b, cam, time, VoidSettings.INSTANCE);
			particles.draw(p, b, cam);
		});
	}

	@Override
	public void reset() {
		blocks.clear();
		particles.clear();
	}
}
