package dev.mordo.kairo.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.mordo.kairo.core.VoidSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Elytra trails: light streaming from both wingtips, and a burst when a firework pushes you on. */
public final class ElytraTrails {
	/** Both wingtips at one moment. {@code gap}: the trail starts again here. */
	private record Tip(Vec3 left, Vec3 right, long time, float strength, boolean gap) {
	}

	private record Boost(Vec3 at, Vec3 dir, long start) {
	}

	private static final float BOOST_LIFE = 0.7f;
	private final Map<Integer, Deque<Tip>> trails = new HashMap<>();
	private final List<Boost> boosts = new ArrayList<>();
	private static int lastRocket = -1;

	public static boolean on() {
		return Visuals.on() && VoidSettings.INSTANCE.elytraTrail.get() != VoidSettings.ElytraTrail.NONE;
	}

	/** Everyone gliding near you this frame (only you with "Only me"). */
	public void world(Minecraft mc, float partial) {
		if (!on() || mc.level == null || mc.player == null) {
			trails.clear();
			boosts.clear();
			return;
		}
		boolean onlyMe = VoidSettings.INSTANCE.elytraOnlyMe.isOn();
		for (Player p : mc.level.players()) {
			if (p != mc.player && (onlyMe || p.distanceToSqr(mc.player) > 128 * 128)) {
				continue;
			}
			if (p.isFallFlying() && !p.isInvisible() && !p.isSpectator()) {
				Vec3 moved = new Vec3(p.getX() - p.xo, p.getY() - p.yo, p.getZ() - p.zo);
				glide(p.getId(), p.getPosition(partial), p.getViewVector(partial), p.getFallFlyingTicks() + partial, moved.length());
			} else {
				rest(p.getId());
			}
		}
	}

	/** Every tick: a rocket that just started pushing someone gliding. */
	public static void tick(Minecraft mc) {
		if (!on() || mc.level == null || mc.player == null) {
			return;
		}
		boolean onlyMe = VoidSettings.INSTANCE.elytraOnlyMe.isOn();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof FireworkRocketEntity) || e.tickCount > 3 || e.getId() <= lastRocket) {
				continue;
			}
			LocalPlayer you = mc.player;
			for (Player p : mc.level.players()) {
				if ((p == you || !onlyMe) && p.isFallFlying() && p.distanceToSqr(e) < 16) {
					lastRocket = e.getId();
					VoidActionFx.WORLD.elytra.boost(p.position(), p.getLookAngle());
					break;
				}
			}
		}
	}

	/** Someone glides: {@code feet} and {@code look} this frame, {@code ticks} since they opened their wings, blocks a tick. */
	public void glide(int id, Vec3 feet, Vec3 look, float ticks, double speed) {
		Deque<Tip> trail = trails.computeIfAbsent(id, i -> new ArrayDeque<>());
		// The body lies along the way they look; the wings reach out at the shoulders.
		Vec3 side = new Vec3(-look.z, 0, look.x);
		side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
		Vec3 up = side.cross(look).normalize();
		float lie = Math.clamp(ticks * ticks / 100, 0, 1);
		Vec3 shoulders = feet.add(look.scale(0.62 * lie)).add(0, 1.3 * (1 - lie), 0).add(up.scale(0.5));
		float strength = (float) Math.clamp((speed - 0.25) / 0.9, 0.12, 1) * lie;
		Tip last = trail.peekLast();
		Tip next = new Tip(shoulders.subtract(side.scale(1.3)), shoulders.add(side.scale(1.3)), System.nanoTime(), strength, last == null || last.gap() && last.strength() == 0);
		if (last == null || last.left().distanceToSqr(next.left()) > 0.03 || last.right().distanceToSqr(next.right()) > 0.03) {
			trail.addLast(next);
		}
		while (trail.size() > 500) {
			trail.removeFirst();
		}
	}

	/** Not gliding (any more): what's there fades out, the next glide starts a new trail. */
	private void rest(int id) {
		Deque<Tip> trail = trails.get(id);
		if (trail == null) {
			return;
		}
		Tip last = trail.peekLast();
		if (last != null && !(last.gap() && last.strength() == 0)) {
			trail.addLast(new Tip(last.left(), last.right(), last.time(), 0, true));
		}
	}

	public void boost(Vec3 at, Vec3 dir) {
		if (!VoidComfort.calm() && boosts.size() < 8) {
			boosts.add(new Boost(at.add(dir.scale(0.5)), dir, System.nanoTime()));
		}
	}

	public void clear() {
		trails.clear();
		boosts.clear();
	}

	private static Vector3f rel(Vec3 p, Vec3 cam) {
		return new Vector3f((float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z));
	}

	public void draw(PoseStack.Pose pose, VertexConsumer b, Vec3 cam, float t) {
		if (trails.isEmpty() && boosts.isEmpty()) {
			return;
		}
		VoidSettings s = VoidSettings.INSTANCE;
		long now = System.nanoTime();
		float keep = s.elytraTrailLength.floatValue();
		float thin = VoidComfort.pvp() ? 0.45f : 1;
		for (Iterator<Deque<Tip>> it = trails.values().iterator(); it.hasNext(); ) {
			Deque<Tip> trail = it.next();
			while (!trail.isEmpty() && (now - trail.peekFirst().time()) / 1e9f > keep) {
				trail.removeFirst();
			}
			if (trail.isEmpty()) {
				it.remove();
				continue;
			}
			Tip prev = null;
			for (Tip tip : trail) {
				if (prev != null && !tip.gap() && !(prev.gap() && prev.strength() == 0)) {
					float a0 = 1 - Math.min(1, (now - prev.time()) / 1e9f / keep);
					float a1 = 1 - Math.min(1, (now - tip.time()) / 1e9f / keep);
					for (int side = 0; side < 2; side++) {
						Vec3 from = side == 0 ? prev.left() : prev.right();
						Vec3 to = side == 0 ? tip.left() : tip.right();
						piece(pose, b, s, rel(from, cam), rel(to, cam), a0, a1, prev.strength(), tip.strength(), thin, t, tip.time() + side);
					}
				}
				prev = tip;
			}
		}
		for (Iterator<Boost> it = boosts.iterator(); it.hasNext(); ) {
			Boost boost = it.next();
			float k = (now - boost.start()) / 1e9f / BOOST_LIFE;
			if (k > 1) {
				it.remove();
			} else {
				burst(pose, b, s, rel(boost.at(), cam), boost.dir(), k, thin, t, boost.start());
			}
		}
	}

	/** One piece of one wing's trail; {@code a}: 1 new, 0 gone. */
	private static void piece(PoseStack.Pose pose, VertexConsumer b, VoidSettings s, Vector3f from, Vector3f to, float a0, float a1, float s0, float s1,
							  float thin, float t, long seed) {
		int c0 = VoidColors.color(s.actionColor.get(), 1 - a0, t);
		int c1 = VoidColors.color(s.actionColor.get(), 1 - a1, t);
		switch (s.elytraTrail.get()) {
			case RIBBONS -> {
				int w0 = Colors.lerp(c0, 0xFFFFFFFF, 0.6f * a0);
				int w1 = Colors.lerp(c1, 0xFFFFFFFF, 0.6f * a1);
				GlowGeo.line(pose, b, from, to, (0.06f + 0.22f * a1) * thin, Colors.withAlpha(c0, 0.34f * a0 * s0), Colors.withAlpha(c1, 0.34f * a1 * s1));
				GlowGeo.line(pose, b, from, to, (0.015f + 0.05f * a1) * thin, Colors.withAlpha(w0, a0 * s0), Colors.withAlpha(w1, a1 * s1));
			}
			case CONTRAILS -> {
				// Thin and white at the wing, spreading into mist behind.
				int m0 = Colors.lerp(c0, 0xFFFFFFFF, 0.78f);
				int m1 = Colors.lerp(c1, 0xFFFFFFFF, 0.78f);
				float wide = 0.04f + 0.42f * (1 - a1);
				GlowGeo.line(pose, b, from, to, wide * thin, Colors.withAlpha(m0, 0.42f * a0 * s0), Colors.withAlpha(m1, 0.42f * a1 * s1));
				GlowGeo.line(pose, b, from, to, wide * 0.45f * thin, Colors.withAlpha(m0, 0.6f * a0 * a0 * s0), Colors.withAlpha(m1, 0.6f * a1 * a1 * s1));
			}
			case SPARKS -> {
				Random random = new Random(seed);
				int n = VoidComfort.count(3);
				for (int i = 0; i < n; i++) {
					float last = 0.35f + 0.65f * random.nextFloat();
					float k = (1 - a1) / last;
					Vector3f p = new Vector3f(from).lerp(to, random.nextFloat());
					p.add((random.nextFloat() - 0.5f) * 0.9f * k, (random.nextFloat() - 0.3f) * 0.5f * k - 0.55f * k * k, (random.nextFloat() - 0.5f) * 0.9f * k);
					float size = (0.05f + 0.09f * random.nextFloat()) * (float) Math.sqrt(thin);
					int col = Colors.lerp(c1, 0xFFFFFFFF, 0.25f + 0.5f * random.nextFloat());
					if (k < 1) {
						EventLights.star(pose, b, p, GlowGeo.facing(p), size * (1 - 0.5f * k), Colors.withAlpha(col, (1 - k) * s1));
					}
				}
				GlowGeo.line(pose, b, from, to, 0.03f * thin, Colors.withAlpha(c0, 0.5f * a0 * a0 * s0), Colors.withAlpha(c1, 0.5f * a1 * a1 * s1));
			}
			case NONE -> {
			}
		}
	}

	/** A firework's push: rings you fly out of and streaks thrown back. */
	private static void burst(PoseStack.Pose pose, VertexConsumer b, VoidSettings s, Vector3f c, Vec3 look, float k, float thin, float t, long seed) {
		Vector3f dir = new Vector3f((float) look.x, (float) look.y, (float) look.z);
		Vector3f x = new Vector3f(0, 1, 0).cross(dir);
		x = x.lengthSquared() < 1e-5f ? new Vector3f(1, 0, 0) : x.normalize();
		Vector3f y = new Vector3f(dir).cross(x).normalize();
		float out = 1 - (1 - k) * (1 - k) * (1 - k);
		float fade = (1 - k) * (1 - k) * (0.5f + 0.5f * thin);
		int col = VoidColors.color(s.actionColor.get(), 0.2f, t);
		int bright = Colors.lerp(col, 0xFFFFFFFF, 0.6f);
		boolean still = VoidComfort.still();
		for (int i = 0; i < 2; i++) {
			Vector3f at = new Vector3f(dir).mul(-0.7f * i).add(c);
			GlowGeo.arc(pose, b, at, x, y, still ? 1.2f : 0.35f + (2.1f - 0.7f * i) * out, (0.05f + 0.09f * (1 - k)) * thin, 0, Math.PI * 2,
				Colors.withAlpha(i == 0 ? bright : col, (i == 0 ? 0.9f : 0.6f) * fade));
		}
		Random random = new Random(seed);
		for (int i = 0; i < VoidComfort.count(14); i++) {
			double a = random.nextDouble() * Math.PI * 2;
			float r = 0.25f + (still ? 0.4f : random.nextFloat() * 1.2f * out);
			float back = still ? 0.5f : (0.4f + random.nextFloat() * 2.4f) * out;
			Vector3f p = GlowGeo.around(new Vector3f(dir).mul(-back).add(c), x, y, r, a);
			GlowGeo.line(pose, b, p, new Vector3f(dir).mul(-0.5f * (1 - k) - 0.1f).add(p), 0.04f * thin, Colors.withAlpha(bright, 0.9f * fade), Colors.withAlpha(col, 0));
		}
	}
}
