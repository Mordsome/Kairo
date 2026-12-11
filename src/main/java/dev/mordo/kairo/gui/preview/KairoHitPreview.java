package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.gui.Theme;
import dev.mordo.kairo.part.HitPreview;
import dev.mordo.kairo.part.PartHooks;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.cosmetics.Geo;
import dev.mordo.kairo.render.LightParticles;
import dev.mordo.kairo.render.Shapes;
import dev.mordo.kairo.render.WorldFx;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Hit effects on the practice zombie (Kairo): the combat part's own hit particles and kill effects (through
 * {@link PartHooks#HIT_PREVIEWS}), drawn as light in the preview's own pool, and the edge flash.
 */
public final class KairoHitPreview implements DummyScene.Effects {
	private final List<HitPreview> parts = new ArrayList<>();
	private final LightParticles.Pool pool = new LightParticles.Pool();
	private float clock;
	private float tickTime;
	private float edgeFlashAt = -10;

	public KairoHitPreview() {
		for (var make : PartHooks.HIT_PREVIEWS) {
			parts.add(make.get());
		}
	}

	private void within(Runnable run) {
		LightParticles.Pool old = LightParticles.current();
		LightParticles.use(pool);
		try {
			run.run();
		} finally {
			LightParticles.use(old);
		}
	}

	@Override
	public void hit(Vec3 feet, Vec3 at, Vec3 towards, float height, float width, float damage, boolean crit) {
		within(() -> {
			for (HitPreview p : parts) {
				p.hit(feet.add(at).add(towards.scale(0.1)), height, crit);
			}
		});
		if (GameVisuals.INSTANCE.hitFlash.get()) {
			edgeFlashAt = clock;
		}
	}

	@Override
	public void killed(Vec3 feet, float height) {
		within(() -> {
			for (HitPreview p : parts) {
				p.kill(feet, height);
			}
		});
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, float dt) {
		clock += dt;
		collector.submitCustomGeometry(pose, Geo.glowType(), (p, b) -> within(() -> {
			tickTime += dt;
			while (tickTime >= 0.05f) {
				tickTime -= 0.05f;
				for (HitPreview part : parts) {
					part.tick();
				}
			}
			pool.draw(p, b, cam);
		}));
	}

	@Override
	public void overlay(GuiGraphicsExtractor g, PreviewScene.Projector projector, float x, float y, float w, float h) {
		float since = clock - edgeFlashAt;
		if (since >= 0 && since < 0.6f) {
			float k = (float) Math.exp(-since / 0.2f) * (WorldFx.calm() ? 0.3f : 1);
			int c = Theme.accent() | 0xFF000000;
			float edge = Math.min(w, h) * 0.16f;
			Shapes.gradientRectH(g, x, y, edge, h, 0, Colors.withAlpha(c, 0.55f * k), Colors.withAlpha(c, 0));
			Shapes.gradientRectH(g, x + w - edge, y, edge, h, 0, Colors.withAlpha(c, 0), Colors.withAlpha(c, 0.55f * k));
		}
	}

	@Override
	public void reset() {
		pool.clear();
		for (HitPreview p : parts) {
			p.reset();
		}
		clock = 0;
		edgeFlashAt = -10;
	}
}
