package dev.mordo.kairo.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.mordo.kairo.core.VoidSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** XP glow: experience orbs as soft lights or little stars with a short trail, in Minecraft's green-gold. */
public final class XpGlow {
	private static final Vector3f X = new Vector3f(1, 0, 0);
	private static final Vector3f Y = new Vector3f(0, 1, 0);

	private XpGlow() {
	}

	public static boolean on() {
		return Visuals.on() && VoidSettings.INSTANCE.xpStyle.get() != VoidSettings.XpStyle.VANILLA;
	}

	/** One orb: {@code icon} 0..10 is how much it's worth, {@code motion} how it moves (blocks a tick). */
	public static void submit(int icon, float age, Vec3 motion, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		boolean stars = VoidSettings.INSTANCE.xpStyle.get() == VoidSettings.XpStyle.STARS;
		boolean trail = !VoidComfort.pvp();
		float worth = Math.clamp(icon / 10f, 0, 1);
		float size = 0.1f + 0.11f * worth;
		float turn = VoidComfort.still() ? 0.4f : age * 0.07f;
		float pulse = 0.5f + 0.5f * (float) Math.sin(age * 0.25);
		int green = Colors.lerp(0xFF7BEA3A, 0xFFE9F25A, 0.25f + 0.5f * pulse);
		int gold = 0xFFFFE98A;
		poseStack.pushPose();
		poseStack.translate(0, 0.13f, 0);
		if (trail && motion.lengthSqr() > 4e-4) {
			float len = (float) Math.min(0.9, motion.length() * 4.5);
			Vec3 back = motion.normalize().scale(-len);
			Vector3f end = new Vector3f((float) back.x, (float) back.y, (float) back.z);
			// Flat towards the camera: the line's side is across both the way it flies and the way you look.
			Vector3f look = new Vector3f(0, 0, 1).rotate(new Quaternionf(camera.orientation));
			Vector3f side = new Vector3f(end).cross(look);
			if (side.lengthSquared() > 1e-8f) {
				side.normalize(size * 0.5f);
				Vector3f from = new Vector3f(end).normalize(size * 0.5f);
				collector.submitCustomGeometry(poseStack, VoidGlow.type(), (pose, b) -> {
					int head = Colors.withAlpha(green, 0.6f);
					GlowGeo.quad(pose, b, new Vector3f(side).add(from), end, end, new Vector3f(side).negate().add(from), head, green & 0xFFFFFF, green & 0xFFFFFF, head);
				});
			}
		}
		poseStack.rotate(camera.orientation);
		collector.submitCustomGeometry(poseStack, VoidGlow.type(), (pose, b) -> {
			if (stars) {
				GlowGeo.disc(pose, b, new Vector3f(0, 0, -0.04f), X, Y, size * 2.3f, Colors.withAlpha(green, 0.36f + 0.1f * pulse), 14);
				star(pose, b, 0.01f, size * 1.35f, size * 0.55f, turn, Colors.withAlpha(gold, 0.98f), Colors.withAlpha(green, 0.9f));
				star(pose, b, 0.06f, size * 0.7f, size * 0.32f, turn, 0xF2FFFFFF, Colors.withAlpha(gold, 0.9f));
			} else {
				EventLights.ball(pose, b, new Vector3f(), X, Y, 0xFFFFFFF0, new float[] {size * 0.45f, size * 0.95f, size * 2.1f},
					new int[] {0xF8F8FFC8, Colors.withAlpha(green, 0.75f), green & 0xFFFFFF});
				// Two specks circling it.
				for (int i = 0; i < 2; i++) {
					double a = turn * 2 + i * Math.PI;
					Vector3f p = new Vector3f((float) Math.cos(a) * size * 1.6f, (float) Math.sin(a) * size * 0.9f, 0.05f);
					GlowGeo.disc(pose, b, p, X, Y, size * 0.32f, Colors.withAlpha(gold, 0.95f), 6);
				}
			}
		});
		poseStack.popPose();
	}

	/** A five-pointed star facing the camera. */
	private static void star(PoseStack.Pose pose, VertexConsumer b, float z, float out, float in, float turn, int middle, int tip) {
		Vector3f c = new Vector3f(0, 0, z);
		for (int i = 0; i < 5; i++) {
			double a = Math.PI / 2 + turn + i * Math.PI * 2 / 5;
			Vector3f p = new Vector3f((float) Math.cos(a) * out, (float) Math.sin(a) * out, z);
			Vector3f l = new Vector3f((float) Math.cos(a + Math.PI / 5) * in, (float) Math.sin(a + Math.PI / 5) * in, z);
			Vector3f r = new Vector3f((float) Math.cos(a - Math.PI / 5) * in, (float) Math.sin(a - Math.PI / 5) * in, z);
			GlowGeo.quad(pose, b, c, r, p, l, middle, middle, tip, middle);
		}
	}

	/** You picked up {@code e}. */
	public static void collected(Entity e) {
		if (e instanceof ExperienceOrb && on()) {
			VoidActionFx.WORLD.events.sparkle(e.position().add(0, 0.15, 0));
		}
	}

	/** Your level changed from {@code before} to {@code now}. */
	public static void level(int before, int now) {
		var player = Minecraft.getInstance().player;
		// Not when you join or respawn: the server tells you your level then too.
		if (now > before && player != null && player.tickCount > 40 && Visuals.on() && VoidSettings.INSTANCE.xpLevelRing.isOn()) {
			VoidActionFx.WORLD.events.levelUp(player.position());
		}
	}
}
