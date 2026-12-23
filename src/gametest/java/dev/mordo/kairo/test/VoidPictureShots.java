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

	private void set(Runnable change) {
		ctx.runOnClient(mc -> change.run());
	}

	/** A pose in the picture's scene, with the third-person camera where it's asked for. */
	private void camera(net.minecraft.client.CameraType type) {
		ctx.runOnClient(mc -> mc.options.setCameraType(type));
	}

	/** The visuals of 0.5.0: every style in their pickers, and the rows that change the whole picture. */
	private void newVisuals() {
		var third = net.minecraft.client.CameraType.THIRD_PERSON_BACK;
		var first = net.minecraft.client.CameraType.FIRST_PERSON;
		int sx = PictureTour.SCENE_X;
		int sz = PictureTour.SCENE_Z;
		java.util.Locale root = java.util.Locale.ROOT;
		set(() -> {
			vs.cosmicSky.set(false);
			vs.sunsets.reset();
		});

		// Moons, high at midnight.
		tour.time(18000);
		for (VoidSettings.MoonStyle m : VoidSettings.MoonStyle.values()) {
			set(() -> {
				vs.moonStyle.set(m);
				vs.moonSize.set(1.8);
			});
			tour.command(String.format(root, "tp @p %d 190 %d 90 -84", sx, sz));
			ctx.runOnClient(mc -> mc.options.fov().set(45));
			ctx.waitTicks(15);
			tour.shoot(SET, Pictures.key("moon", m));
		}
		set(() -> {
			vs.moonStyle.reset();
			vs.moonSize.reset();
		});
		ctx.runOnClient(mc -> mc.options.fov().set(70));

		// Clouds at dusk, from a little below them.
		tour.time(12600);
		ctx.runOnClient(mc -> mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.FANCY));
		for (VoidSettings.CloudStyle c : VoidSettings.CloudStyle.values()) {
			set(() -> vs.cloudStyle.set(c));
			tour.command(String.format(root, "tp @p %d 170 %d 180 -24", sx, sz));
			ctx.waitTicks(20);
			tour.shoot(SET, Pictures.key("cloud", c));
		}
		set(() -> vs.cloudStyle.reset());
		ctx.runOnClient(mc -> mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF));

		// Reactive sky: a kill's ripple at night.
		tour.time(18000);
		tour.scene(PictureTour.YAW, -18);
		var fell = tour.ahead(9, 2);
		set(() -> {
			vs.skyKillRipple.set(true);
			dev.mordo.kairo.render.SkyReact.kill(fell);
		});
		ctx.waitTicks(14);
		tour.shoot(SET, VoidPictures.row("reactive_sky"));
		set(() -> vs.skyKillRipple.reset());

		// XP orbs, close up.
		tour.time(12200);
		tour.scene(PictureTour.YAW, 34);
		for (VoidSettings.XpStyle x : VoidSettings.XpStyle.values()) {
			set(() -> vs.xpStyle.set(x));
			int[] worth = {40, 5, 700, 12, 120, 300, 25};
			for (int i = 0; i < worth.length; i++) {
				var at = tour.ahead(2.3 + (i % 3) * 0.5, -1.75 + i * 0.36);
				tour.command(String.format(root, "summon experience_orb %.2f %.2f %.2f {Value:%d}", at.x, at.y + 0.25, at.z, worth[i]));
			}
			ctx.waitTicks(4);
			tour.shoot(SET, Pictures.key("xp", x));
			tour.command("kill @e[type=experience_orb]");
			ctx.waitTicks(10);
		}
		set(() -> vs.xpStyle.reset());

		// Companion and player trails, from behind.
		tour.command(String.format(root, "tp @p %.1f %d %.1f 180 12", sx - 3.5, tour.ground(sx - 4, sz) + 1, sz + 0.5));
		camera(third);
		for (VoidSettings.CompanionStyle c : VoidSettings.CompanionStyle.values()) {
			if (c != VoidSettings.CompanionStyle.NONE) {
				set(() -> {
					vs.companion.set(c);
					vs.companionSize.set(1.8);
				});
				ctx.waitTicks(20);
				tour.shoot(SET, Pictures.key("companion", c));
			}
		}
		set(() -> {
			vs.companion.reset();
			vs.companionSize.reset();
		});
		for (VoidSettings.TrailStyle t : VoidSettings.TrailStyle.values()) {
			if (t == VoidSettings.TrailStyle.NONE) {
				continue;
			}
			tour.command(String.format(root, "tp @p %.1f %d %.1f 180 12", sx - 3.5, tour.ground(sx - 4, sz) + 1, sz + 0.5));
			set(() -> {
				vs.playerTrail.set(t);
				vs.trailLength.set(1.5);
			});
			ctx.waitTicks(5);
			ctx.getInput().holdKey(o -> o.keyUp);
			ctx.getInput().holdKey(o -> o.keySprint);
			ctx.waitTicks(17);
			// Turned a little, so the trail shows beside you.
			ctx.runOnClient(mc -> mc.player.setYRot(mc.player.getYRot() + 55));
			ctx.waitTicks(2);
			tour.shoot(SET, Pictures.key("trail", t));
			ctx.getInput().releaseKey(o -> o.keyUp);
			ctx.getInput().releaseKey(o -> o.keySprint);
		}
		set(() -> {
			vs.playerTrail.reset();
			vs.trailLength.reset();
		});

		// Elytra trails, with a rocket.
		tour.time(2000);
		tour.command("gamemode survival");
		tour.command("effect give @p resistance 60 4 true");
		tour.command("item replace entity @p armor.chest with elytra");
		tour.command("item replace entity @p weapon.mainhand with firework_rocket[fireworks={flight_duration:2}] 64");
		for (VoidSettings.ElytraTrail e : VoidSettings.ElytraTrail.values()) {
			if (e == VoidSettings.ElytraTrail.NONE) {
				continue;
			}
			set(() -> vs.elytraTrail.set(e));
			tour.command(String.format(root, "tp @p %d 150 %d 180 12", sx, sz));
			ctx.waitTicks(6);
			ctx.getInput().holdKeyFor(o -> o.keyJump, 2);
			ctx.waitTicks(12);
			ctx.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT);
			ctx.waitTicks(22);
			tour.shoot(SET, Pictures.key("elytra", e));
		}
		set(() -> vs.elytraTrail.reset());
		tour.command("clear @p");
		tour.command("gamemode creative");
		camera(first);
		tour.scene(); // away from the portals before they're there
		ctx.waitTicks(10);

		// Portals.
		int gy = tour.ground(sx - 3, sz - 7);
		tour.time(13200);
		tour.command(String.format(root, "fill %d %d %d %d %d %d end_portal_frame", sx - 5, gy, sz - 9, sx - 1, gy, sz - 5));
		tour.command(String.format(root, "fill %d %d %d %d %d %d end_portal", sx - 4, gy, sz - 8, sx - 2, gy, sz - 6));
		set(() -> vs.endGlow.set(true));
		tour.command(String.format(root, "tp @p %.1f %d %.1f 180 32", sx - 2.5, gy + 1, sz - 2.4));
		ctx.waitTicks(40);
		tour.shoot(SET, VoidPictures.row("end_portal"));
		set(() -> vs.endGlow.reset());
		tour.command(String.format(root, "fill %d %d %d %d %d %d air", sx - 5, gy, sz - 9, sx - 1, gy, sz - 5));
		tour.command(String.format(root, "fill %d %d %d %d %d %d obsidian", sx - 5, gy, sz - 7, sx - 2, gy + 4, sz - 7));
		tour.command(String.format(root, "fill %d %d %d %d %d %d nether_portal[axis=x]", sx - 4, gy + 1, sz - 7, sx - 3, gy + 3, sz - 7));
		set(() -> vs.netherGlow.set(true));
		tour.command(String.format(root, "tp @p %.1f %d %.1f 180 4", sx - 3.0, gy + 1, sz - 2.6));
		ctx.waitTicks(60);
		tour.shoot(SET, VoidPictures.row("nether_portal"));
		set(() -> vs.netherGlow.reset());
		tour.command(String.format(root, "fill %d %d %d %d %d %d air", sx - 5, gy, sz - 7, sx - 2, gy + 4, sz - 7));
		tour.command(String.format(root, "fill %d %d %d %d %d %d grass_block", sx - 5, gy, sz - 9, sx - 1, gy, sz - 5));

		// Dying: the shatter, then the restyled screen.
		tour.time(12200);
		for (String what : new String[] {"death_shatter", "death_screen"}) {
			boolean shatter = what.equals("death_shatter");
			set(() -> {
				vs.deathShatter.set(shatter);
				vs.deathScreen.set(true);
				dev.mordo.kairo.render.DeathFx.testAge = shatter ? 0.52f : -1;
			});
			tour.scene();
			ctx.waitTicks(20);
			tour.command("gamerule show_death_messages true");
			tour.command("kill @p");
			ctx.waitFor(mc -> mc.gui.screen() instanceof net.minecraft.client.gui.screens.DeathScreen);
			ctx.waitTicks(shatter ? 6 : 30);
			tour.shoot(SET, VoidPictures.row(what));
			ctx.runOnClient(mc -> {
				dev.mordo.kairo.render.DeathFx.testAge = -1;
				mc.player.respawn();
				mc.gui.setScreen(null);
			});
			ctx.waitTicks(30);
		}
		set(() -> {
			vs.deathShatter.reset();
			vs.deathScreen.reset();
		});
		tour.command("gamerule show_death_messages false");
		tour.time(2000);
		tour.scene();
		ctx.waitTicks(40);
	}

	void run() {
		tour.hud(false);
		tour.scene();
		ctx.waitTicks(40);
		// Start from nothing on, so each picture shows only its own visual.
		List<BooleanSetting> world = List.of(vs.worldRibbons, vs.motes, vs.pulseGrid, vs.lightRivers, vs.fireflies);
		List<BooleanSetting> sky = List.of(vs.aurora, vs.starfall, vs.skyCrystals, vs.skyShapes, vs.rift, vs.constellations);
		ctx.runOnClient(mc -> {
			world.forEach(s -> s.set(false));
			sky.forEach(s -> s.set(false));
			vs.atmosphere.set(VoidSettings.Atmosphere.NONE);
			vs.cosmicSky.set(false);
			vs.customSky.set(false);
		});

		if (ShowcaseTour.flag("pictures-new")) {
			newVisuals(); // only these, while working on them
			return;
		}
		if (ShowcaseTour.flag("pictures-levels")) {
			levels();
			return;
		}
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

		newVisuals();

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

		// Visuals → Presets, without the HUD or menus: each mood, then each effect level at night.
		tour.scene();
		for (VoidPresets.Preset p : VoidPresets.ALL) {
			ctx.runOnClient(mc -> VoidPresets.applyMood(p));
			ctx.waitTicks(80);
			tour.shoot(SET, VoidPictures.mood(p));
		}
		ctx.runOnClient(mc -> VoidPresets.applyMood(VoidPresets.ALL.getFirst()));
		levels();
	}

	/** The effect levels, at night; and that picking one after Insane takes Insane's own visuals off again. */
	private void levels() {
		tour.world.getServer().runCommand("time set 18000");
		tour.scene();
		for (VoidSettings.Quality q : dev.mordo.kairo.core.VoidLevels.LEVELS) {
			ctx.runOnClient(mc -> vs.chooseQuality(q));
			ctx.waitTicks(80);
			tour.shoot(SET, VoidPictures.level(q));
		}
		ctx.runOnClient(mc -> {
			boolean on = vs.motes.isOn() && vs.starfall.isOn();
			vs.chooseQuality(VoidSettings.Quality.HIGH);
			boolean off = !vs.motes.isOn() && !vs.starfall.isOn() && vs.quality.get() == VoidSettings.Quality.HIGH;
			vs.motes.set(true); // your own
			vs.chooseQuality(VoidSettings.Quality.HIGH);
			boolean kept = vs.motes.isOn();
			vs.motes.set(false);
			// A profile saved at Insane before this change: nothing is added until the level is picked again.
			vs.chooseQuality(VoidSettings.Quality.INSANE);
			vs.starfall.set(false);
			boolean custom = vs.quality.get() == VoidSettings.Quality.CUSTOM;
			vs.quality.set(VoidSettings.Quality.INSANE);
			boolean untouched = !vs.starfall.isOn();
			// Insane, then something changed (Custom), then Low: Insane's own go, one you switched on yourself stays.
			vs.chooseQuality(VoidSettings.Quality.LOW);
			vs.footsteps.set(true);
			vs.chooseQuality(VoidSettings.Quality.INSANE);
			vs.shieldFlare.set(false);
			boolean wasCustom = vs.quality.get() == VoidSettings.Quality.CUSTOM;
			vs.chooseQuality(VoidSettings.Quality.LOW);
			boolean clean = wasCustom && !vs.worldRibbons.isOn() && !vs.motes.isOn() && !vs.starfall.isOn() && !vs.skyCrystals.isOn()
				&& !vs.weaponAura.isOn() && vs.footsteps.isOn() && vs.insaneAdded.get().isEmpty();
			vs.footsteps.set(false);
			dev.mordo.kairo.Kairo.LOGGER.info("CHECK levels: insane adds {}, high takes off {}, your own kept {}, a change turns Custom {}, a loaded Insane adds nothing {}, Custom then Low takes off {}",
				on, off, kept, custom, untouched, clean);
		});
		ctx.runOnClient(mc -> vs.quality.reset());
		tour.world.getServer().runCommand("time set 2000");
	}
}
