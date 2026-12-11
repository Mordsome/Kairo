package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.cosmetics.Geo;
import dev.mordo.kairo.render.CrystalFx;
import dev.mordo.kairo.render.LightParticles;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.world.phys.Vec3;

/** Crystal styles and Crystal pop on a {@link CrystalScene}, drawn by CrystalFx. */
public final class VoidCrystalPreview implements CrystalScene.Effects {
	private final PreviewShow show;
	private final LightParticles.Pool particles = new LightParticles.Pool();

	public VoidCrystalPreview(PreviewShow show) {
		this.show = show;
	}

	@Override
	public void crystal(EndCrystalRenderState state, Runnable draw) {
		show.during(draw);
	}

	@Override
	public void popped(Vec3 at) {
		show.during(() -> {
			if (!dev.mordo.kairo.core.VoidSettings.INSTANCE.crystalPop.get()) {
				return;
			}
			LightParticles.Pool old = LightParticles.current();
			LightParticles.use(particles);
			try {
				CrystalFx.pop(null, at);
			} finally {
				LightParticles.use(old);
			}
		});
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam) {
		collector.submitCustomGeometry(pose, Geo.glowType(), (p, b) -> particles.draw(p, b, cam));
	}

	@Override
	public void reset() {
		particles.clear();
	}
}
