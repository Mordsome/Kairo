package dev.mordo.kairo.gui.preview;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.cosmetics.Geo;
import dev.mordo.kairo.render.Afterimages;
import dev.mordo.kairo.render.Companion;
import dev.mordo.kairo.render.LightParticles;
import dev.mordo.kairo.render.VoidActionFx;
import dev.mordo.kairo.render.VoidGlow;
import dev.mordo.kairo.render.VoidWorldFx;
import dev.mordo.kairo.render.WorldFx;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The effects round your own player in a {@link PlayerScene}: aura, line glyphs, player trail, your look, jump effects,
 * footstep ripples and rush streaks, drawn by VoidWorldFx and VoidActionFx inside their own scopes (so nothing mixes
 * with the world's).
 */
public final class VoidPlayerPreview implements PlayerScene.Effects {
	private final PreviewShow show;
	private final LightParticles.Pool particles = new LightParticles.Pool();
	private final VoidActionFx.Scope action = new VoidActionFx.Scope();
	private final VoidWorldFx.Scope world = new VoidWorldFx.Scope();
	private boolean wasOnGround = true;
	private double airTop;
	private @org.jspecify.annotations.Nullable AvatarRenderState you;

	/** {@code show}: this row's settings; every other player effect is kept out of the picture. */
	public VoidPlayerPreview(PreviewShow show) {
		this.show = show;
		VoidSettings s = VoidSettings.INSTANCE;
		GameVisuals v = GameVisuals.INSTANCE;
		hideUnlessMine(s.aura, VoidSettings.AuraStyle.NONE);
		hideUnlessMine(s.glyphs, false);
		hideUnlessMine(s.playerTrail, VoidSettings.TrailStyle.NONE);
		hideUnlessMine(s.selfLook, VoidSettings.SelfLook.NONE);
		hideUnlessMine(v.jumpEffect, GameVisuals.JumpEffect.NONE);
		hideUnlessMine(v.landingEffect, false);
		hideUnlessMine(s.footsteps, false);
		hideUnlessMine(s.rushStreaks, false);
		hideUnlessMine(s.killCrown, false);
		hideUnlessMine(s.companion, VoidSettings.CompanionStyle.NONE);
	}

	private <T> void hideUnlessMine(dev.mordo.kairo.core.settings.Setting<T> setting, T off) {
		if (!show.has(setting)) {
			show.hide(setting, off);
		}
	}

	@Override
	public void player(AvatarRenderState state, Runnable draw) {
		show.during(() -> {
			dev.mordo.kairo.render.VoidLook.extract(state);
			draw.run();
			you = state;
		});
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, Vec3 cam, PlayerScene.Runner runner) {
		show.during(() -> {
			float t = VoidWorldFx.now();
			if (Afterimages.on() && you != null) {
				if (world.afterimages.wants(runner.feet())) {
					world.afterimages.add(you, runner.feet());
				}
				world.afterimages.submit(pose, collector, cam, runner.feet(), t);
			}
			if (Companion.on()) {
				action.companion.follow(runner.feet(), runner.yaw(), false, t, runner.dt());
				// A hit now and then, so you see it answer.
				if (runner.dt() > 0 && Math.floor(runner.time() / 2.6f) > Math.floor((runner.time() - runner.dt()) / 2.6f)) {
					action.companion.pulse();
				}
				collector.submitCustomGeometry(pose, VoidGlow.type(), (p, b) -> show.during(() -> action.companion.draw(p, b, cam, t)));
			}
		});
		collector.submitCustomGeometry(pose, Geo.glowType(), (p, b) -> show.during(() -> {
			VoidActionFx.Scope oldAction = VoidActionFx.scope;
			VoidWorldFx.Scope oldWorld = VoidWorldFx.scope;
			LightParticles.Pool oldPool = LightParticles.current();
			VoidActionFx.scope = action;
			VoidWorldFx.scope = world;
			LightParticles.use(particles);
			try {
				VoidSettings s = VoidSettings.INSTANCE;
				GameVisuals v = GameVisuals.INSTANCE;
				Vec3 feet = runner.feet();
				if (runner.dt() > 0) {
					VoidActionFx.track(feet, runner.onGround(), runner.sprinting(), true, runner.yaw(), s, runner.dt());
					VoidWorldFx.updateTrail(feet, runner.yaw(), s);
					if (wasOnGround && !runner.onGround() && v.jumpEffect.get() != GameVisuals.JumpEffect.NONE) {
						WorldFx.jump(null, feet, v.jumpEffect.get(), 1);
					} else if (!wasOnGround && runner.onGround() && v.landingEffect.get() && v.jumpEffect.get() != GameVisuals.JumpEffect.NONE) {
						WorldFx.jump(null, feet, v.jumpEffect.get(), (float) Math.min(3, 1 + (airTop - feet.y) / 3));
					}
				}
				airTop = runner.onGround() ? feet.y : Math.max(airTop, feet.y);
				wasOnGround = runner.onGround();
				Vector3f at = new Vector3f((float) (feet.x - cam.x), (float) (feet.y - cam.y), (float) (feet.z - cam.z));
				VoidWorldFx.draw(p, b, cam, at, VoidWorldFx.now(), s, true, true, 1, null, null, null, runner.dt());
			} finally {
				VoidActionFx.scope = oldAction;
				VoidWorldFx.scope = oldWorld;
				LightParticles.use(oldPool);
			}
		}));
	}

	@Override
	public void reset() {
		particles.clear();
		VoidActionFx.clear(action);
		VoidWorldFx.clear(world);
		wasOnGround = true;
	}
}
