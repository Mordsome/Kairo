package dev.mordo.kairo.test;

import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.core.VoidPresets;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.core.settings.BooleanSetting;
import dev.mordo.kairo.gui.pictures.Pictures;
import dev.mordo.kairo.gui.pictures.VoidPictures;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

import java.util.List;

/** Kairo Void's pictures, in the same scene as Kairo's (see {@link PictureTour}). */
final class VoidPictureShots {
	private static final String SET = "void";
	private final PictureTour tour;
	private final ClientGameTestContext ctx;
	private final VoidSettings vs = VoidSettings.INSTANCE;
	private final GameVisuals v = GameVisuals.INSTANCE;

	VoidPictureShots(PictureTour tour) {
		this.tour = tour;
		this.ctx = tour.ctx();
	}

	void run() {
		tour.hud(false);
		tour.scene();
		ctx.waitTicks(40);
		// Start from nothing on, so each picture shows only its own visual.
		List<BooleanSetting> world = List.of(vs.worldRibbons, vs.motes, vs.pulseGrid, vs.lightRivers, vs.fireflies);
		List<BooleanSetting> sky = List.of(vs.aurora, vs.starfall, vs.skyCrystals, vs.skyShapes, vs.rift);
		ctx.runOnClient(mc -> {
			world.forEach(s -> s.set(false));
			sky.forEach(s -> s.set(false));
			vs.atmosphere.set(VoidSettings.Atmosphere.NONE);
			vs.cosmicSky.set(false);
			vs.customSky.set(false);
		});

		for (VoidSettings.Atmosphere a : VoidSettings.Atmosphere.values()) {
			ctx.runOnClient(mc -> vs.atmosphere.set(a));
			ctx.waitTicks(80);
			tour.shoot(SET, Pictures.key("atmosphere", a));
		}
		ctx.runOnClient(mc -> vs.atmosphere.set(VoidSettings.Atmosphere.NONE));
		ctx.waitTicks(60);

		// Skies, at night, looking up a little.
		tour.scene(PictureTour.YAW, -18);
		ctx.waitTicks(20);
		tour.shoot(SET, "sky/vanilla");
		tour.time(18000);
		ctx.runOnClient(mc -> vs.cosmicSky.set(true));
		ctx.waitTicks(40);
		tour.shoot(SET, "sky/cosmic");
		ctx.runOnClient(mc -> vs.cosmicSky.set(false));
		ctx.runOnClient(mc -> sky.forEach(s -> s.set(true)));
		ctx.waitTicks(120);
		tour.shoot(SET, VoidPictures.row("sky_wonders"));
		ctx.runOnClient(mc -> sky.forEach(s -> s.set(false)));

		// Ambient lights at dusk.
		tour.time(12200);
		tour.scene();
		ctx.runOnClient(mc -> world.forEach(s -> s.set(true)));
		ctx.waitTicks(120);
		tour.shoot(SET, VoidPictures.row("ambient_lights"));
		ctx.runOnClient(mc -> world.forEach(s -> s.set(false)));
		tour.time(2000);
		ctx.waitTicks(20);

		// Lens: every part at once.
		ctx.runOnClient(mc -> {
			v.glow.set(0.3);
			v.vignette.set(0.55);
			v.chromatic.set(0.45);
			v.grain.set(0.35);
			v.letterbox.set(0.6);
		});
		ctx.waitTicks(10);
		tour.shoot(SET, VoidPictures.row("lens"));
		ctx.runOnClient(mc -> {
			v.glow.reset();
			v.vignette.reset();
			v.chromatic.reset();
			v.grain.reset();
			v.letterbox.reset();
		});

		// Motion: flying fast and turning, so the blur and the speed lines show.
		ctx.runOnClient(mc -> {
			v.motionBlur.set(0.5);
			v.motionBlurTurning.set(false);
			v.speedLines.set(0.6);
			mc.player.getAbilities().flying = true;
		});
		for (int i = 0; i < 12; i++) {
			int step = i;
			ctx.runOnClient(mc -> {
				mc.player.setSprinting(true);
				mc.player.setDeltaMovement(mc.player.getLookAngle().multiply(1.6, 0, 1.6));
				mc.player.setYRot(PictureTour.YAW + step * 2.5f);
			});
			ctx.waitTick();
		}
		tour.shoot(SET, VoidPictures.row("motion"));
		ctx.runOnClient(mc -> {
			v.motionBlur.reset();
			v.motionBlurTurning.reset();
			v.speedLines.reset();
			mc.player.setSprinting(false);
		});
		tour.scene();

		// Low health: the edges beating red.
		ctx.runOnClient(mc -> v.lowHealthPulse.set(true));
		for (int i = 0; i < 8; i++) {
			ctx.runOnClient(mc -> dev.mordo.kairo.render.ScreenFx.peekLowHealth());
			ctx.waitTick();
		}
		tour.shoot(SET, VoidPictures.row("low_health"));
		ctx.runOnClient(mc -> v.lowHealthPulse.reset());

		// Light particles on a hit.
		tour.hold("minecraft:netherite_axe");
		ctx.runOnClient(mc -> {
			vs.lightParticles.set(true);
			v.hitBurst.set(GameVisuals.HitBurst.SPARKS);
		});
		int id = tour.dummy(2.6, 20);
		tour.attack(id);
		ctx.waitTicks(2);
		tour.shoot(SET, VoidPictures.row("light_particles"));
		tour.clearMobs();
		ctx.runOnClient(mc -> {
			vs.lightParticles.reset();
			v.hitBurst.reset();
		});

		// Explosions as Kairo Void has them by default.
		tour.scene();
		tour.explode(9);
		ctx.waitTicks(3);
		tour.shoot(SET, VoidPictures.row("explosions"));
		ctx.waitTicks(40);

		// Crystals: an end crystal in each style.
		for (VoidSettings.CrystalStyle c : VoidSettings.CrystalStyle.values()) {
			tour.scene();
			ctx.runOnClient(mc -> vs.crystalStyle.set(c));
			var at = tour.ahead(5, 0);
			tour.world.getServer().runOnServer(server -> {
				var level = server.overworld();
				var crystal = new net.minecraft.world.entity.boss.enderdragon.EndCrystal(level, at.x, at.y, at.z);
				crystal.setShowBottom(false);
				level.addFreshEntity(crystal);
			});
			ctx.waitTicks(30);
			tour.shoot(SET, Pictures.key("crystal", c));
			tour.clearMobs();
		}
		ctx.runOnClient(mc -> vs.crystalStyle.reset());

		// Presets last: each sets colours, atmosphere, HUD and crystals. The HUD shows, as a preset sets it.
		tour.scene();
		tour.hud(true);
		ctx.runOnClient(mc -> dev.mordo.kairo.hud.HudPresets.apply(dev.mordo.kairo.hud.HudPresets.ALL.get(1)));
		for (VoidPresets.Preset p : VoidPresets.ALL) {
			ctx.runOnClient(mc -> VoidPresets.apply(p));
			ctx.waitTicks(80);
			tour.shoot(SET, VoidPictures.preset(p));
		}
		ctx.runOnClient(mc -> VoidPresets.apply(VoidPresets.ALL.getFirst()));
		tour.hud(false);
	}
}
