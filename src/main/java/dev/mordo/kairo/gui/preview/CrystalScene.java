package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** An end crystal on obsidian that pops now and then and comes back: for crystal styles and the pop. */
public final class CrystalScene implements PreviewScene {
	private static final float LOOP = 4.4f;
	private static final float POP = 3.0f;
	private static final float BACK = 4.0f;

	public interface Effects {
		/** Draws the crystal ({@code draw}) with this row's settings. */
		default void crystal(EndCrystalRenderState state, Runnable draw) {
			draw.run();
		}

		void popped(Vec3 at);

		void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam);

		void reset();
	}

	private final Effects effects;
	private final Floor floor = new Floor();
	private boolean popped;

	public CrystalScene(Effects effects) {
		this.effects = effects;
	}

	@Override
	public Vec3 target() {
		return new Vec3(0.5, 1.75, 0.5);
	}

	@Override
	public float span() {
		return 6.4f;
	}

	@Override
	public void reset() {
		popped = false;
		effects.reset();
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
		floor.floor(pose, collector, cam, Blocks.POLISHED_DEEPSLATE, -1, -1, 2, 2);
		floor.block(pose, collector, cam, Blocks.OBSIDIAN, 0, 0, 0);
		float k = time % LOOP;
		if (k < POP) {
			popped = false;
		} else if (!popped) {
			popped = true;
			effects.popped(new Vec3(0.5, 2, 0.5));
		}
		if (k < POP || k > BACK) {
			EndCrystalRenderState state = new EndCrystalRenderState();
			state.entityType = EntityTypes.END_CRYSTAL;
			state.lightCoords = 0xF000F0;
			state.ageInTicks = time * 20;
			state.showsBottom = true;
			state.beamOffset = null;
			Minecraft mc = Minecraft.getInstance();
			effects.crystal(state, () -> {
				try {
					mc.getEntityRenderDispatcher().submit(state, new CameraRenderState(), 0.5 - cam.x, 2 - cam.y, 0.5 - cam.z, pose, collector);
				} catch (RuntimeException ignored) {
					// Nothing to draw this frame.
				}
			});
		}
		effects.submit(pose, collector, cam);
	}
}
