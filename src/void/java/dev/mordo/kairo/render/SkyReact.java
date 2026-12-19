package dev.mordo.kairo.render;

import com.mojang.blaze3d.buffers.Std140Builder;
import dev.mordo.kairo.core.VoidSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * Reactive sky: your kills send a ripple of light across the sky from where they happened, and your totem pops light
 * it gold for a moment. Only your own, and drawn by the sky pass ({@link VoidSky}). With Reduce motion the sky glows
 * softly instead of rippling; in PvP mode it's fainter.
 */
public final class SkyReact {
	static final int RIPPLES = 3;
	private static final float RIPPLE_LIFE = 2.6f;
	private static final float TOTEM_LIFE = 2.4f;

	private record Ripple(Vec3 dir, long start) {
	}

	private static final Ripple[] ALIVE = new Ripple[RIPPLES];
	private static int next;
	private static long totem;
	/** For the picture test: the age everything is drawn at (seconds), or below 0 for the real one. */
	public static float testAge = -1;

	private SkyReact() {
	}

	private static float age(long start) {
		return testAge >= 0 ? testAge : (System.nanoTime() - start) / 1e9f;
	}

	/** You got a kill at {@code at}. */
	public static void kill(Vec3 at) {
		if (Visuals.on() && VoidSettings.INSTANCE.skyKillRipple.isOn()) {
			ripple(at.subtract(Minecraft.getInstance().gameRenderer.mainCamera().position()));
		}
	}

	private static void ripple(Vec3 towards) {
		// It starts low in the sky, over where it happened.
		Vec3 flat = new Vec3(towards.x, 0, towards.z);
		Vec3 dir = flat.lengthSqr() < 0.01 ? new Vec3(0, 1, 0) : flat.normalize().add(0, 0.12, 0).normalize();
		ALIVE[next] = new Ripple(dir, System.nanoTime());
		next = (next + 1) % RIPPLES;
	}

	/** Your totem saved you. */
	public static void totem() {
		if (Visuals.on() && VoidSettings.INSTANCE.skyTotemGlow.isOn()) {
			totem = System.nanoTime();
		}
	}

	/** Try it: a ripple from where you look, then the gold glow. */
	public static void sample() {
		VoidSettings s = VoidSettings.INSTANCE;
		var camera = Minecraft.getInstance().gameRenderer.mainCamera();
		if (s.skyKillRipple.isOn() || !s.skyTotemGlow.isOn()) {
			ripple(Vec3.directionFromRotation(0, camera.yRot()));
		}
		if (s.skyTotemGlow.isOn()) {
			totem = System.nanoTime() + (s.skyKillRipple.isOn() ? 1_400_000_000L : 0);
		}
	}

	static boolean active() {
		if (totem != 0 && age(totem) < TOTEM_LIFE) {
			return true;
		}
		for (Ripple r : ALIVE) {
			if (r != null && age(r.start()) < RIPPLE_LIFE) {
				return true;
			}
		}
		return false;
	}

	/** Four vectors for the sky shader: each ripple's direction and age (0..1, above 1: none), then colour, and the totem. */
	/**
	 * A sky preview's own: with {@code demo}, a ripple over where it looks ({@code yaw}), then the gold glow, every 5
	 * seconds (the parts that are on; both when neither is). Without, nothing. The world's ripples stay the world's.
	 */
	static void writePreview(Std140Builder b, boolean demo, float yaw) {
		VoidSettings s = VoidSettings.INSTANCE;
		boolean both = !s.skyKillRipple.isOn() && !s.skyTotemGlow.isOn();
		boolean ripple = demo && (both || s.skyKillRipple.isOn());
		boolean glow = demo && (both || s.skyTotemGlow.isOn());
		float t = testAge >= 0 ? testAge : (System.nanoTime() / 1_000_000L % 5000) / 1000f;
		Vec3 dir = Vec3.directionFromRotation(0, yaw).add(0, 0.12, 0).normalize();
		for (int i = 0; i < RIPPLES; i++) {
			float k = i == 0 && ripple ? t / RIPPLE_LIFE : 2;
			if (k > 1) {
				b.putVec4(0, 1, 0, 2);
			} else {
				b.putVec4((float) dir.x, (float) dir.y, (float) dir.z, k);
			}
		}
		int c = VoidColors.color(s.skyReactColor.get(), 0.3f, (System.nanoTime() / 1_000_000L % 3_600_000L) / 1000f);
		b.putVec4(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f, 1);
		float g = glow ? (t - (ripple ? 1.6f : 0)) / TOTEM_LIFE : 2;
		b.putVec4(g < 0 || g > 1 ? -1 : g, VoidComfort.still() ? 1 : 0, 0, 0);
	}

	static void write(Std140Builder b) {
		for (Ripple r : ALIVE) {
			float k = r == null ? 2 : age(r.start()) / RIPPLE_LIFE;
			if (k > 1) {
				b.putVec4(0, 1, 0, 2);
			} else {
				b.putVec4((float) r.dir().x, (float) r.dir().y, (float) r.dir().z, k);
			}
		}
		int c = VoidColors.color(VoidSettings.INSTANCE.skyReactColor.get(), 0.3f, (System.nanoTime() / 1_000_000L % 3_600_000L) / 1000f);
		float strength = (VoidComfort.pvp() ? 0.45f : 1) * (VoidComfort.calm() ? 0.55f : 1);
		b.putVec4(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f, strength);
		float t = totem == 0 ? 2 : age(totem) / TOTEM_LIFE;
		b.putVec4(t < 0 || t > 1 ? -1 : t, VoidComfort.still() ? 1 : 0, 0, 0);
	}
}
