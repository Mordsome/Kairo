package dev.mordo.kairo.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.mordo.kairo.core.VoidSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Light for the big moments, drawn where they happened: a mace smash cracking the ground, the beam you come back in,
 * a level-up ring and an ender pearl's two ends. The world has one of these and every menu preview its own, so both
 * draw with exactly this code.
 */
public final class EventLights {
	/** The ground's height near a point, or NaN where there is none. */
	public interface Ground {
		double at(double x, double z);
	}

	/** One crack: its points from the middle outwards, and how far along (0..1) the first one is. */
	private record Crack(Vec3[] points, float from, float to, float width) {
	}

	private record Slam(Vec3 at, long start, float power, long seed, List<Crack> cracks, int shards, float shardSize) {
	}

	private record Beam(Vec3 at, long start) {
	}

	private record Level(Vec3 at, long start) {
	}

	private record Warp(Vec3 at, long start, boolean arrived, int color) {
	}

	private record Sparkle(Vec3 at, long start) {
	}

	private static final float SPARKLE_LIFE = 0.5f;
	private static final float SLAM_LIFE = 1.9f;
	private static final float BEAM_LIFE = 1.9f;
	private static final float LEVEL_LIFE = 1.15f;
	private static final float LEFT_LIFE = 0.75f;
	private static final float ARRIVED_LIFE = 0.8f;
	private static final Vector3f X = new Vector3f(1, 0, 0);
	private static final Vector3f Y = new Vector3f(0, 1, 0);
	private static final Vector3f Z = new Vector3f(0, 0, 1);

	private final List<Slam> slams = new ArrayList<>();
	private final List<Beam> beams = new ArrayList<>();
	private final List<Level> levels = new ArrayList<>();
	private final List<Warp> warps = new ArrayList<>();
	private final List<Sparkle> sparkles = new ArrayList<>();

	/** The ground round {@code near} in the world: the nearest top of a block a little above or below. */
	public static Ground worldGround(ClientLevel level, double near) {
		return (x, z) -> {
			var hit = level.clip(new ClipContext(new Vec3(x, near + 1.3, z), new Vec3(x, near - 2.7, z), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, Minecraft.getInstance().player));
			return hit.getType() == HitResult.Type.MISS || hit.isInside() ? Double.NaN : hit.getLocation().y;
		};
	}

	// ---- events ----

	/** A mace smash landed at {@code feet} after a fall of {@code fall} blocks. */
	public void slam(Vec3 feet, double fall, Ground ground) {
		float power = (float) Math.clamp(0.38 + (fall - 1.5) / 14, 0.38, 1.6);
		double y = ground.at(feet.x, feet.z);
		Random random = new Random();
		List<Crack> cracks = new ArrayList<>();
		if (!Double.isNaN(y)) {
			int arms = 6 + Math.round(power * 3);
			float reach = 1.3f + 2.4f * power;
			for (int i = 0; i < arms; i++) {
				double angle = (i + random.nextDouble() * 0.6) * Math.PI * 2 / arms;
				crack(cracks, random, ground, new Vec3(feet.x, y, feet.z), angle, reach * (0.65f + 0.35f * random.nextFloat()), 0, 0.065f, 0);
			}
		}
		VoidSettings s = VoidSettings.INSTANCE;
		boolean pvp = VoidComfort.pvp();
		int shards = Math.round(VoidComfort.count(Math.round(10 + 16 * power)) * s.maceSlamShards.floatValue() * (pvp ? 0.45f : 1));
		if (slams.size() > 4) {
			slams.removeFirst();
		}
		slams.add(new Slam(Double.isNaN(y) ? feet : new Vec3(feet.x, y, feet.z), System.nanoTime(), power, random.nextLong(), cracks, shards, pvp ? 0.6f : 1));
	}

	private static void crack(List<Crack> out, Random random, Ground ground, Vec3 from, double angle, float length, float start, float width, int depth) {
		int steps = depth == 0 ? 6 : 3;
		List<Vec3> points = new ArrayList<>();
		points.add(from.add(0, 0.03, 0));
		Vec3 at = from;
		double y = from.y;
		for (int i = 1; i <= steps; i++) {
			angle += random.nextGaussian() * 0.38;
			Vec3 next = at.add(Math.cos(angle) * length / steps, 0, Math.sin(angle) * length / steps);
			double ny = ground.at(next.x, next.z);
			if (Double.isNaN(ny) || Math.abs(ny - y) > 1.05) {
				break; // an edge: the crack stops there
			}
			y = ny;
			at = new Vec3(next.x, ny, next.z);
			points.add(at.add(0, 0.03, 0));
			if (depth < 2 && i > 1 && i < steps && random.nextFloat() < 0.55f) {
				float done = start + (1 - start) * i / steps;
				crack(out, random, ground, at, angle + (random.nextBoolean() ? 1 : -1) * (0.5 + random.nextFloat() * 0.5), length * 0.42f, done, width * 0.65f, depth + 1);
			}
		}
		if (points.size() > 1) {
			out.add(new Crack(points.toArray(new Vec3[0]), start, 1, width));
		}
	}

	/** You came back here; {@code delay} seconds from now. */
	public void beam(Vec3 feet, float delay) {
		beams.clear();
		beams.add(new Beam(feet, System.nanoTime() + (long) (delay * 1e9)));
	}

	/** You picked up an XP orb. */
	public void sparkle(Vec3 at) {
		if (sparkles.size() < 16) {
			sparkles.add(new Sparkle(at, System.nanoTime()));
		}
	}

	/** You levelled up. */
	public void levelUp(Vec3 feet) {
		if (levels.size() < 3) {
			levels.add(new Level(feet, System.nanoTime()));
		}
	}

	/** An ender pearl took you from {@code from} to {@code to}. */
	public void warp(Vec3 from, Vec3 to, int color) {
		if (warps.size() > 6) {
			warps.clear();
		}
		warps.add(new Warp(from, System.nanoTime(), false, color));
		warps.add(new Warp(to, System.nanoTime(), true, color));
	}

	public void clear() {
		slams.clear();
		beams.clear();
		levels.clear();
		warps.clear();
		sparkles.clear();
	}

	// ---- drawing ----

	private static float age(long start) {
		return (System.nanoTime() - start) / 1e9f;
	}

	private static Vector3f rel(Vec3 p, Vec3 cam) {
		return new Vector3f((float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z));
	}

	private static float out(float k) {
		return 1 - (1 - k) * (1 - k) * (1 - k);
	}

	public void draw(PoseStack.Pose pose, VertexConsumer b, Vec3 cam, float t) {
		sparkles(pose, b, cam);
		for (Iterator<Slam> it = slams.iterator(); it.hasNext(); ) {
			Slam s = it.next();
			if (age(s.start()) > SLAM_LIFE) {
				it.remove();
			} else {
				slam(pose, b, cam, s, age(s.start()), t);
			}
		}
		for (Iterator<Beam> it = beams.iterator(); it.hasNext(); ) {
			Beam beam = it.next();
			float k = age(beam.start()) / BEAM_LIFE;
			if (k > 1) {
				it.remove();
			} else if (k >= 0) {
				beam(pose, b, rel(beam.at(), cam), k, t);
			}
		}
		for (Iterator<Level> it = levels.iterator(); it.hasNext(); ) {
			Level level = it.next();
			float k = age(level.start()) / LEVEL_LIFE;
			if (k > 1) {
				it.remove();
			} else {
				level(pose, b, rel(level.at(), cam), k);
			}
		}
		for (Iterator<Warp> it = warps.iterator(); it.hasNext(); ) {
			Warp w = it.next();
			float k = age(w.start()) / (w.arrived() ? ARRIVED_LIFE : LEFT_LIFE);
			if (k > 1) {
				it.remove();
			} else if (w.arrived()) {
				arrived(pose, b, rel(w.at(), cam), k, w.color(), w.start());
			} else {
				left(pose, b, rel(w.at(), cam), k, w.color(), w.start());
			}
		}
	}

	private void sparkles(PoseStack.Pose pose, VertexConsumer b, Vec3 cam) {
		for (Iterator<Sparkle> it = sparkles.iterator(); it.hasNext(); ) {
			Sparkle s = it.next();
			float k = age(s.start()) / SPARKLE_LIFE;
			if (k > 1) {
				it.remove();
				continue;
			}
			Vector3f c = rel(s.at(), cam);
			Vector3f[] axes = GlowGeo.facing(c);
			Random random = new Random(s.start());
			for (int i = 0; i < VoidComfort.count(6); i++) {
				double a = random.nextDouble() * Math.PI * 2;
				float d = (0.1f + 0.32f * out(k)) * (0.6f + 0.6f * random.nextFloat());
				Vector3f p = GlowGeo.around(c, axes[0], axes[1], d, a).add(0, 0.18f * k, 0);
				star(pose, b, p, axes, (0.05f + 0.05f * random.nextFloat()) * (1 - 0.4f * k), Colors.withAlpha(i % 2 == 0 ? 0xFFFFE98A : 0xFFB4F25A, 1 - k * k));
			}
		}
	}

	private static void slam(PoseStack.Pose pose, VertexConsumer b, Vec3 cam, Slam s, float age, float t) {
		VoidSettings vs = VoidSettings.INSTANCE;
		boolean calm = VoidComfort.calm();
		boolean still = VoidComfort.still();
		float power = s.power();
		Vector3f c = rel(s.at(), cam).add(0, 0.04f, 0);
		int col = VoidColors.color(vs.maceSlamColor.get(), 0.25f, t);
		int hot = Colors.lerp(col, 0xFFFFFFFF, calm ? 0.35f : 0.75f);
		// The cracks tear outwards at once, glow white-hot and cool down to your colour.
		float reach = out(Math.min(1, age / 0.2f));
		float cool = Math.clamp(age / 0.7f, 0, 1);
		float fade = 1 - Math.clamp((age - 0.9f) / (SLAM_LIFE - 0.9f), 0, 1);
		fade *= fade;
		for (Crack crack : s.cracks()) {
			Vec3[] p = crack.points();
			for (int i = 0; i + 1 < p.length; i++) {
				float u0 = crack.from() + (crack.to() - crack.from()) * i / (p.length - 1);
				float u1 = crack.from() + (crack.to() - crack.from()) * (i + 1) / (p.length - 1);
				if (u0 >= reach) {
					break;
				}
				Vector3f from = rel(p[i], cam);
				Vector3f to = rel(p[i + 1], cam);
				if (u1 > reach) {
					to.sub(from).mul((reach - u0) / (u1 - u0)).add(from);
				}
				float w0 = crack.width() * (1 - 0.75f * u0);
				// The far ends cool and go out first.
				float a = fade * Math.clamp(1.6f - u0 * 0.7f - age * 0.35f, 0, 1);
				int core = Colors.lerp(hot, col, cool * 0.4f);
				seam(pose, b, from, to, w0 * 1.1f, w0 * 4.6f, Colors.withAlpha(core, a), Colors.withAlpha(col, 0.6f * a));
			}
		}
		GlowGeo.disc(pose, b, c, X, Z, 1.1f + 1.3f * power, Colors.withAlpha(col, 0.26f * fade * (1 - 0.5f * cool)), 24);
		// The shockwave: a low wall of light rolling out over the ground (only a ring that fades with Reduce motion).
		float k = age / (0.5f + 0.15f * power);
		if (k < 1) {
			float r = still ? 1.4f + power : 0.4f + (2.6f + 4.2f * power) * out(k);
			float a = (1 - k) * (1 - k);
			wall(pose, b, c, r, 0.28f + 0.35f * power * (1 - k), Colors.withAlpha(hot, 0.65f * a), Colors.withAlpha(col, 0));
			GlowGeo.arc(pose, b, c, X, Z, r, 0.1f + 0.12f * (1 - k), 0, Math.PI * 2, Colors.withAlpha(hot, 0.85f * a));
			if (!still) {
				GlowGeo.arc(pose, b, c, X, Z, r * 0.72f, 0.05f, 0, Math.PI * 2, Colors.withAlpha(col, 0.5f * a));
			}
		}
		// The blow itself: a burst of rays straight up (not with Fewer flashes).
		if (!calm && age < 0.28f) {
			float f = 1 - age / 0.28f;
			Vector3f mid = new Vector3f(c).add(0, 0.35f, 0);
			Vector3f[] axes = GlowGeo.facing(mid);
			GlowGeo.disc(pose, b, mid, axes[0], axes[1], (0.7f + power) * (0.6f + 0.4f * (1 - f)), Colors.withAlpha(hot, 0.8f * f * f));
		}
		// Shards thrown up from the cracks.
		Random random = new Random(s.seed());
		for (int i = 0; i < s.shards(); i++) {
			double a = random.nextDouble() * Math.PI * 2;
			float speed = 1.1f + random.nextFloat() * (1.6f + 1.4f * power);
			float lift = 3.2f + random.nextFloat() * (2.2f + 2.8f * power);
			float start = 0.15f + random.nextFloat() * (0.5f + 0.6f * power);
			float spin = (random.nextFloat() - 0.5f) * (still ? 3 : 14);
			float size = (0.06f + random.nextFloat() * 0.1f) * s.shardSize() * (0.8f + 0.4f * power);
			float tint = random.nextFloat();
			float life = 2 * lift / 13f;
			if (age >= life) {
				continue;
			}
			float d = start + speed * age;
			Vector3f p = new Vector3f(c).add((float) Math.cos(a) * d, lift * age - 6.5f * age * age + 0.05f, (float) Math.sin(a) * d);
			float al = Math.min(1, (life - age) / 0.25f);
			shard(pose, b, p, size, (float) a + spin * age, spin * 0.7f * age + tint * 3, Colors.lerp(col, 0xFFFFFFFF, 0.15f + 0.45f * tint), al);
		}
	}

	/**
	 * A crack's piece flat on the ground: a bright core with light fading out on both sides. Side by side, not on top of
	 * each other, because see-through layers this close would be drawn in any order.
	 */
	private static void seam(PoseStack.Pose pose, VertexConsumer b, Vector3f from, Vector3f to, float core, float wide, int coreColor, int glow) {
		Vector3f side = new Vector3f(to).sub(from).cross(Y);
		if (side.lengthSquared() < 1e-8f) {
			return;
		}
		side.normalize();
		Vector3f in = new Vector3f(side).mul(core / 2);
		Vector3f out = new Vector3f(side).mul(wide / 2);
		int rim = glow & 0xFFFFFF;
		GlowGeo.quad(pose, b, new Vector3f(from).sub(in), new Vector3f(from).add(in), new Vector3f(to).add(in), new Vector3f(to).sub(in), coreColor);
		GlowGeo.quad(pose, b, new Vector3f(from).add(in), new Vector3f(from).add(out), new Vector3f(to).add(out), new Vector3f(to).add(in), glow, rim, rim, glow);
		GlowGeo.quad(pose, b, new Vector3f(from).sub(out), new Vector3f(from).sub(in), new Vector3f(to).sub(in), new Vector3f(to).sub(out), rim, glow, glow, rim);
	}

	/** A standing ring of light: bright at the foot, fading upwards. */
	private static void wall(PoseStack.Pose pose, VertexConsumer b, Vector3f c, float r, float height, int low, int high) {
		int n = 40;
		for (int i = 0; i < n; i++) {
			Vector3f p0 = GlowGeo.around(c, X, Z, r, i * Math.PI * 2 / n);
			Vector3f p1 = GlowGeo.around(c, X, Z, r, (i + 1) * Math.PI * 2 / n);
			GlowGeo.quad(pose, b, p0, new Vector3f(p0).add(0, height, 0), new Vector3f(p1).add(0, height, 0), p1, low, high, high, low);
		}
	}

	/** A splinter of light: a thin four-sided crystal. */
	static void shard(PoseStack.Pose pose, VertexConsumer b, Vector3f c, float size, float yaw, float roll, int color, float alpha) {
		Vector3f tip = new Vector3f(0, size * 1.9f, 0).rotateZ(roll).rotateY(yaw);
		Vector3f s1 = new Vector3f(size * 0.55f, 0, 0).rotateZ(roll).rotateY(yaw);
		Vector3f s2 = new Vector3f(0, 0, size * 0.4f).rotateZ(roll).rotateY(yaw);
		Vector3f top = new Vector3f(c).add(tip);
		Vector3f low = new Vector3f(c).sub(new Vector3f(tip).mul(0.6f));
		Vector3f[] ring = {new Vector3f(c).add(s1), new Vector3f(c).add(s2), new Vector3f(c).sub(s1), new Vector3f(c).sub(s2)};
		int bright = Colors.withAlpha(Colors.lerp(color, 0xFFFFFFFF, 0.5f), 0.95f * alpha);
		int dark = Colors.withAlpha(color, 0.55f * alpha);
		for (int i = 0; i < 4; i++) {
			Vector3f a = ring[i];
			Vector3f n = ring[(i + 1) % 4];
			GlowGeo.quad(pose, b, top, a, n, top, bright, i % 2 == 0 ? bright : dark, dark, bright);
			GlowGeo.quad(pose, b, low, a, n, low, dark, i % 2 == 0 ? dark : bright, dark, dark);
		}
	}

	private static void beam(PoseStack.Pose pose, VertexConsumer b, Vector3f at, float k, float t) {
		boolean still = VoidComfort.still();
		int col = VoidColors.color(VoidSettings.INSTANCE.deathColor.get(), 0.3f, t);
		int bright = Colors.lerp(col, 0xFFFFFFFF, 0.6f);
		float in = VoidComfort.calm() ? Math.min(1, k / 0.25f) : Math.min(1, k / 0.06f);
		float fade = in * (1 - Math.clamp((k - 0.45f) / 0.55f, 0, 1));
		// The column, narrowing to a line as it goes out. Through your own eyes it stands round you, faint.
		boolean inside = at.x * at.x + at.z * at.z < 0.6f && at.y < 0 && at.y > -2.2f;
		float r = 0.62f * (1 - 0.75f * Math.clamp((k - 0.5f) / 0.5f, 0, 1));
		float tall = 14;
		float strength = inside ? 0.35f : 1;
		int n = 20;
		for (int i = 0; i < n; i++) {
			double a0 = i * Math.PI * 2 / n + t * (still ? 0 : 0.6);
			double a1 = a0 + Math.PI * 2 / n;
			float stripe = i % 2 == 0 ? 1 : 0.55f;
			Vector3f p0 = GlowGeo.around(at, X, Z, r, a0);
			Vector3f p1 = GlowGeo.around(at, X, Z, r, a1);
			int low = Colors.withAlpha(bright, 0.34f * stripe * fade * strength);
			int mid = Colors.withAlpha(col, 0.2f * stripe * fade * strength);
			Vector3f m0 = new Vector3f(p0).add(0, 3.2f, 0);
			Vector3f m1 = new Vector3f(p1).add(0, 3.2f, 0);
			GlowGeo.quad(pose, b, p0, m0, m1, p1, low, mid, mid, low);
			GlowGeo.quad(pose, b, m0, new Vector3f(p0).add(0, tall, 0), new Vector3f(p1).add(0, tall, 0), m1, mid, Colors.withAlpha(col, 0), Colors.withAlpha(col, 0), mid);
		}
		if (!inside) {
			GlowGeo.line(pose, b, at, new Vector3f(at).add(0, tall, 0), 0.16f * (1 - 0.6f * k), Colors.withAlpha(bright, 0.75f * fade), Colors.withAlpha(col, 0));
		}
		// Rings sliding down around you, one after another, and light spreading where they land.
		for (int i = 0; i < 4; i++) {
			float local = (k - 0.05f - i * 0.11f) / 0.42f;
			if (local <= 0 || local >= 1) {
				continue;
			}
			float y = still ? 0.2f + i * 0.5f : 3.4f * (1 - local * local);
			float a = (float) Math.sin(Math.min(1, local * 1.25f) * Math.PI) * fade + 0.25f * fade;
			float ringR = 0.95f + 0.12f * (float) Math.sin(i * 2.1);
			Vector3f c = new Vector3f(at).add(0, y + 0.05f, 0);
			GlowGeo.arc(pose, b, c, X, Z, ringR, 0.06f, 0, Math.PI * 2, Colors.withAlpha(bright, Math.min(1, a)));
			GlowGeo.arc(pose, b, c, X, Z, ringR, 0.24f, 0, Math.PI * 2, Colors.withAlpha(col, 0.3f * Math.min(1, a)));
		}
		float spread = out(Math.clamp((k - 0.35f) / 0.5f, 0, 1));
		if (spread > 0) {
			Vector3f c = new Vector3f(at).add(0, 0.05f, 0);
			float a = (1 - spread) * 0.8f;
			GlowGeo.arc(pose, b, c, X, Z, 0.9f + 1.9f * spread, 0.08f, 0, Math.PI * 2, Colors.withAlpha(bright, a));
		}
		GlowGeo.disc(pose, b, new Vector3f(at).add(0, 0.04f, 0), X, Z, 1.7f, Colors.withAlpha(col, 0.4f * fade));
	}

	/** Green-gold like the orbs: a ring going out from your feet, a fainter one rising, sparks lifting off it. */
	private static void level(PoseStack.Pose pose, VertexConsumer b, Vector3f at, float k) {
		boolean still = VoidComfort.still();
		float soft = VoidComfort.calm() ? 0.45f : 1;
		float fade = (1 - k) * (1 - k) * soft;
		float in = VoidComfort.calm() ? Math.min(1, k / 0.2f) : 1;
		int green = 0xFFA8F04A;
		int gold = 0xFFFFE27A;
		Vector3f c = new Vector3f(at).add(0, 0.06f, 0);
		float r = still ? 1.5f : 0.35f + 3.1f * out(k);
		GlowGeo.arc(pose, b, c, X, Z, r, 0.05f + 0.1f * (1 - k), 0, Math.PI * 2, Colors.withAlpha(gold, 0.95f * fade * in));
		wall(pose, b, c, r, 0.55f * (1 - k) + 0.1f, Colors.withAlpha(green, 0.5f * fade * in), Colors.withAlpha(green, 0));
		Vector3f up = new Vector3f(c).add(0, still ? 1 : 2.1f * out(k), 0);
		GlowGeo.arc(pose, b, up, X, Z, 0.7f, 0.035f, 0, Math.PI * 2, Colors.withAlpha(green, 0.7f * fade * in));
		Random random = new Random(31);
		int n = VoidComfort.count(18);
		for (int i = 0; i < n; i++) {
			double a = random.nextDouble() * Math.PI * 2;
			float d = r * (0.75f + random.nextFloat() * 0.3f);
			float y = still ? 0.5f : k * (0.6f + random.nextFloat() * 1.7f);
			Vector3f p = GlowGeo.around(new Vector3f(c).add(0, y, 0), X, Z, d, a);
			Vector3f[] axes = GlowGeo.facing(p);
			star(pose, b, p, axes, 0.06f + 0.05f * random.nextFloat(), Colors.withAlpha(i % 2 == 0 ? gold : green, fade * in));
		}
	}

	/**
	 * A round light with a bright middle: rings side by side, {@code radius[i]} having {@code color[i]} and the middle
	 * {@code middle}. Not discs on top of each other: those lie in one plane and would cut into each other.
	 */
	static void ball(PoseStack.Pose pose, VertexConsumer b, Vector3f c, Vector3f x, Vector3f y, int middle, float[] radius, int[] color) {
		int n = 18;
		for (int i = 0; i < n; i++) {
			double a0 = i * Math.PI * 2 / n;
			double a1 = (i + 1) * Math.PI * 2 / n;
			Vector3f in0 = c;
			Vector3f in1 = c;
			int inner = middle;
			for (int ring = 0; ring < radius.length; ring++) {
				Vector3f out0 = GlowGeo.around(c, x, y, radius[ring], a0);
				Vector3f out1 = GlowGeo.around(c, x, y, radius[ring], a1);
				GlowGeo.quad(pose, b, in0, out0, out1, in1, inner, color[ring], color[ring], inner);
				in0 = out0;
				in1 = out1;
				inner = color[ring];
			}
		}
	}

	/** {@code c} moved towards you (or away, below 0), so things round one point are drawn in order. */
	static Vector3f nearer(Vector3f c, float by) {
		float far = c.length();
		return far < 1e-3f ? new Vector3f(c) : new Vector3f(c).mul(Math.max(0.2f, (far - by) / far));
	}

	/** A little four-pointed star that faces you. */
	static void star(PoseStack.Pose pose, VertexConsumer b, Vector3f c, Vector3f[] axes, float size, int color) {
		int rim = color & 0xFFFFFF;
		for (int i = 0; i < 2; i++) {
			Vector3f along = new Vector3f(axes[i]).mul(size);
			Vector3f side = new Vector3f(axes[1 - i]).mul(size * 0.17f);
			GlowGeo.quad(pose, b, new Vector3f(c).add(along), new Vector3f(c).add(side), new Vector3f(c).sub(along), new Vector3f(c).sub(side), rim, color, rim, color);
		}
	}

	/** Where you left: your outline in slices of light, and a ring that falls in on it. */
	private static void left(PoseStack.Pose pose, VertexConsumer b, Vector3f at, float k, int col, long seed) {
		boolean still = VoidComfort.still();
		float fade = (1 - k) * (1 - k);
		int bright = Colors.lerp(col, 0xFFFFFFFF, 0.55f);
		float pull = still ? 1 : 1 - k * k;
		Vector3f mid = new Vector3f(at).add(0, 0.95f, 0);
		for (int i = 0; i < 12; i++) {
			float u = (i + 0.5f) / 12;
			float y = u * 1.8f;
			float w = u > 0.78f ? 0.22f : u > 0.4f ? 0.34f : 0.2f;
			Vector3f c = new Vector3f(mid).add(0, (y - 0.95f) * (0.35f + 0.65f * pull), 0);
			GlowGeo.arc(pose, b, c, X, Z, w * pull, 0.05f, 0, Math.PI * 2, Colors.withAlpha(bright, 0.75f * fade));
			GlowGeo.disc(pose, b, c, X, Z, w * 1.3f * pull, Colors.withAlpha(col, 0.22f * fade), 12);
		}
		float in = still ? 0.9f : 1.7f * (1 - k) * (1 - k) + 0.04f;
		float a = Math.min(1, k * 8) * (1 - k * k);
		GlowGeo.arc(pose, b, mid, X, Z, in, 0.06f, 0, Math.PI * 2, Colors.withAlpha(bright, 0.95f * a));
		GlowGeo.arc(pose, b, mid, X, Z, in * 1.25f, 0.2f, 0, Math.PI * 2, Colors.withAlpha(col, 0.28f * a));
		Vector3f[] axes = GlowGeo.facing(mid);
		GlowGeo.arc(pose, b, mid, axes[0], axes[1], in * 0.85f, 0.035f, 0, Math.PI * 2, Colors.withAlpha(col, 0.7f * a));
		if (!still) {
			Random random = new Random(seed);
			for (int i = 0; i < VoidComfort.count(14); i++) {
				double angle = random.nextDouble() * Math.PI * 2;
				float y = (random.nextFloat() - 0.5f) * 1.5f;
				float d = in * (1 + random.nextFloat() * 0.6f);
				Vector3f p = GlowGeo.around(new Vector3f(mid).add(0, y * pull, 0), X, Z, d, angle + k * 2.5);
				Vector3f q = GlowGeo.around(new Vector3f(mid).add(0, y * pull, 0), X, Z, d + 0.3f, angle + k * 2.5 - 0.15);
				GlowGeo.line(pose, b, p, q, 0.025f, Colors.withAlpha(bright, a), Colors.withAlpha(col, 0));
			}
		}
	}

	/** Where you landed: light bursting out low over the ground and up in streaks. */
	private static void arrived(PoseStack.Pose pose, VertexConsumer b, Vector3f at, float k, int col, long seed) {
		boolean still = VoidComfort.still();
		float soft = VoidComfort.calm() ? 0.5f : 1;
		float fade = (1 - k) * (1 - k) * soft;
		int bright = Colors.lerp(col, 0xFFFFFFFF, 0.6f);
		Vector3f c = new Vector3f(at).add(0, 0.06f, 0);
		float r = still ? 1.2f : 0.2f + 2.3f * out(k);
		GlowGeo.arc(pose, b, c, X, Z, r, 0.05f + 0.1f * (1 - k), 0, Math.PI * 2, Colors.withAlpha(bright, 0.9f * fade));
		GlowGeo.arc(pose, b, c, X, Z, r * 0.66f, 0.04f, 0, Math.PI * 2, Colors.withAlpha(col, 0.6f * fade));
		GlowGeo.disc(pose, b, c, X, Z, 0.5f + r * 0.7f, Colors.withAlpha(col, 0.4f * fade));
		Random random = new Random(seed);
		for (int i = 0; i < VoidComfort.count(16); i++) {
			double a = random.nextDouble() * Math.PI * 2;
			float d = (still ? 0.7f : 0.25f + (1.1f + random.nextFloat()) * out(k));
			float y = still ? 0.4f : (0.4f + random.nextFloat() * 1.5f) * out(k);
			float len = 0.35f * (1 - k) + 0.05f;
			Vector3f p = GlowGeo.around(new Vector3f(c).add(0, y, 0), X, Z, d, a);
			GlowGeo.line(pose, b, p, GlowGeo.around(new Vector3f(c).add(0, y - len * 0.8f, 0), X, Z, d - len, a), 0.035f, Colors.withAlpha(bright, fade), Colors.withAlpha(col, 0));
		}
	}
}
