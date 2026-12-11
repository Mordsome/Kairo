package dev.mordo.kairo.gui.preview;

import dev.mordo.kairo.render.LightParticles;
import dev.mordo.kairo.render.VoidActionFx;
import dev.mordo.kairo.render.VoidWorldFx;

/**
 * A preview's own copy of what the world's effects remember (light particles, impacts, trails, ripples...). Code run
 * {@link #within} it works on these instead of the world's, so the two never mix.
 */
final class PreviewWorld {
	final LightParticles.Pool particles = new LightParticles.Pool();
	final VoidActionFx.Scope action = new VoidActionFx.Scope();
	final VoidWorldFx.Scope world = new VoidWorldFx.Scope();

	void within(Runnable run) {
		VoidActionFx.Scope oldAction = VoidActionFx.scope;
		VoidWorldFx.Scope oldWorld = VoidWorldFx.scope;
		LightParticles.Pool oldPool = LightParticles.current();
		VoidActionFx.scope = action;
		VoidWorldFx.scope = world;
		LightParticles.use(particles);
		try {
			run.run();
		} finally {
			VoidActionFx.scope = oldAction;
			VoidWorldFx.scope = oldWorld;
			LightParticles.use(oldPool);
		}
	}

	void clear() {
		particles.clear();
		VoidActionFx.clear(action);
		VoidWorldFx.clear(world);
	}
}
