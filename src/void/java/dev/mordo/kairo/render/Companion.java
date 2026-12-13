package dev.mordo.kairo.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.mordo.kairo.core.VoidSettings;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Companion: a small light that keeps by your right shoulder, a moment behind you. Only you see it. */
public final class Companion {
	private static final float PULSE = 0.45f;
	private static final float GOLD = 2.6f;
	private @Nullable Vec3 at;
	private Vec3 speed = Vec3.ZERO;
	private long pulseAt;
	private long goldAt;

	public static boolean on() {
		return VoidSettings.INSTANCE.companion.get() != VoidSettings.CompanionStyle.NONE && !VoidComfort.pvp();
	}

	/** Your hit landed. */
	public void pulse() {
		pulseAt = System.nanoTime();
	}

	/** A totem saved you. */
	public void gold() {
		goldAt = System.nanoTime();
	}

	public void clear() {
		at = null;
		speed = Vec3.ZERO;
		pulseAt = goldAt = 0;
	}

	/** Follows you: {@code firstPerson} keeps it ahead at the side, where you can see it. */
	public void follow(Vec3 feet, float yaw, boolean firstPerson, float t, float dt) {
		Vec3 ahead = Vec3.directionFromRotation(0, yaw);
		Vec3 right = new Vec3(-ahead.z, 0, ahead.x);
		boolean still = VoidComfort.still();
		double drift = still ? 0 : Math.sin(t * 0.7) * 0.16;
		Vec3 want = feet.add(right.scale(firstPerson ? 1.25 : 0.78)).add(ahead.scale((firstPerson ? 1.9 : -0.12) + drift))
			.add(0, (firstPerson ? 1.72 : 1.68) + (still ? 0 : Math.sin(t * 1.5) * 0.07), 0);
		if (at == null || at.distanceToSqr(want) > 64) {
			at = want;
			speed = Vec3.ZERO;
			return;
		}
		Vec3 before = at;
		at = at.lerp(want, 1 - Math.exp(-dt * (firstPerson ? 12 : 8)));
		if (dt > 1e-4f) {
			speed = speed.lerp(at.subtract(before).scale(1 / dt), Math.min(1, dt * 8));
		}
	}

	private static float age(long since) {
		return since == 0 ? 100 : (System.nanoTime() - since) / 1e9f;
	}

	public void draw(PoseStack.Pose pose, VertexConsumer b, Vec3 cam, float t) {
		if (at == null) {
			return;
		}
		VoidSettings s = VoidSettings.INSTANCE;
		boolean still = VoidComfort.still();
		Vector3f c = new Vector3f((float) (at.x - cam.x), (float) (at.y - cam.y), (float) (at.z - cam.z));
		float pulse = VoidComfort.calm() ? 0 : Math.max(0, 1 - age(pulseAt) / PULSE);
		float gold = Math.clamp(GOLD - age(goldAt), 0, 1);
		int col = Colors.lerp(VoidColors.color(s.companionColor.get(), 0.3f, t), 0xFFFFC93C, gold);
		int bright = Colors.lerp(col, 0xFFFFFFFF, 0.65f);
		float size = s.companionSize.floatValue() * (1 + 0.35f * pulse * pulse + 0.15f * gold);
		Vector3f[] axes = GlowGeo.facing(c);
		float turn = still ? 0.6f : t;
		if (s.companion.get() == VoidSettings.CompanionStyle.ORB) {
			float halo = 0.34f + 0.3f * pulse;
			EventLights.ball(pose, b, c, axes[0], axes[1], 0xFFFFFFFF, new float[] {0.085f * size, 0.135f * size, 0.37f * size},
				new int[] {Colors.withAlpha(Colors.lerp(bright, 0xFFFFFFFF, 0.5f), 1), Colors.withAlpha(col, 0.5f + halo * 0.5f), col & 0xFFFFFF});
		} else {
			GlowGeo.disc(pose, b, EventLights.nearer(c, -0.3f * size), axes[0], axes[1], 0.4f * size, Colors.withAlpha(col, 0.34f + 0.3f * pulse), 18);
		}
		switch (s.companion.get()) {
			case ORB -> orb(pose, b, c, axes, size, turn, col, bright);
			case CRYSTAL -> crystal(pose, b, c, axes, size, turn, col, bright);
			case WISP -> wisp(pose, b, c, axes, size, turn, col, bright);
			case NONE -> {
			}
		}
		if (pulse > 0) {
			float k = 1 - pulse;
			GlowGeo.arc(pose, b, c, axes[0], axes[1], (0.16f + 0.42f * (1 - pulse * pulse)) * size, 0.025f * size, 0, Math.PI * 2, Colors.withAlpha(bright, 0.8f * (1 - k) * (1 - k)));
		}
	}

	/** A round light with two thin rings turning round it. */
	private static void orb(PoseStack.Pose pose, VertexConsumer b, Vector3f c, Vector3f[] axes, float size, float t, int col, int bright) {
		for (int i = 0; i < 2; i++) {
			Vector3f x = new Vector3f(1, 0, 0).rotateZ(0.5f - i).rotateY(t * (0.9f - 0.3f * i));
			Vector3f z = new Vector3f(0, 0, 1).rotateX(0.35f + i * 0.7f).rotateZ(0.5f - i).rotateY(t * (0.9f - 0.3f * i));
			float r = (0.19f + 0.045f * i) * size;
			GlowGeo.arc(pose, b, c, x, z, r, 0.011f * size, 0, Math.PI * 2, Colors.withAlpha(bright, 0.75f - 0.25f * i));
			Vector3f bead = GlowGeo.around(c, x, z, r, t * (1.7 + i));
			GlowGeo.disc(pose, b, bead, axes[0], axes[1], 0.032f * size, Colors.withAlpha(bright, 1), 8);
		}
	}

	/** A cut crystal turning slowly, with three splinters round it. */
	private static void crystal(PoseStack.Pose pose, VertexConsumer b, Vector3f c, Vector3f[] axes, float size, float t, int col, int bright) {
		float h = 0.17f * size;
		float w = 0.095f * size;
		Vector3f top = new Vector3f(c).add(0, h, 0);
		Vector3f low = new Vector3f(c).add(0, -h, 0);
		for (int i = 0; i < 4; i++) {
			double a = t * 0.8 + i * Math.PI / 2;
			Vector3f p = new Vector3f(c).add((float) Math.cos(a) * w, 0, (float) Math.sin(a) * w);
			Vector3f q = new Vector3f(c).add((float) Math.cos(a + Math.PI / 2) * w, 0, (float) Math.sin(a + Math.PI / 2) * w);
			// Each face catches the light differently as it turns.
			float light = 0.5f + 0.5f * (float) Math.cos(a + Math.PI / 4 + 0.8);
			int face = Colors.withAlpha(Colors.lerp(Colors.lerp(col, 0xFF000000, 0.25f), bright, light), 0.88f);
			int under = Colors.withAlpha(Colors.lerp(Colors.lerp(col, 0xFF000000, 0.4f), bright, light * 0.6f), 0.88f);
			GlowGeo.quad(pose, b, top, p, q, top, Colors.withAlpha(bright, 0.95f), face, face, Colors.withAlpha(bright, 0.95f));
			GlowGeo.quad(pose, b, low, p, q, low, under, under, under, under);
		}
		for (int i = 0; i < 3; i++) {
			double a = -t * 0.9 + i * Math.PI * 2 / 3;
			Vector3f p = new Vector3f(c).add((float) Math.cos(a) * 0.23f * size, (float) Math.sin(a * 2) * 0.05f * size, (float) Math.sin(a) * 0.23f * size);
			EventLights.shard(pose, b, p, 0.024f * size, (float) a, 0, col, 1);
		}
	}

	/** A little flame of light that leans back when you move. */
	private void wisp(PoseStack.Pose pose, VertexConsumer b, Vector3f c, Vector3f[] axes, float size, float t, int col, int bright) {
		Vector3f lean = new Vector3f((float) -speed.x, (float) -speed.y, (float) -speed.z).mul(0.035f);
		if (lean.length() > 0.3f) {
			lean.normalize(0.3f);
		}
		int n = 9;
		for (int i = n - 1; i >= 0; i--) {
			float u = i / (float) (n - 1);
			float sway = (float) Math.sin(t * 3.2 - u * 3.4) * 0.05f * u;
			Vector3f p = new Vector3f(c).add(new Vector3f(lean).mul(u * 1.4f * size)).add(new Vector3f(axes[0]).mul(sway * size)).add(0, (0.34f * u - 0.04f) * size, 0);
			float r = 0.135f * (1 - u * 0.86f) * size;
			p = EventLights.nearer(p, (n - i) * 0.012f);
			EventLights.ball(pose, b, p, axes[0], axes[1], Colors.withAlpha(Colors.lerp(i == 0 ? 0xFFFFFFFF : bright, col, u), 0.9f * (1 - 0.6f * u)),
				new float[] {r * 0.75f, r * 1.6f}, new int[] {Colors.withAlpha(Colors.lerp(bright, col, 0.3f + 0.7f * u), 0.62f * (1 - 0.6f * u)), col & 0xFFFFFF});
		}
		for (int i = 0; i < 3; i++) {
			float k = (t * 0.45f + i / 3f) % 1;
			Vector3f p = new Vector3f(c).add((float) Math.sin(i * 2.1 + t) * 0.12f * size, (0.1f + 0.5f * k) * size, (float) Math.cos(i * 2.1 + t) * 0.12f * size);
			EventLights.star(pose, b, p, axes, 0.045f * size * (1 - k), Colors.withAlpha(bright, (float) Math.sin(k * Math.PI)));
		}
	}
}
