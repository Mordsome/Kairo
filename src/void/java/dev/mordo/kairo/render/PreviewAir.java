package dev.mordo.kairo.render;

import dev.mordo.kairo.core.VoidSettings;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.ParticlesRenderState;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import java.util.Random;

/**
 * What fills the air in a sky preview (snow, ash and embers, petals, spores): the atmosphere's own particles, spawned by
 * {@link Atmospheres#air} into a particle engine of the preview's own, around where you stand, and drawn for the
 * preview's camera. Only with a world (particles need one); the world's particles are never touched.
 */
final class PreviewAir {
	private static final Random RANDOM = new Random();

	/** A camera that can be put anywhere (the game's only moves with an entity). */
	private static final class At extends Camera {
		void place(Vec3 pos, float yaw, float pitch) {
			setPosition(pos);
			setRotation(yaw, pitch);
		}
	}

	private @Nullable ParticleEngine engine;
	private @Nullable ClientLevel level;
	private final At camera = new At();
	private final ParticlesRenderState state = new ParticlesRenderState();
	private VoidSettings.@Nullable Atmosphere atmosphere;

	/** One game tick: moves the particles on and adds this tick's. */
	void tick(VoidSettings.@Nullable Atmosphere a) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || a == null || a == VoidSettings.Atmosphere.NONE || !VoidSettings.INSTANCE.atmosphereParticles.isOn()) {
			free();
			return;
		}
		if (engine == null || level != mc.level) {
			engine = new ParticleEngine(mc.level, ((dev.mordo.kairo.voidfx.mixin.ParticleResourcesAccess) mc.particleEngine).kairo$resources());
			level = mc.level;
		}
		if (atmosphere != a) {
			// A different atmosphere starts from clear air.
			engine.clearParticles();
			atmosphere = a;
		}
		engine.tick();
		Vec3 c = mc.gameRenderer.mainCamera().position();
		ParticleEngine to = engine;
		Atmospheres.air(a, 1, new Atmospheres.Air() {
			@Override
			public void spawn(ParticleOptions type, int count, double radius, double vx, double vy, double vz) {
				for (int i = 0; i < count; i++) {
					double x = c.x + (RANDOM.nextDouble() * 2 - 1) * radius;
					double y = c.y + RANDOM.nextDouble() * 14 - 3;
					double z = c.z + (RANDOM.nextDouble() * 2 - 1) * radius;
					// In the open air only, as in the world (never inside the ground or under a roof).
					if (mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)) <= y) {
						to.createParticle(type, x, y, z, vx, vy, vz);
					}
				}
			}

			@Override
			public void low(ParticleOptions type, int count, double radius, double up) {
				for (int i = 0; i < count; i++) {
					double x = c.x + (RANDOM.nextDouble() * 2 - 1) * radius;
					double z = c.z + (RANDOM.nextDouble() * 2 - 1) * radius;
					int top = mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
					if (Math.abs(top - c.y) <= 8) {
						to.createParticle(type, x, top + 0.1, z, 0, up, 0);
					}
				}
			}
		});
	}

	/** Hands the particles to {@code out} for a camera where you stand, looking where the preview looks. */
	void submit(SubmitNodeCollector out, float yaw, float pitch, Matrix4f view, Matrix4f projection) {
		if (engine == null) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		Vec3 c = mc.gameRenderer.mainCamera().position();
		camera.place(c, yaw, pitch);
		Frustum frustum = new Frustum(view, projection);
		frustum.prepare(c.x, c.y, c.z);
		state.reset();
		engine.extract(state, frustum, camera, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
		CameraRenderState cam = new CameraRenderState();
		cam.pos = c;
		cam.viewRotationMatrix = view;
		cam.projectionMatrix = projection;
		state.submit(out, cam);
	}

	boolean any() {
		return engine != null;
	}

	void free() {
		if (engine != null) {
			engine.clearParticles();
			engine = null;
		}
		level = null;
		atmosphere = null;
	}
}
