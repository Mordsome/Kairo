package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.cosmetics.Geo;
import dev.mordo.kairo.mods.TotemPops;
import dev.mordo.kairo.render.LightParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * A totem popping, as you see it: the totem flying up at you and back (Minecraft's own curve and turns, with Totem Pops'
 * size and length, and Totem Changer's look) and the burst of totem particles round you. In view space, so the camera
 * stays put; the picture has no perspective, so the totem is scaled by how near it comes instead.
 */
public final class TotemScene implements PreviewScene {
	private static final float EVERY = 2.6f;
	private static final ItemStack TOTEM = new ItemStack(Items.TOTEM_OF_UNDYING);

	private final ItemStackRenderState item = new ItemStackRenderState();
	private final LightParticles.Pool particles = new LightParticles.Pool();
	private final Random random = new Random();
	private int pops = -1;
	private float lastTime = -1;
	private float emitFor;

	@Override
	public boolean turns() {
		return false;
	}

	@Override
	public float[] view() {
		return new float[] {0, 0};
	}

	@Override
	public com.mojang.blaze3d.platform.Lighting.Entry lighting() {
		return com.mojang.blaze3d.platform.Lighting.Entry.ITEMS_3D;
	}

	@Override
	public Vec3 target() {
		return new Vec3(0, 0, -2);
	}

	@Override
	public float span() {
		return 3.2f;
	}

	@Override
	public void reset() {
		pops = -1;
		lastTime = -1;
		emitFor = 0;
		particles.clear();
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float time) {
		TotemPops mod = ModuleManager.get(TotemPops.class);
		float dt = lastTime < 0 ? 0 : Math.clamp(time - lastTime, 0, 0.1f);
		lastTime = time;
		int n = (int) (time / EVERY);
		float since = time - n * EVERY;
		if (n != pops) {
			pops = n;
			// Minecraft's totem particles run for 30 ticks; Totem Pops thins them.
			emitFor = 1.5f;
		}
		if (emitFor > 0) {
			emitFor -= dt;
			LightParticles.Pool old = LightParticles.current();
			LightParticles.use(particles);
			try {
				int count = Math.round(dt * 40 * mod.particleAmount());
				for (int i = 0; i < count; i++) {
					double a = random.nextDouble() * Math.PI * 2;
					double r = 1.2 + random.nextDouble() * 0.8;
					LightParticles.add(null, ParticleTypes.TOTEM_OF_UNDYING, Math.cos(a) * r, -1.4 + random.nextDouble() * 0.4, -2.2 + Math.sin(a) * 0.6,
						random.nextGaussian() * 0.05, 0.25 + random.nextDouble() * 0.2, random.nextGaussian() * 0.05);
				}
			} finally {
				LightParticles.use(old);
			}
		}

		// Minecraft's item activation curve (ScreenEffectRenderer), 40 ticks long, made shorter by Totem Pops.
		float duration = mod.duration();
		float progress = since * 20 / 40f;
		progress = duration >= 0.999f ? progress : 1 - (1 - progress) / duration;
		if (progress >= 0 && progress < 1) {
			float sq = progress * progress;
			float cube = progress * sq;
			float curve = 10.25f * cube * sq - 24.95f * sq * sq + 25.5f * cube - 13.8f * sq + 4.0f * progress;
			float angle = curve * (float) Math.PI;
			float z = -10 + 9 * Mth.sin(angle);
			pose.pushPose();
			pose.translate((float) -cam.x, (float) -cam.y, (float) -cam.z);
			pose.translate(0, -0.1f, -2);
			// As big as it would look at that distance (Minecraft draws it in perspective).
			float near = 1.6f / -z;
			pose.scale(near, near, near);
			pose.scale(0.8f, 0.8f, 0.8f);
			float s = mod.scale();
			pose.scale(s, s, s);
			pose.rotate(Axis.YP.rotationDegrees(900 * Mth.abs(Mth.sin(angle))));
			pose.rotate(Axis.XP.rotationDegrees(6 * Mth.cos(progress * 8)));
			pose.rotate(Axis.ZP.rotationDegrees(6 * Mth.cos(progress * 8)));
			Minecraft mc = Minecraft.getInstance();
			mc.getItemModelResolver().updateForTopItem(item, TOTEM, ItemDisplayContext.FIXED, mc.level, null, 0);
			item.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
		collector.submitCustomGeometry(pose, Geo.glowType(), (p, b) -> particles.draw(p, b, cam));
	}
}
