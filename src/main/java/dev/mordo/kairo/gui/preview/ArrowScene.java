package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.cosmetics.Geo;
import dev.mordo.kairo.render.LightParticles;
import dev.mordo.kairo.render.ProjectileTrails;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.TippableArrowRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** An arrow shot across a floor into a target block, again and again, leaving its trail (Projectile trails). */
public final class ArrowScene implements PreviewScene {
	private static final float FLIGHT = 0.9f;
	private static final float LOOP = 1.9f;
	private static final Vec3 FROM = new Vec3(-3.2, 0.7, 0.5);
	private static final Vec3 TO = new Vec3(2.9, 0.55, 0.5);
	private static final double ARC = 1.1;

	private final PreviewShow show;
	private final LightParticles.Pool particles = new LightParticles.Pool();
	private final Floor floor = new Floor();
	private float lastTime = -1;
	private float trailTime;
	private int shots;

	public ArrowScene(PreviewShow show) {
		this.show = show;
	}

	@Override
	public Vec3 target() {
		return new Vec3(0, 0.6, 0.5);
	}

	@Override
	public float span() {
		return 7.2f;
	}

	@Override
	public void reset() {
		particles.clear();
		lastTime = -1;
		trailTime = 0;
	}

	private static Vec3 at(float u) {
		return FROM.lerp(TO, u).add(0, ARC * 4 * u * (1 - u), 0);
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
		Minecraft mc = Minecraft.getInstance();
		floor.floor(pose, collector, cam, Blocks.POLISHED_DEEPSLATE, -4, 0, 3, 0);
		floor.block(pose, collector, cam, Blocks.TARGET, 3, 0, 0);
		float k = time % LOOP;
		float u = Math.min(1, k / FLIGHT);
		Vec3 pos = at(u);
		Vec3 dir = at(Math.min(1, u + 0.02f)).subtract(at(Math.max(0, u - 0.02f)));
		// The trail: one segment per tick of flight, like in the world.
		if (lastTime >= 0 && time > lastTime) {
			trailTime += time - lastTime;
		}
		lastTime = time;
		show.during(() -> {
			LightParticles.Pool old = LightParticles.current();
			LightParticles.use(particles);
			try {
				var style = GameVisuals.INSTANCE.projectileTrail.get();
				while (trailTime >= 0.05f) {
					trailTime -= 0.05f;
					if (u < 1 && style != GameVisuals.ProjectileTrail.NONE) {
						float before = Math.max(0, u - 0.05f / FLIGHT);
						ProjectileTrails.segment(null, style, at(before), pos, 0, (int) (time / LOOP));
					}
				}
			} finally {
				LightParticles.use(old);
			}
		});
		TippableArrowRenderState state = new TippableArrowRenderState();
		state.entityType = EntityTypes.ARROW;
		state.lightCoords = 0xF000F0;
		state.yRot = (float) Math.toDegrees(Math.atan2(dir.x, dir.z));
		state.xRot = (float) Math.toDegrees(Math.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)));
		state.shake = u >= 1 ? Math.max(0, 7 - (k - FLIGHT) * 40) : 0;
		try {
			mc.getEntityRenderDispatcher().submit(state, new CameraRenderState(), pos.x - cam.x, pos.y - cam.y, pos.z - cam.z, pose, collector);
		} catch (RuntimeException ignored) {
			// Nothing to draw this frame.
		}
		collector.submitCustomGeometry(pose, Geo.glowType(), (p, b) -> particles.draw(p, b, cam));
	}
}
