package dev.mordo.kairo.voidfx;

import dev.mordo.kairo.core.ClientInfo;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.part.HitTracker;
import dev.mordo.kairo.part.KairoPart;
import dev.mordo.kairo.part.PartHooks;
import dev.mordo.kairo.render.Atmospheres;
import dev.mordo.kairo.render.CrystalFx;
import dev.mordo.kairo.render.DeathFx;
import dev.mordo.kairo.render.ElytraTrails;
import dev.mordo.kairo.render.PortalGlow;
import dev.mordo.kairo.render.HitTint;
import dev.mordo.kairo.render.KineticNumbers;
import dev.mordo.kairo.render.Constellations;
import dev.mordo.kairo.render.MaceSlam;
import dev.mordo.kairo.render.SkyReact;
import dev.mordo.kairo.render.TeleportFx;
import dev.mordo.kairo.render.VoidActionFx;
import dev.mordo.kairo.render.VoidFx;
import dev.mordo.kairo.render.VoidNoir;
import dev.mordo.kairo.render.VoidSky;
import dev.mordo.kairo.render.VoidWorldFx;
import dev.mordo.kairo.render.background.VoidPanorama;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Kairo Void's visuals: its settings, sky, combat and world effects, its look and its Visuals page. Built into Kairo Void. */
public final class VoidPart implements KairoPart {
	@Override
	public void start() {
		ModuleManager.registerHolder(VoidSettings.INSTANCE);
		PartHooks.style = new VoidStyle();
		PartHooks.TICK.add(Atmospheres::tick);
		PartHooks.TICK.add(HitTint::tick);
		PartHooks.TICK.add(PortalGlow::tick);
		PartHooks.TICK.add(DeathFx::tick);
		PartHooks.TICK.add(ElytraTrails::tick);
		PartHooks.TICK.add(mc -> dev.mordo.kairo.render.SkyPreview.tick());
		PartHooks.TICK.add(mc -> dev.mordo.kairo.core.VoidPresetStore.recover());
		PartHooks.BEFORE_GUI.add(dev.mordo.kairo.core.VoidPresetStore::beforeGui);
		PartHooks.SCREEN_PASS.add(VoidFx::render);
		PartHooks.SCREEN_PASS.add(DeathFx::afterWorld);
		PartHooks.AFTER_GUI.add(DeathFx::afterGui);
		PartHooks.LEVEL_PASS.add((camera, sky) -> {
			VoidSky.render(camera, sky);
			VoidNoir.render(camera); // the cinematic kill, when one is playing
		});
		PartHooks.BEFORE_GUI.add(VoidPanorama::renderIfRequested);
		PartHooks.EXPLOSION.add(CrystalFx::explosion);
		PartHooks.ENTITY_REMOVED.add(CrystalFx::removed);
		PartHooks.ENTITY_REMOVED.add(TeleportFx::removed);
		PartHooks.HANDS_BUSY.add(VoidFx::energyBlades);
		PartHooks.HITS.add(new HitTracker.Listener() {
			@Override
			public void attack(LocalPlayer player, Entity target) {
				VoidFx.onEntityAttack(player, target);
				MaceSlam.attack(player, target);
			}

			@Override
			public void hit(ClientLevel level, LivingEntity target, Vec3 feet, Vec3 centre, Vec3 towards, float height) {
				// An impact of light on the side facing you, and the target's body pushed back a little.
				VoidWorldFx.onHit(centre.add(towards.scale(target.getBbWidth() * 0.6 + 0.1)), height, VoidFx.lastWasCrit());
				MaceSlam.landed(feet);
				Vec3 push = new Vec3(-towards.x, 0, -towards.z);
				VoidActionFx.onHit(feet, target.getBbWidth(), height, push.lengthSqr() < 1e-6 ? Vec3.ZERO : push.normalize());
			}

			@Override
			public void gone(ClientLevel level, Vec3 feet, float height, boolean killed) {
				if (killed) {
					MaceSlam.landed(feet);
					Vec3 mid = feet.add(0, height * 0.5, 0);
					VoidFx.onKill(mid);
					VoidNoir.onKill(mid);
					VoidActionFx.onKill();
					SkyReact.kill(mid);
				}
			}
		});
		// Auras, glyphs, trails, hit impacts and the block overlay, drawn into the world.
		LevelRenderEvents.COLLECT_SUBMITS.register(VoidWorldFx::submit);
		HudElementRegistry.addLast(ClientInfo.id("kinetic_numbers"), (g, delta) -> KineticNumbers.draw(g));
		HudElementRegistry.addLast(ClientInfo.id("constellation_names"), (g, delta) -> Constellations.draw(g));
	}
}
