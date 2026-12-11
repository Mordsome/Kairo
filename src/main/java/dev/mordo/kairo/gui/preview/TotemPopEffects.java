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
 * Your player popping a totem, every few seconds: the totem bursts up out of you and spins away (Totem Pops' size and
 * length, Totem Changer's look) in a cloud of totem particles, as other players see it.
 */
public final class TotemPopEffects implements PlayerScene.Effects {
	private static final float EVERY = 2.6f;
	private static ItemStack totem;

	private final ItemStackRenderState item = new ItemStackRenderState();
	private final LightParticles.Pool particles = new LightParticles.Pool();
	private final Random random = new Random();
	private int pops = -1;
	private float lastTime = -1;
	private float emitFor;

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, PlayerScene.Runner runner) {
		TotemPops mod = ModuleManager.get(TotemPops.class);
		float time = runner.time();
		float dt = lastTime < 0 ? 0 : Math.clamp(time - lastTime, 0, 0.1f);
		lastTime = time;
		int n = (int) (time / EVERY);
		float since = time - n * EVERY;
		if (n != pops) {
			pops = n;
			emitFor = 1.2f;
		}
		Vec3 feet = runner.feet();
		if (emitFor > 0) {
			emitFor -= dt;
			LightParticles.Pool old = LightParticles.current();
			LightParticles.use(particles);
			try {
				int count = Math.round(dt * 60 * mod.particleAmount());
				for (int i = 0; i < count; i++) {
					double a = random.nextDouble() * Math.PI * 2;
					double r = 0.3 + random.nextDouble() * 0.3;
					LightParticles.add(null, ParticleTypes.TOTEM_OF_UNDYING, feet.x + Math.cos(a) * r, feet.y + 0.4 + random.nextDouble() * 1.2,
						feet.z + Math.sin(a) * r, Math.cos(a) * 0.12, 0.12 + random.nextDouble() * 0.2, Math.sin(a) * 0.12);
				}
			} finally {
				LightParticles.use(old);
			}
		}
		// The totem: up out of the chest and spinning, over Totem Pops' length.
		float length = 1.2f * Math.max(0.2f, mod.duration());
		float k = since / length;
		if (k >= 0 && k < 1) {
			float ease = 1 - (1 - k) * (1 - k);
			float size = 0.75f * mod.scale() * Mth.sin((float) Math.PI * Math.min(1, k * 1.6f));
			pose.pushPose();
			pose.translate((float) (feet.x - cam.x), (float) (feet.y + 1.1 + ease * 1.1 - cam.y), (float) (feet.z - cam.z));
			pose.rotate(Axis.YP.rotationDegrees(720 * ease));
			pose.scale(size, size, size);
			Minecraft mc = Minecraft.getInstance();
			if (totem == null) {
				if (!PreviewRenderer.itemsReady()) {
					pose.popPose();
					return;
				}
				totem = new ItemStack(Items.TOTEM_OF_UNDYING);
			}
			mc.getItemModelResolver().updateForTopItem(item, totem, ItemDisplayContext.FIXED, mc.level, null, 0);
			item.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
		collector.submitCustomGeometry(pose, Geo.glowType(), (p, b) -> particles.draw(p, b, cam));
	}

	@Override
	public void reset() {
		pops = -1;
		lastTime = -1;
		emitFor = 0;
		particles.clear();
	}
}
