package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.cosmetics.Geo;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.part.HitPreview;
import dev.mordo.kairo.part.PartHooks;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.FlashState;
import dev.mordo.kairo.render.KineticNumbers;
import dev.mordo.kairo.render.LightParticles;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.VoidActionFx;
import dev.mordo.kairo.render.VoidWorldFx;
import dev.mordo.kairo.render.WorldFx;
import dev.mordo.kairo.render.font.Fonts;
import dev.mordo.kairo.render.font.Typeface;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Hit effects, hit feel, damage numbers and kills on a {@link DummyScene}, drawn by the world's code inside a
 * {@link PreviewWorld}. The combat part (if installed) adds its hit bursts and kill effects through
 * {@link PartHooks#HIT_PREVIEWS}.
 */
public final class VoidDummyPreview implements DummyScene.Effects {
	private static final float FLASH_LIFE = 0.16f;

	private final PreviewShow show;
	private final PreviewWorld at = new PreviewWorld();
	private final List<HitPreview> parts = new ArrayList<>();
	private final KineticNumbers.Preview markers = new KineticNumbers.Preview();
	private final List<float[]> simple = new ArrayList<>(); // {time, amount, crit}
	private final Random random = new Random();
	private Vec3 feet = Vec3.ZERO;
	private float clock;
	private float tickTime;
	private float edgeFlashAt = -10;

	public VoidDummyPreview(PreviewShow show) {
		this.show = show;
		for (var make : PartHooks.HIT_PREVIEWS) {
			parts.add(make.get());
		}
		VoidSettings s = VoidSettings.INSTANCE;
		GameVisuals v = GameVisuals.INSTANCE;
		hideUnlessMine(v.hitBurst, GameVisuals.HitBurst.NONE);
		hideUnlessMine(s.particleBoost, 1.0);
		hideUnlessMine(s.hitImpact, VoidSettings.HitImpact.NONE);
		hideUnlessMine(s.hitEcho, false);
		hideUnlessMine(s.targetFlash, false);
		hideUnlessMine(s.hitStop, false);
		hideUnlessMine(v.hitFlash, false);
		hideUnlessMine(s.hitColor, false);
		hideUnlessMine(v.damageNumbers, false);
		hideUnlessMine(v.killEffect, GameVisuals.KillEffect.NONE);
	}

	private <T> void hideUnlessMine(dev.mordo.kairo.core.settings.Setting<T> setting, T off) {
		if (!show.has(setting)) {
			show.hide(setting, off);
		}
	}

	@Override
	public void dummy(LivingEntityRenderState state, float sinceHit, Runnable draw) {
		show.during(() -> {
			if (VoidSettings.INSTANCE.targetFlash.get() && !WorldFx.calm() && sinceHit >= 0 && sinceHit < FLASH_LIFE) {
				float k = 1 - sinceHit / FLASH_LIFE;
				((FlashState) state).kairo$setFlash(k * k);
				if (k * k > 0.05f) {
					state.hasRedOverlay = false;
				}
			}
			draw.run();
		});
	}

	@Override
	public void hit(Vec3 feet, Vec3 point, Vec3 towards, float height, float width, float damage, boolean crit) {
		this.feet = feet;
		show.during(() -> at.within(() -> {
			VoidSettings s = VoidSettings.INSTANCE;
			GameVisuals v = GameVisuals.INSTANCE;
			Vec3 hitAt = feet.add(point);
			VoidWorldFx.onHit(hitAt, height, crit);
			VoidActionFx.onHit(feet, width, height, new Vec3(-towards.x, 0, -towards.z).normalize());
			for (HitPreview p : parts) {
				p.hit(feet.add(point.x, point.y, point.z).add(towards.scale(0.1)), height, crit);
			}
			if (crit) {
				// Minecraft's crit sparks, and more of them with Crit sparks.
				int n = 10 * Math.max(1, Math.round(s.particleBoost.floatValue()));
				for (int i = 0; i < n; i++) {
					LightParticles.add(null, i % 3 == 0 ? ParticleTypes.ENCHANTED_HIT : ParticleTypes.CRIT, hitAt.x, hitAt.y + random.nextGaussian() * 0.3,
						hitAt.z + random.nextGaussian() * 0.3, -random.nextDouble() * 0.4, random.nextDouble() * 0.3, random.nextGaussian() * 0.25);
				}
			}
			if (v.hitFlash.get()) {
				edgeFlashAt = clock;
			}
			if (v.damageNumbers.get()) {
				if (s.kineticNumbers.get()) {
					markers.add(this, () -> this.feet, height, damage, crit);
				} else {
					simple.add(new float[] {clock, damage, crit ? 1 : 0});
				}
			}
		}));
	}

	@Override
	public void killed(Vec3 feet, float height) {
		show.during(() -> at.within(() -> {
			for (HitPreview p : parts) {
				p.kill(feet, height);
			}
		}));
	}

	@Override
	public float hold(boolean crit) {
		float[] hold = {0};
		show.during(() -> {
			VoidSettings s = VoidSettings.INSTANCE;
			if (s.hitStop.get()) {
				hold[0] = s.hitStopLength.floatValue() / 1000f * (crit ? 1.4f : 1);
			}
		});
		return hold[0];
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float dt) {
		clock += dt;
		collector.submitCustomGeometry(pose, Geo.glowType(), (p, b) -> show.during(() -> at.within(() -> {
			tickTime += dt;
			while (tickTime >= 0.05f) {
				tickTime -= 0.05f;
				for (HitPreview part : parts) {
					part.tick();
				}
			}
			Vector3f you = new Vector3f((float) (2 - cam.x), (float) -cam.y, (float) -cam.z);
			VoidWorldFx.draw(p, b, cam, you, VoidWorldFx.now(), VoidSettings.INSTANCE, true, false, 1, null, null, null, dt);
		})));
	}

	@Override
	public void overlay(GuiGraphicsExtractor g, PreviewScene.Projector projector, float x, float y, float w, float h) {
		show.during(() -> {
			// Edge flash: the picture's edges light up in your colour.
			float since = clock - edgeFlashAt;
			if (since >= 0 && since < 0.6f) {
				float k = (float) Math.exp(-since / 0.2f) * (WorldFx.calm() ? 0.3f : 1);
				int c = Theme.accent() | 0xFF000000;
				float edge = Math.min(w, h) * 0.16f;
				Shapes.gradientRectH(g, x, y, edge, h, 0, Colors.withAlpha(c, 0.55f * k), Colors.withAlpha(c, 0));
				Shapes.gradientRectH(g, x + w - edge, y, edge, h, 0, Colors.withAlpha(c, 0), Colors.withAlpha(c, 0.55f * k));
			}
			markers.draw(g, pos -> projector.project(pos));
			// Simple numbers: rise and fade.
			simple.removeIf(n -> clock - n[0] > 1.0f);
			for (float[] n : simple) {
				float age = clock - n[0];
				float[] p = projector.project(feet.add(0, 2.2 + age * 0.6, 0));
				if (p != null) {
					String text = n[1] == Math.floor(n[1]) ? String.valueOf((int) n[1]) : String.valueOf(n[1]);
					int color = n[2] > 0 ? 0xFFFFD25A : 0xFFFF5A5A;
					Fonts.draw(g, Typeface.OUTFIT_BOLD, text, p[0], p[1], 11, Colors.withAlpha(color, 1 - age), Fonts.Align.CENTER, 0, true);
				}
			}
		});
	}

	@Override
	public void reset() {
		at.clear();
		markers.clear();
		simple.clear();
		for (HitPreview p : parts) {
			p.reset();
		}
		clock = 0;
		edgeFlashAt = -10;
	}
}
