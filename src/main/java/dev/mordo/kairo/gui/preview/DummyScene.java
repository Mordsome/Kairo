package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A zombie on a small floor taking hits from your side (+x, the side the camera starts on): two hits, a critical hit, then a last one that kills it;
 * it lies there a moment and stands up again. For hit particles, impacts, echoes, flashes, hit colour, hit-stop,
 * damage numbers and kill effects, which an {@link Effects} draws with the code the world uses.
 */
public final class DummyScene implements PreviewScene {
	private static final float[] HITS = {0.6f, 1.6f, 2.6f, 3.7f};
	private static final float LOOP = 5.0f;
	private static final float HEIGHT = 1.95f;
	private static final float WIDTH = 0.6f;
	/** You stand this way from the zombie. */
	private static final Vec3 TOWARDS = new Vec3(1, 0, 0);

	public interface Effects {
		/** Draws the zombie ({@code draw}); {@code sinceHit} seconds after the last hit (for flashes on the model). */
		default void dummy(LivingEntityRenderState state, float sinceHit, Runnable draw) {
			draw.run();
		}

		/** A hit landed: {@code at} is on the side facing you, {@code feet} where the zombie stands. */
		void hit(Vec3 feet, Vec3 at, Vec3 towards, float height, float width, float damage, boolean crit);

		void killed(Vec3 feet, float height);

		/** How long the picture holds still on this hit (hit-stop), in seconds. */
		default float hold(boolean crit) {
			return 0;
		}

		void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float dt);

		default void overlay(GuiGraphicsExtractor g, Projector projector, float x, float y, float w, float h) {
		}

		void reset();
	}

	private final Effects effects;
	private final ItemStackRenderState floorItem = new ItemStackRenderState();
	private float clock;
	private float lastTime = -1;
	private float holdUntil;
	private int nextHit;
	private float lastHitAt = -10;
	private float deathAt = -1;

	public DummyScene(Effects effects) {
		this.effects = effects;
	}

	@Override
	public Vec3 target() {
		return new Vec3(0.4, 1.2, 0);
	}

	@Override
	public float span() {
		return 4.8f;
	}

	@Override
	public void reset() {
		clock = 0;
		lastTime = -1;
		holdUntil = 0;
		nextHit = 0;
		lastHitAt = -10;
		deathAt = -1;
		effects.reset();
	}

	/** How far the last hit has pushed the zombie back (it slides back to where it stood). */
	private double push() {
		float k = clock - lastHitAt;
		if (k < 0 || k > 0.6f || deathAt >= 0) {
			return deathAt >= 0 ? 0.35 : 0;
		}
		return 0.35 * Math.sin(Math.min(1, k / 0.15) * Math.PI / 2) * (1 - Math.max(0, (k - 0.15) / 0.45));
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
		float dt = lastTime < 0 ? 0 : Math.clamp(time - lastTime, 0, 0.1f);
		lastTime = time;
		float wall = time;
		if (wall >= holdUntil) {
			clock += dt;
		}
		if (clock >= LOOP) {
			clock -= LOOP;
			nextHit = 0;
			deathAt = -1;
			lastHitAt = -10;
		}
		Vec3 feet = new Vec3(-push(), 0, 0);
		while (nextHit < HITS.length && clock >= HITS[nextHit]) {
			boolean crit = nextHit == 2;
			boolean last = nextHit == HITS.length - 1;
			lastHitAt = HITS[nextHit];
			Vec3 at = new Vec3(0, HEIGHT * 0.55, 0).add(TOWARDS.scale(WIDTH * 0.6 + 0.1));
			effects.hit(feet, at, TOWARDS, HEIGHT, WIDTH, crit ? 7.5f : last ? 5 : 4, crit);
			holdUntil = wall + effects.hold(crit);
			if (last) {
				deathAt = clock;
				effects.killed(feet, HEIGHT);
			}
			nextHit++;
		}

		Minecraft mc = Minecraft.getInstance();
		mc.getItemModelResolver().updateForTopItem(floorItem, new ItemStack(Blocks.POLISHED_DEEPSLATE), ItemDisplayContext.NONE, mc.level, null, 0);
		for (int x = -1; x <= 2; x++) {
			for (int z = -1; z <= 1; z++) {
				pose.pushPose();
				pose.translate((float) (x + 0.5 - cam.x), (float) (-0.5 - cam.y), (float) (z - cam.z));
				floorItem.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
				pose.popPose();
			}
		}

		// Gone a moment after it fell, and back at the start of the loop.
		boolean shown = deathAt < 0 || clock - deathAt < 0.9f;
		if (shown) {
			ZombieRenderState state = new ZombieRenderState();
			state.entityType = EntityTypes.ZOMBIE;
			state.ageInTicks = time * 20;
			state.boundingBoxWidth = WIDTH;
			state.boundingBoxHeight = HEIGHT;
			state.eyeHeight = 1.74f;
			state.bodyRot = -90; // facing you
			state.yRot = 0;
			state.xRot = 0;
			state.scale = 1;
			state.ageScale = 1;
			state.pose = Pose.STANDING;
			state.isAggressive = true;
			state.lightCoords = 0xF000F0;
			float sinceHit = clock - lastHitAt;
			state.hasRedOverlay = sinceHit >= 0 && sinceHit < 0.5f || deathAt >= 0;
			state.deathTime = deathAt >= 0 ? Math.min(20, (clock - deathAt) * 20) : 0;
			state.shadowPieces.clear();
			CameraRenderState camera = new CameraRenderState();
			effects.dummy(state, sinceHit, () -> {
				try {
					mc.getEntityRenderDispatcher().submit(state, camera, feet.x - cam.x, feet.y - cam.y, feet.z - cam.z, pose, collector);
				} catch (RuntimeException ignored) {
					// Nothing to draw this frame.
				}
			});
		}
		effects.submit(pose, collector, cam, dt);
	}

	@Override
	public void overlay(GuiGraphicsExtractor g, Projector projector, float x, float y, float w, float h, float time) {
		effects.overlay(g, projector, x, y, w, h);
	}
}
