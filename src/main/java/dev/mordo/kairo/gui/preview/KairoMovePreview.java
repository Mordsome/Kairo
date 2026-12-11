package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.cosmetics.Geo;
import dev.mordo.kairo.render.LightParticles;
import dev.mordo.kairo.render.WorldFx;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;

/** Jumps and landings on the running player (Kairo): WorldFx's own jump code, as light in the preview's own pool. */
public final class KairoMovePreview implements PlayerScene.Effects {
	private final LightParticles.Pool pool = new LightParticles.Pool();
	private boolean wasOnGround = true;

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, PlayerScene.Runner runner) {
		GameVisuals v = GameVisuals.INSTANCE;
		LightParticles.Pool old = LightParticles.current();
		LightParticles.use(pool);
		try {
			if (v.jumpEffect.get() != GameVisuals.JumpEffect.NONE) {
				if (wasOnGround && !runner.onGround()) {
					WorldFx.jump(null, runner.feet(), v.jumpEffect.get(), 1);
				} else if (!wasOnGround && runner.onGround() && v.landingEffect.get()) {
					WorldFx.jump(null, runner.feet(), v.jumpEffect.get(), 1.4f);
				}
			}
		} finally {
			LightParticles.use(old);
		}
		wasOnGround = runner.onGround();
		collector.submitCustomGeometry(pose, Geo.glowType(), (p, b) -> pool.draw(p, b, cam));
	}

	@Override
	public void reset() {
		pool.clear();
		wasOnGround = true;
	}
}
