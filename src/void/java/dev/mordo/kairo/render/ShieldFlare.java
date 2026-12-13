package dev.mordo.kairo.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.cosmetics.Geo;
import dev.mordo.kairo.mixin.ItemStackRenderStateAccessor;
import dev.mordo.kairo.mixin.LayerRenderStateAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Shield flare: a honeycomb of light on your raised shield. Faint while it's up, and lit outwards from where the hit
 * landed when you block one. The game doesn't say where that was, so it's taken from where the attacker stands.
 */
public final class ShieldFlare {
	/** A blocked hit: where on the shield as you see it (−1..1 to the right and up) and when. */
	private record Hit(float right, float up, long start) {
	}

	/** What one shield remembers (yours, or a preview's). */
	public static final class State {
		private final List<Hit> hits = new ArrayList<>();
		private float raised;
		private long last;

		public void hit(float right, float up) {
			if (hits.size() > 5) {
				hits.removeFirst();
			}
			hits.add(new Hit(right, up, System.nanoTime()));
		}

		public void clear() {
			hits.clear();
			raised = 0;
		}
	}

	public static final State YOURS = new State();

	// The shield's plate in its model: 12 x 22 pixels, from 1 to 2 pixels in front of the handle.
	private static final float HALF_W = 6 / 16f;
	private static final float HALF_H = 11 / 16f;
	private static final float FRONT = -2.12f / 16f;
	private static final float BACK = -0.88f / 16f;
	private static final float CELL = 0.072f;
	private static final float LIFE = 0.95f;
	/** The honeycomb's edges, {x0, y0, x1, y1}, and its cells, {x, y}. */
	private static final List<float[]> EDGES = new ArrayList<>();
	private static final List<float[]> CELLS = new ArrayList<>();

	static {
		float dx = CELL * (float) Math.sqrt(3);
		float dy = CELL * 1.5f;
		for (int row = -8; row <= 8; row++) {
			for (int c = -5; c <= 5; c++) {
				float x = (c + (row % 2 == 0 ? 0 : 0.5f)) * dx;
				float y = row * dy;
				if (Math.abs(x) < HALF_W - CELL * 0.87f && Math.abs(y) < HALF_H - CELL * 0.87f) {
					CELLS.add(new float[] {x, y});
				}
				for (int i = 0; i < 3; i++) {
					double a0 = Math.PI / 6 + i * Math.PI / 3;
					double a1 = a0 + Math.PI / 3;
					float[] e = {x + (float) Math.cos(a0) * CELL, y + (float) Math.sin(a0) * CELL, x + (float) Math.cos(a1) * CELL, y + (float) Math.sin(a1) * CELL};
					if (inside(e[0], e[1]) && inside(e[2], e[3])) {
						EDGES.add(e);
					}
				}
			}
		}
	}

	private ShieldFlare() {
	}

	private static boolean inside(float x, float y) {
		return Math.abs(x) <= HALF_W - 0.015f && Math.abs(y) <= HALF_H - 0.015f;
	}

	public static boolean wanted() {
		return Visuals.on() && VoidSettings.INSTANCE.shieldFlare.isOn();
	}

	/** A shield stopped something right where you are: it was yours if you're blocking. */
	public static void blockSound(ClientLevel level, double x, double y, double z) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || !wanted() || !player.isBlocking() || player.distanceToSqr(x, y, z) > 2.25) {
			return;
		}
		Entity from = null;
		double best = 49;
		for (Entity e : level.getEntities(player, player.getBoundingBox().inflate(7), e -> e instanceof LivingEntity l && l.isAlive() || e instanceof Projectile)) {
			// Something in flight right next to you is what hit; otherwise the nearest creature.
			double d = e.distanceToSqr(player) * (e instanceof Projectile && e.distanceToSqr(player) < 9 ? 0.1 : 1);
			if (d < best) {
				best = d;
				from = e;
			}
		}
		if (from == null) {
			YOURS.hit(0, 0.35f);
			return;
		}
		Vec3 to = from.getBoundingBox().getCenter().subtract(player.getEyePosition());
		Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
		double side = -to.x * look.z + to.z * look.x;
		double flat = Math.max(0.5, Math.sqrt(to.x * to.x + to.z * to.z));
		// Kept on the upper half: the lower one is below the edge of your view.
		float up = (float) Math.clamp(0.4 + 0.5 * (to.y / flat + Math.tan(Math.toRadians(player.getXRot()))), 0, 0.85);
		YOURS.hit((float) Math.clamp(side / flat * 1.3, -0.8, 0.8), up);
	}

	/**
	 * Draws the pattern on {@code item} (a shield about to be drawn with {@code poseStack}); {@code up} while it's raised.
	 */
	public static void draw(PoseStack poseStack, SubmitNodeCollector collector, ItemStackRenderState item, State state, boolean up) {
		var access = (ItemStackRenderStateAccessor) (Object) item;
		var layers = access.kairo$layers();
		if (access.kairo$activeLayerCount() < 1 || layers.length < 1) {
			return;
		}
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - state.last) / 1e9f);
		state.last = now;
		state.raised = Math.clamp(state.raised + (up ? dt / 0.16f : -dt / 0.12f), 0, 1);
		state.hits.removeIf(h -> (now - h.start()) / 1e9f > LIFE);
		VoidSettings s = VoidSettings.INSTANCE;
		float t = (now / 1_000_000L % 3_600_000L) / 1000f * (VoidComfort.still() ? 0.4f : 1);
		float base = s.shieldFlareRaised.isOn() && !VoidComfort.pvp() ? state.raised : 0;
		if (base <= 0.01f && state.hits.isEmpty()) {
			return;
		}
		boolean calm = VoidComfort.calm();
		List<Hit> hits = List.copyOf(state.hits);
		int col = VoidColors.color(s.shieldFlareColor.get(), 0.3f, t);
		int bright = Colors.lerp(col, 0xFFFFFFFF, 0.6f);
		var layer = (LayerRenderStateAccessor) (Object) layers[0];
		poseStack.pushPose();
		layer.kairo$itemTransform().apply(access.kairo$displayContext().leftHand(), poseStack.last());
		poseStack.last().mulPose(layer.kairo$localTransform());
		collector.submitCustomGeometry(poseStack, Geo.glowType(), (pose, b) -> {
			// Which way the plate's own axes run on your screen, so the light starts on the side the hit came from.
			float sx = pose.pose().m00() >= 0 ? 1 : -1;
			float sy = pose.pose().m11() >= 0 ? 1 : -1;
			float z = pose.pose().m22() >= 0 ? BACK : FRONT;
			float other = z == BACK ? FRONT : BACK;
			for (float[] e : EDGES) {
				float mx = (e[0] + e[2]) / 2;
				float my = (e[1] + e[3]) / 2;
				float light = base * (0.17f + 0.09f * (float) Math.sin(t * 1.6 + my * 7 + mx * 3));
				float white = 0;
				for (Hit h : hits) {
					float k = (now - h.start()) / 1e9f / LIFE;
					float d = (float) Math.hypot(mx - h.right() * sx * HALF_W, my - h.up() * sy * HALF_H);
					float front = (d - k * 2.1f) / 0.16f;
					float wave = (float) Math.exp(-front * front);
					float after = front < 0 ? 0.8f * (1 - (float) Math.exp(front * 0.8f)) : 0;
					float fade = (1 - k) * (1 - k);
					light += (1.25f * wave + after) * fade * (calm ? 0.5f : 1);
					white = Math.max(white, wave * fade);
				}
				if (light < 0.015f) {
					continue;
				}
				int c = Colors.withAlpha(Colors.lerp(col, bright, calm ? 0.3f : Math.min(1, white + 0.25f)), Math.min(1, light));
				float w = 0.007f + 0.009f * Math.min(1, light);
				edge(pose, b, e, z, w, c);
				edge(pose, b, e, other, w, c);
			}
			// Cells near the hit fill with light for a moment.
			for (float[] cell : CELLS) {
				float light = 0;
				for (Hit h : hits) {
					float k = (now - h.start()) / 1e9f / LIFE;
					float d = (float) Math.hypot(cell[0] - h.right() * sx * HALF_W, cell[1] - h.up() * sy * HALF_H);
					float front = (d - k * 2.1f) / 0.22f;
					light += (float) Math.exp(-front * front) * (1 - k) * (1 - k) * (float) Math.exp(-d * 1.2) * (calm ? 0.3f : 0.95f);
				}
				if (light > 0.02f) {
					fill(pose, b, cell, z, Colors.withAlpha(Colors.lerp(col, bright, 0.5f), Math.min(0.8f, light)));
				}
			}
		});
		poseStack.popPose();
	}

	private static void edge(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer b, float[] e, float z, float width, int color) {
		GlowGeo.flatLine(pose, b, new Vector3f(e[0], e[1], z), new Vector3f(e[2], e[3], z), new Vector3f(0, 0, 1), width, color, color);
	}

	private static void fill(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer b, float[] c, float z, int color) {
		Vector3f[] p = new Vector3f[6];
		for (int i = 0; i < 6; i++) {
			double a = Math.PI / 6 + i * Math.PI / 3;
			p[i] = new Vector3f(c[0] + (float) Math.cos(a) * CELL * 0.86f, c[1] + (float) Math.sin(a) * CELL * 0.86f, z);
		}
		GlowGeo.quad(pose, b, p[0], p[1], p[2], p[3], color);
		GlowGeo.quad(pose, b, p[3], p[4], p[5], p[0], color);
	}
}
