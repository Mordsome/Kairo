package dev.mordo.kairo.test;

import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.VoidSettings;
import dev.mordo.kairo.render.DeathFx;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.gui.screens.DeathScreen;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Kairo Void's 0.5.0 visuals in the real game (run with build/tour-050 and build/tour-050-new, -Pvoid). The flag file
 * lists what to shoot, separated by spaces ("clouds portals death"); an empty one shoots everything.
 */
final class NewVisualsShots {
	private static final int LEFT = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
	private static final int RIGHT = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
	private ClientGameTestContext ctx;
	private PictureTour tour;
	private TestSingleplayerContext world;
	private final VoidSettings vs = VoidSettings.INSTANCE;
	private String wanted;

	void run(ClientGameTestContext ctx) {
		this.ctx = ctx;
		try {
			wanted = Files.readString(Path.of(System.getProperty("user.dir")).resolve("../../tour-050-new").normalize()).trim();
		} catch (IOException e) {
			wanted = "";
		}
		ctx.getInput().resizeWindow(1600, 900);
		ctx.waitTicks(10);
		ctx.getInput().setCursorPos(4, 4);
		ctx.runOnClient(mc -> {
			ClientSettings.INSTANCE.onboarded.set(true);
			ClientSettings.INSTANCE.musicNoticeShown.set(true);
			ClientSettings.INSTANCE.addonsNoticeShown.set(true);
			mc.options.pauseOnLostFocus = false;
		});
		try (TestSingleplayerContext world = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(PictureTour::settings).create()) {
			this.world = world;
			this.tour = PictureTour.in(ctx, world);
			for (String rule : new String[] {"advance_time", "advance_weather", "spawn_mobs", "mob_griefing", "send_command_feedback"}) {
				tour.command("gamerule " + rule + " false");
			}
			tour.command("weather clear");
			tour.command("difficulty easy");
			tour.time(2000);
			world.getConnection().waitForChunksRender();
			ctx.waitTicks(40);
			plain();
			tour.hud(false);
			tour.scene();
			section("config", this::config);
			section("clouds", this::clouds);
			section("sky", this::sky);
			section("portals", this::portals);
			section("menu", this::menu);
			section("modes", this::modes);
			section("walk", this::walk);
			section("fps", this::fps);
			section("world", this::worldLights);
			section("you", this::you);
			section("combat", this::combat);
			section("death", this::death);
		}
	}

	private void section(String name, Runnable run) {
		if (wanted.isEmpty() || (" " + wanted + " ").contains(" " + name + " ")) {
			run.run();
			plain();
			tour.command("gamemode creative");
			tour.time(2000);
			tour.clearMobs();
			tour.scene();
		}
	}

	/** Everything off, so each picture shows one thing. */
	private void plain() {
		ctx.runOnClient(mc -> {
			vs.chooseQuality(VoidSettings.Quality.LOW);
			vs.quality.set(VoidSettings.Quality.CUSTOM);
			vs.atmosphere.set(VoidSettings.Atmosphere.NONE);
			vs.cosmicSky.set(false);
			vs.customSky.set(false);
		});
	}

	private void shoot(String what) {
		ctx.runOnClient(mc -> mc.gui.toastManager().clear());
		ctx.takeScreenshot("new_" + what);
	}

	/** An older config with a level saved: nothing new may switch on when it loads, only when a level is clicked. */
	private void config() {
		for (VoidSettings.Quality q : new VoidSettings.Quality[] {VoidSettings.Quality.HIGH, VoidSettings.Quality.INSANE}) {
			String result = ctx.computeOnClient(mc -> {
				java.util.List<dev.mordo.kairo.core.settings.Setting<?>> all = vs.settings();
				int from = all.indexOf(vs.shieldFlare);
				int to = all.indexOf(vs.companionFirstPerson);
				all.subList(from, to + 1).forEach(dev.mordo.kairo.core.settings.Setting::reset);
				vs.playerTrail.set(VoidSettings.TrailStyle.NONE);
				vs.quality.set(q);
				dev.mordo.kairo.core.config.ConfigManager.save();
				dev.mordo.kairo.core.config.ConfigManager.loadProfile(dev.mordo.kairo.core.config.ConfigManager.activeProfile());
				StringBuilder changed = new StringBuilder();
				for (var s : all.subList(from, to + 1)) {
					if (!s.getNormal().equals(s.getDefault())) {
						changed.append(s.id()).append(' ');
					}
				}
				boolean trail = vs.playerTrail.get() == VoidSettings.TrailStyle.AFTERIMAGE;
				String loaded = "quality " + vs.quality.get() + ", switched on by loading: [" + changed.toString().trim() + (trail ? " afterimage" : "") + "]";
				vs.chooseQuality(q);
				long on = all.subList(from, to + 1).stream().filter(s -> !s.getNormal().equals(s.getDefault())).count();
				return loaded + ", after clicking the level: " + on + " on, quality " + vs.quality.get()
					+ ", after changing one: " + changeOne();
			});
			dev.mordo.kairo.Kairo.LOGGER.info("CHECK old config {}: {}", q, result);
		}
	}

	private String changeOne() {
		vs.maceSlam.toggle();
		return "quality " + vs.quality.get();
	}

	/** Straight up from the scene's place. */
	private void up(int blocks, float yaw, float pitch) {
		int y = tour.ground(PictureTour.SCENE_X, PictureTour.SCENE_Z) + blocks;
		tour.command(String.format(Locale.ROOT, "tp @p %.1f %d %.1f %.1f %.1f", PictureTour.SCENE_X + 0.5, y, PictureTour.SCENE_Z + 0.5, yaw, pitch));
	}

	private void clouds() {
		for (CloudStatus status : new CloudStatus[] {CloudStatus.FANCY, CloudStatus.FAST}) {
			ctx.runOnClient(mc -> mc.options.cloudStatus().set(status));
			for (VoidSettings.CloudStyle style : VoidSettings.CloudStyle.values()) {
				ctx.runOnClient(mc -> vs.cloudStyle.set(style));
				for (int t : new int[] {2000, 18000}) {
					tour.time(t);
					tour.scene(PictureTour.YAW, -22);
					ctx.waitTicks(30);
					shoot("clouds_" + status.name().toLowerCase(Locale.ROOT) + "_" + style.name().toLowerCase(Locale.ROOT) + "_" + t);
				}
			}
		}
		ctx.runOnClient(mc -> {
			mc.options.cloudStatus().set(CloudStatus.FANCY);
			vs.cloudStyle.set(VoidSettings.CloudStyle.NEON);
			vs.cloudColor.set(VoidSettings.FxColor.RAINBOW);
		});
		ctx.waitTicks(30);
		shoot("clouds_neon_rainbow");
		ctx.runOnClient(mc -> vs.cloudColor.reset());
		// From above, and inside one.
		tour.time(2000);
		up(134, 180, 25);
		ctx.runOnClient(mc -> mc.player.getAbilities().flying = true);
		ctx.waitTicks(40);
		shoot("clouds_neon_above");
		ctx.runOnClient(mc -> vs.cloudStyle.set(VoidSettings.CloudStyle.GLOW));
		ctx.waitTicks(10);
		shoot("clouds_glow_above");
		up(112, 180, 5);
		ctx.waitTicks(40);
		shoot("clouds_glow_inside");
	}

	private void sky() {
		tour.time(18000);
		for (VoidSettings.MoonStyle m : VoidSettings.MoonStyle.values()) {
			tour.scene(90, -78);
			ctx.runOnClient(mc -> vs.moonStyle.set(m));
			ctx.waitTicks(20);
			shoot("moon_" + m.name().toLowerCase(Locale.ROOT));
		}
		ctx.runOnClient(mc -> {
			vs.moonStyle.set(VoidSettings.MoonStyle.RINGED);
			vs.cosmicSky.set(true);
			vs.moonSize.set(2.0);
		});
		ctx.waitTicks(10);
		shoot("moon_ringed_cosmic_big");
		ctx.runOnClient(mc -> {
			vs.moonSize.reset();
			vs.moonStyle.set(VoidSettings.MoonStyle.CRESCENT);
		});
		tour.time(13200);
		tour.scene(-90, -12);
		up(45, -90, -12);
		ctx.runOnClient(mc -> mc.player.getAbilities().flying = true);
		ctx.waitTicks(40);
		shoot("moon_rising_dusk");
		tour.time(18000);
		ctx.runOnClient(mc -> {
			vs.cosmicSky.set(false);
			vs.constellations.set(true);
			vs.constellationNames.set(true);
		});
		tour.hud(true);
		// Minecraft's yaw is 0 south, clockwise: a compass direction is yaw + 180.
		float[][] at = {{0, 44}, {52, 52}, {98, 34}, {156, 48}, {214, 36}, {285, 42}};
		for (float[] a : at) {
			tour.scene(a[0] - 180, -a[1]);
			ctx.waitTicks(40);
			shoot("constellation_" + (int) a[0]);
		}
		ctx.runOnClient(mc -> vs.cosmicSky.set(true));
		tour.scene(180, -40);
		ctx.waitTicks(30);
		shoot("constellations_cosmic");
		tour.time(21500);
		ctx.waitTicks(30);
		var ring = ctx.computeOnClient(mc -> dev.mordo.kairo.render.Constellations.where(0));
		tour.scene((float) Math.toDegrees(Math.atan2(-ring.x, ring.z)), (float) -Math.toDegrees(Math.asin(ring.y)));
		ctx.waitTicks(40);
		shoot("constellations_later");
		ctx.runOnClient(mc -> {
			vs.cosmicSky.set(false);
			vs.constellations.set(false);
			vs.skyKillRipple.set(true);
		});
		tour.hud(false);
		for (int t : new int[] {18000, 2000}) {
			tour.time(t);
			tour.scene(180, -25);
			for (float age : new float[] {0.25f, 0.8f, 1.5f}) {
				ctx.runOnClient(mc -> {
					dev.mordo.kairo.render.SkyReact.testAge = age;
					dev.mordo.kairo.render.SkyReact.sample();
				});
				ctx.waitTicks(4);
				shoot("sky_ripple_" + t + "_" + Math.round(age * 100));
			}
			ctx.runOnClient(mc -> {
				vs.skyKillRipple.set(false);
				vs.skyTotemGlow.set(true);
				dev.mordo.kairo.render.SkyReact.testAge = 5;
			});
			ctx.waitTicks(3);
			ctx.runOnClient(mc -> {
				dev.mordo.kairo.render.SkyReact.testAge = 0.5f;
				dev.mordo.kairo.render.SkyReact.totem();
			});
			ctx.waitTicks(4);
			shoot("sky_totem_" + t);
			ctx.runOnClient(mc -> {
				vs.skyKillRipple.set(true);
				vs.skyTotemGlow.set(false);
				dev.mordo.kairo.render.SkyReact.testAge = -1;
			});
		}
		ctx.waitTicks(60);
	}

	/** A Nether portal {@code w} x {@code h} inside its frame, {@code ahead} blocks in front. */
	private void netherPortal(int ahead, int side, int w, int h) {
		int x = PictureTour.SCENE_X + side;
		int z = PictureTour.SCENE_Z - ahead;
		int y = tour.ground(PictureTour.SCENE_X, PictureTour.SCENE_Z);
		tour.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d obsidian", x - 1, y, z, x + w, y + h + 1, z));
		tour.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d nether_portal[axis=x]", x, y + 1, z, x + w - 1, y + h, z));
	}

	private void portals() {
		netherPortal(5, -1, 2, 3);
		for (int t : new int[] {2000, 18000}) {
			tour.time(t);
			for (boolean on : new boolean[] {false, true}) {
				ctx.runOnClient(mc -> vs.netherGlow.set(on));
				ctx.waitTicks(60);
				shoot("nether_portal_" + (on ? "on_" : "off_") + t);
			}
		}
		tour.time(13000);
		clearPortals();
		netherPortal(12, -6, 12, 9);
		ctx.waitTicks(60);
		shoot("nether_portal_big");
		clearPortals();
	}

	private void clearPortals() {
		int y = tour.ground(PictureTour.SCENE_X, PictureTour.SCENE_Z);
		for (int z : new int[] {5, 12}) {
			tour.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d air", PictureTour.SCENE_X - 8, y, PictureTour.SCENE_Z - z,
				PictureTour.SCENE_X + 8, y + 12, PictureTour.SCENE_Z - z));
		}
	}

	/** Every new or changed row with its live preview, twice, so both the light and its moment show. */
	private void menu() {
		tour.scene();
		tour.hud(true);
		String[] rows = {"Shield flare", "Mace slam", "Death and respawn", "Weapon light", "XP glow", "Portal glow", "Sky", "Sky wonders", "Reactive sky",
			"Player trail", "Movement effects", "Companion"};
		for (String row : rows) {
			ctx.runOnClient(mc -> {
				vs.slashes.set(false);
				vs.bowCharge.set(true);
				vs.playerTrail.set(VoidSettings.TrailStyle.AFTERIMAGE);
				vs.teleportWarp.set(true);
				vs.companion.set(VoidSettings.CompanionStyle.CRYSTAL);
				var screen = dev.mordo.kairo.gui.menu.MenuScreen.openOn(dev.mordo.kairo.gui.menu.MenuScreen::visualsPage, null);
				mc.gui.setScreen(screen);
				((dev.mordo.kairo.gui.menu.VoidVisualsPage) screen.visualsPage()).openVisual(row);
			});
			String name = row.toLowerCase(Locale.ROOT).replace(' ', '_');
			ctx.waitTicks(27);
			shoot("menu_" + name + "_1");
			ctx.waitTicks(17);
			shoot("menu_" + name + "_2");
			if (row.equals("Weapon light") || row.equals("Movement effects")) {
				ctx.waitTicks(60);
				shoot("menu_" + name + "_3");
				ctx.waitTicks(75);
				shoot("menu_" + name + "_4");
				ctx.waitTicks(70);
				shoot("menu_" + name + "_5");
			}
		}
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
		tour.hud(false);
	}

	/** Sprinting with view bobbing on: the sky has to stay with the horizon from one step to the next. */
	private void walk() {
		ctx.runOnClient(mc -> {
			mc.options.bobView().set(true);
			vs.cosmicSky.set(true);
		});
		tour.time(18000);
		tour.command("gamemode survival");
		int y = 200;
		int x = PictureTour.SCENE_X;
		int z = PictureTour.SCENE_Z;
		tour.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d stone", x - 2, y, z - 2, x + 60, y, z + 2));
		tour.command(String.format(Locale.ROOT, "tp @p %d %d %d -90 -8", x, y + 1, z));
		ctx.waitTicks(30);
		shoot("walk_00_still");
		ctx.getInput().holdKey(o -> o.keyUp);
		ctx.getInput().holdKey(o -> o.keySprint);
		ctx.waitTicks(20);
		for (int i = 1; i <= 11; i++) {
			shoot(String.format(Locale.ROOT, "walk_%02d", i));
			ctx.waitTicks(1);
		}
		ctx.getInput().releaseKey(o -> o.keyUp);
		ctx.getInput().releaseKey(o -> o.keySprint);
		tour.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d air", x - 2, y, z - 2, x + 60, y, z + 2));
	}

	/** The same moments normally, with each comfort setting, in PvP mode, with Improved Transparency and with Visuals off (J). */
	private void modes() {
		var cs = ClientSettings.INSTANCE;
		int sx = PictureTour.SCENE_X;
		int sz = PictureTour.SCENE_Z;
		int gy = tour.ground(sx - 3, sz - 7);
		tour.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d obsidian", sx - 5, gy, sz - 7, sx - 2, gy + 4, sz - 7));
		tour.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d nether_portal[axis=x]", sx - 4, gy + 1, sz - 7, sx - 3, gy + 3, sz - 7));
		for (String mode : new String[] {"normal", "calm", "still", "pvp", "oit", "off"}) {
			ctx.runOnClient(mc -> {
				vs.chooseQuality(VoidSettings.Quality.INSANE);
				vs.atmosphere.set(VoidSettings.Atmosphere.NONE);
				vs.cosmicSky.set(false);
				vs.playerTrail.set(VoidSettings.TrailStyle.AFTERIMAGE);
				mc.options.cloudStatus().set(CloudStatus.FANCY);
				cs.reduceFlashing.set(mode.equals("calm"));
				cs.reduceMotion.set(mode.equals("still"));
				dev.mordo.kairo.core.PvpMode.set(mode.equals("pvp"));
				mc.options.improvedTransparency().set(mode.equals("oit"));
				if (mode.equals("off")) {
					dev.mordo.kairo.render.Visuals.toggle();
				}
			});
			tour.time(13200);
			tour.scene();
			ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			ctx.waitTicks(50);
			tour.command("xp add @p 5 levels");
			ctx.waitTicks(7);
			shoot("mode_" + mode + "_1_level");
			ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			if (!mode.equals("off")) {
				// "Try it" plays them whatever is on, so with Visuals off only the real things are looked at.
				ctx.runOnClient(mc -> dev.mordo.kairo.render.MaceSlam.sample());
				ctx.waitTicks(5);
				shoot("mode_" + mode + "_2_mace");
				ctx.waitTicks(50);
				ctx.runOnClient(mc -> dev.mordo.kairo.render.TeleportFx.sample());
				ctx.waitTicks(3);
				shoot("mode_" + mode + "_3_teleport");
				ctx.waitTicks(30);
			}
			tour.scene(PictureTour.YAW, -24);
			if (!mode.equals("off")) {
				ctx.runOnClient(mc -> dev.mordo.kairo.render.SkyReact.sample());
			}
			ctx.waitTicks(16);
			shoot("mode_" + mode + "_4_sky");
			tour.command(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 180 4", sx - 3.0, gy + 1, sz - 2.6));
			ctx.waitTicks(50);
			if (!mode.equals("off")) {
				ctx.runOnClient(mc -> DeathFx.sample());
				ctx.waitTicks(9);
			}
			shoot("mode_" + mode + "_5_portal_shatter");
			ctx.waitTicks(50);
			if (mode.equals("oit")) {
				// Everything else of Kairo's that is see-through: the hologram look, afterimages and the held outline.
				tour.command("item replace entity @p weapon.mainhand with diamond_sword");
				ctx.runOnClient(mc -> {
					vs.selfLook.set(VoidSettings.SelfLook.HOLOGRAM);
					dev.mordo.kairo.core.GameVisuals.INSTANCE.heldShine.set(dev.mordo.kairo.core.GameVisuals.HeldShine.BOTH);
					mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
				});
				tour.command(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 60 10", sx - 1.0, gy + 1, sz - 1.0));
				ctx.waitTicks(10);
				ctx.getInput().holdKey(o -> o.keyUp);
				ctx.getInput().holdKey(o -> o.keySprint);
				ctx.waitTicks(8);
				shoot("mode_oit_6_hologram");
				ctx.runOnClient(mc -> vs.selfLook.reset());
				tour.command(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 180 10", sx - 3.5, gy + 1, sz + 1.5));
				ctx.waitTicks(14);
				ctx.runOnClient(mc -> mc.player.setYRot(mc.player.getYRot() + 55));
				ctx.waitTicks(2);
				shoot("mode_oit_7_afterimage");
				ctx.getInput().releaseKey(o -> o.keyUp);
				ctx.getInput().releaseKey(o -> o.keySprint);
				ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
				tour.hud(true);
				ctx.waitTicks(10);
				shoot("mode_oit_8_hand");
				tour.hud(false);
				ctx.runOnClient(mc -> dev.mordo.kairo.core.GameVisuals.INSTANCE.heldShine.reset());
				tour.command("clear @p");
			}
			if (mode.equals("off")) {
				ctx.runOnClient(mc -> dev.mordo.kairo.render.Visuals.toggle());
			}
		}
		ctx.runOnClient(mc -> {
			cs.reduceFlashing.reset();
			cs.reduceMotion.reset();
			dev.mordo.kairo.core.PvpMode.set(false);
			mc.options.improvedTransparency().set(false);
		});
	}

	/** Frame rate at each level, and at Insane without the visuals added in 0.5.0, to see what they cost. */
	private void fps() {
		ctx.runOnClient(mc -> {
			mc.options.framerateLimit().set(260);
			mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
			mc.options.enableVsync().set(false);
			mc.options.cloudStatus().set(CloudStatus.FANCY);
		});
		tour.time(13200);
		for (int round = 0; round < 2; round++) {
			for (String what : new String[] {"LOW", "MEDIUM", "HIGH", "INSANE", "INSANE without the new ones"}) {
				ctx.runOnClient(mc -> {
					vs.chooseQuality(VoidSettings.Quality.valueOf(what.split(" ")[0]));
					if (what.contains(" ")) {
						java.util.List<dev.mordo.kairo.core.settings.Setting<?>> all = vs.settings();
						all.subList(all.indexOf(vs.shieldFlare), all.indexOf(vs.companionFirstPerson) + 1).forEach(dev.mordo.kairo.core.settings.Setting::reset);
					}
				});
				tour.scene(PictureTour.YAW, -8);
				ctx.waitTicks(60);
				int[] samples = new int[8];
				for (int i = 0; i < samples.length; i++) {
					ctx.waitTicks(20);
					samples[i] = ctx.computeOnClient(mc -> mc.getFps());
				}
				java.util.Arrays.sort(samples);
				dev.mordo.kairo.Kairo.LOGGER.info("CHECK fps {}: median {} min {} max {}", what, samples[4], samples[0], samples[7]);
			}
		}
	}

	private void worldLights() {
		ctx.runOnClient(mc -> {
			vs.endGlow.set(true);
			vs.xpLevelRing.set(true);
		});
		// An End portal in its frame, and a gateway beside it.
		int y = tour.ground(PictureTour.SCENE_X - 3, PictureTour.SCENE_Z - 7);
		int px = PictureTour.SCENE_X - 3;
		int pz = PictureTour.SCENE_Z - 7;
		tour.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d end_portal_frame", px - 2, y, pz - 2, px + 2, y, pz + 2));
		tour.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d end_portal", px - 1, y, pz - 1, px + 1, y, pz + 1));
		tour.command(String.format(Locale.ROOT, "setblock %d %d %d end_gateway", px + 5, y + 2, pz - 1));
		ctx.waitTicks(30);
		tour.command(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 180 38", px + 0.5, y + 2, pz + 5.5));
		ctx.waitTicks(15);
		shoot("end_portal");
		tour.command(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 150 65", px - 0.5, y + 2, pz + 2.6));
		ctx.waitTicks(10);
		shoot("end_portal_close");
		tour.command(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 180 0", px + 5.5, y + 1, pz + 2.5));
		ctx.waitTicks(10);
		shoot("end_gateway");
		ctx.runOnClient(mc -> vs.endGlow.set(false));
		tour.command(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 180 38", px + 0.5, y + 2, pz + 5.5));
		ctx.waitTicks(10);
		shoot("end_portal_vanilla");
		tour.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d air", px - 2, y, pz - 2, px + 5, y + 3, pz + 2));
		tour.command(String.format(Locale.ROOT, "fill %d %d %d %d %d %d grass_block", px - 2, y, pz - 2, px + 2, y, pz + 2));
		// XP orbs of every size, lying still and flying to you.
		for (VoidSettings.XpStyle style : VoidSettings.XpStyle.values()) {
			ctx.runOnClient(mc -> vs.xpStyle.set(style));
			tour.scene(PictureTour.YAW, 25);
			tour.command("gamemode creative");
			int[] worth = {1, 5, 12, 25, 60, 120, 300, 700, 1500, 2500};
			for (int i = 0; i < worth.length; i++) {
				var at = tour.ahead(4 + (i % 2) * 0.6, -2.2 + i * 0.3);
				tour.command(String.format(Locale.ROOT, "summon experience_orb %.2f %.2f %.2f {Value:%d}", at.x, at.y + 0.2, at.z, worth[i]));
			}
			ctx.waitTicks(6);
			shoot("xp_" + style.name().toLowerCase(Locale.ROOT));
			ctx.waitTicks(9);
			shoot("xp_" + style.name().toLowerCase(Locale.ROOT) + "_flying");
			tour.command("kill @e[type=experience_orb]");
		}
		ctx.waitTicks(20);
		tour.scene(PictureTour.YAW, 15);
		ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
		tour.command("xp add @p 5 levels");
		ctx.waitTicks(5);
		shoot("level_up_1");
		ctx.waitTicks(6);
		shoot("level_up_2");
		ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
	}

	private void you() {
		var third = net.minecraft.client.CameraType.THIRD_PERSON_BACK;
		var first = net.minecraft.client.CameraType.FIRST_PERSON;
		// A real ender pearl.
		ctx.runOnClient(mc -> vs.teleportWarp.set(true));
		tour.scene(PictureTour.YAW, 0);
		tour.command("gamemode survival");
		tour.command("effect give @p resistance 60 4 true");
		tour.command("give @p ender_pearl 16");
		ctx.waitTicks(10);
		for (boolean inFirst : new boolean[] {true, false}) {
			var from = ctx.computeOnClient(mc -> mc.player.position());
			ctx.runOnClient(mc -> mc.options.setCameraType(inFirst ? first : third));
			ctx.getInput().pressMouse(RIGHT);
			for (int i = 0; i < 60 && ctx.computeOnClient(mc -> mc.player.position().distanceTo(from)) < 2; i++) {
				ctx.waitTick();
			}
			ctx.waitTicks(1);
			shoot("pearl_landed_" + (inFirst ? "first" : "third"));
			ctx.waitTicks(3);
			shoot("pearl_landed_" + (inFirst ? "first" : "third") + "_later");
			ctx.waitTicks(25);
		}
		// Where you left, seen from a few blocks away.
		tour.scene(PictureTour.YAW, 10);
		ctx.runOnClient(mc -> {
			mc.options.setCameraType(first);
			dev.mordo.kairo.render.TeleportFx.sample();
		});
		ctx.waitTicks(4);
		shoot("pearl_left_1");
		ctx.waitTicks(5);
		shoot("pearl_left_2");
		ctx.waitTicks(20);
		// Companion.
		ctx.runOnClient(mc -> mc.options.setCameraType(third));
		tour.command(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 180 10", PictureTour.SCENE_X - 3.5, tour.ground(PictureTour.SCENE_X - 4, PictureTour.SCENE_Z) + 1,
			PictureTour.SCENE_Z + 0.5));
		ctx.waitTicks(10);
		for (VoidSettings.CompanionStyle style : VoidSettings.CompanionStyle.values()) {
			if (style == VoidSettings.CompanionStyle.NONE) {
				continue;
			}
			ctx.runOnClient(mc -> vs.companion.set(style));
			ctx.waitTicks(15);
			shoot("companion_" + style.name().toLowerCase(Locale.ROOT));
		}
		ctx.runOnClient(mc -> dev.mordo.kairo.render.VoidActionFx.WORLD.companion.gold());
		ctx.waitTicks(10);
		shoot("companion_gold");
		ctx.waitTicks(50);
		ctx.runOnClient(mc -> {
			dev.mordo.kairo.render.VoidActionFx.WORLD.companion.pulse();
		});
		ctx.waitTicks(3);
		shoot("companion_pulse");
		ctx.runOnClient(mc -> {
			vs.companionFirstPerson.set(true);
			mc.options.setCameraType(first);
		});
		ctx.waitTicks(15);
		shoot("companion_first_person");
		ctx.runOnClient(mc -> vs.companion.set(VoidSettings.CompanionStyle.NONE));
		// Afterimages while sprinting.
		ctx.runOnClient(mc -> {
			vs.playerTrail.set(VoidSettings.TrailStyle.AFTERIMAGE);
			mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
		});
		ctx.getInput().holdKey(o -> o.keyUp);
		ctx.getInput().holdKey(o -> o.keySprint);
		ctx.waitTicks(12);
		shoot("afterimage_front");
		ctx.runOnClient(mc -> mc.options.setCameraType(third));
		ctx.waitTicks(4);
		shoot("afterimage_back");
		ctx.runOnClient(mc -> mc.player.setYRot(mc.player.getYRot() + 70));
		ctx.waitTicks(3);
		shoot("afterimage_side");
		ctx.getInput().releaseKey(o -> o.keyUp);
		ctx.getInput().releaseKey(o -> o.keySprint);
		ctx.runOnClient(mc -> vs.playerTrail.set(VoidSettings.TrailStyle.NONE));
		// Elytra with a rocket.
		tour.command("clear @p");
		tour.command("item replace entity @p armor.chest with elytra");
		tour.command("give @p firework_rocket[fireworks={flight_duration:2}] 64");
		for (VoidSettings.ElytraTrail style : VoidSettings.ElytraTrail.values()) {
			if (style == VoidSettings.ElytraTrail.NONE) {
				continue;
			}
			ctx.runOnClient(mc -> vs.elytraTrail.set(style));
			up(70, 180, 5);
			ctx.waitTicks(6);
			ctx.getInput().holdKeyFor(o -> o.keyJump, 2);
			ctx.waitTicks(12);
			String name = style.name().toLowerCase(Locale.ROOT);
			ctx.getInput().pressMouse(RIGHT);
			ctx.waitTicks(4);
			shoot("elytra_" + name + "_boost");
			ctx.waitTicks(12);
			shoot("elytra_" + name);
			ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
			ctx.waitTicks(2);
			shoot("elytra_" + name + "_front");
			ctx.runOnClient(mc -> mc.options.setCameraType(third));
		}
		ctx.runOnClient(mc -> {
			vs.elytraTrail.set(VoidSettings.ElytraTrail.NONE);
			mc.options.setCameraType(first);
		});
		tour.command("clear @p");
		tour.command("gamemode creative");
		tour.scene();
	}

	private void combat() {
		ctx.runOnClient(mc -> {
			vs.shieldFlare.set(true);
			vs.bowCharge.set(true);
			vs.maceSlam.set(true);
		});
		tour.hud(true);
		tour.command("gamemode survival");
		tour.command("item replace entity @p weapon.offhand with shield");
		ctx.waitTicks(10);
		ctx.getInput().holdMouse(RIGHT);
		ctx.waitTicks(15);
		shoot("shield_raised");
		// A zombie to the left really hits it.
		ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		for (double side : new double[] {-2, 0.4}) {
			var at = tour.ahead(side < -1 ? 0.6 : 1.6, side);
			int id = world.getServer().computeOnServer(server -> {
				var z = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(server.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
				z.snapTo(at.x, at.y, at.z, 0, 0);
				z.setNoAi(true);
				z.setSilent(true);
				server.overworld().addFreshEntity(z);
				return z.getId();
			});
			ctx.waitTicks(5);
			world.getServer().runOnServer(server -> {
				var z = (net.minecraft.world.entity.LivingEntity) server.overworld().getEntity(id);
				var p = server.getPlayerList().getPlayers().getFirst();
				p.getAbilities().invulnerable = false;
				boolean hurt = p.hurtServer(server.overworld(), server.overworld().damageSources().mobAttack(z), 4);
				dev.mordo.kairo.Kairo.LOGGER.info("CHECK shield: blocking {}, hurt {}, health {}, invulnerable {}, shield damage {}", p.isBlocking(), hurt,
					p.getHealth(), p.getAbilities().invulnerable, p.getOffhandItem().getDamageValue());
			});
			ctx.waitTicks(2);
			shoot("shield_hit_" + (side < -1 ? "left" : "front"));
			ctx.waitTicks(4);
			shoot("shield_hit_" + (side < -1 ? "left" : "front") + "_later");
			tour.clearMobs();
			tour.scene();
			tour.command("gamemode survival");
			ctx.waitTicks(5);
		}
		ctx.getInput().releaseMouse(RIGHT);
		tour.command("item replace entity @p weapon.offhand with air");
		tour.command("give @p arrow 64");
		tour.hold("bow");
		ctx.waitTicks(15);
		ctx.getInput().holdMouse(RIGHT);
		ctx.waitTicks(10);
		shoot("bow_half");
		ctx.waitTicks(12);
		shoot("bow_full");
		ctx.waitTicks(10);
		shoot("bow_held");
		ctx.getInput().releaseMouse(RIGHT);
		ctx.waitTicks(3);
		shoot("bow_shot");
		tour.hold("crossbow");
		ctx.waitTicks(15);
		ctx.getInput().holdMouse(RIGHT);
		ctx.waitTicks(18);
		shoot("crossbow_loading");
		ctx.waitTicks(10);
		shoot("crossbow_full");
		ctx.getInput().releaseMouse(RIGHT);
		ctx.waitTicks(10);
		shoot("crossbow_loaded");
		ctx.getInput().pressMouse(RIGHT);
		ctx.waitTicks(2);
		shoot("crossbow_shot");
		// A real smash: up in the air with a mace, down onto a zombie.
		for (int height : new int[] {4, 14}) {
			tour.scene(PictureTour.YAW, 35);
			tour.command("gamemode survival");
			tour.command("effect give @p resistance 30 4 true");
			tour.hold("mace");
			int id = tour.dummy(1.6, 20);
			up(height, 180, 60);
			for (int i = 0; i < 80; i++) {
				boolean near = ctx.computeOnClient(mc -> mc.player.fallDistance > 2 && mc.level.getEntity(id) != null && mc.player.distanceTo(mc.level.getEntity(id)) < 2.9);
				if (near) {
					ctx.runOnClient(mc -> mc.gameMode.attack(mc.player, mc.level.getEntity(id)));
					break;
				}
				ctx.waitTick();
			}
			ctx.waitTicks(3);
			shoot("mace_" + height + "_first");
			ctx.waitTicks(5);
			shoot("mace_" + height + "_after");
			ctx.waitTicks(25);
			dev.mordo.kairo.Kairo.LOGGER.info("CHECK mace {}: target {}", height, ctx.computeOnClient(mc -> String.valueOf(mc.level.getEntity(id))));
			tour.clearMobs();
			tour.scene(PictureTour.YAW, 25);
			ctx.runOnClient(mc -> dev.mordo.kairo.render.MaceSlam.sample());
			ctx.waitTicks(height == 4 ? 3 : 9);
			shoot("mace_sample_" + height);
			ctx.waitTicks(30);
		}
		tour.command("clear @p");
		tour.hud(false);
	}

	private void death() {
		for (float age : new float[] {0.1f, 0.23f, 0.45f, 0.65f, 0.9f}) {
			tour.scene();
			ctx.runOnClient(mc -> {
				vs.deathShatter.set(true);
				DeathFx.testAge = age;
			});
			tour.hud(true);
			tour.command("gamemode survival");
			ctx.waitTicks(5);
			tour.command("kill @p");
			ctx.waitFor(mc -> mc.gui.screen() instanceof DeathScreen);
			ctx.waitTicks(3);
			shoot("death_" + Math.round(age * 100));
			ctx.waitTicks(22);
			ctx.runOnClient(mc -> {
				DeathFx.testAge = -1;
				mc.player.respawn();
				mc.gui.setScreen(null);
			});
			ctx.waitTicks(30);
		}
		// The restyled screen: waiting, ready, and the pointer on Respawn; then the beam.
		ctx.runOnClient(mc -> {
			vs.deathShatter.set(false);
			vs.deathScreen.set(true);
			vs.respawnBeam.set(true);
		});
		tour.scene();
		tour.command("gamemode survival");
		ctx.waitTicks(5);
		tour.command("kill @p");
		ctx.waitFor(mc -> mc.gui.screen() instanceof DeathScreen);
		ctx.waitTicks(8);
		shoot("death_screen_waiting");
		ctx.waitTicks(25);
		shoot("death_screen_ready");
		ctx.getInput().setCursorPos(800, 900 / 4.0 + 82 * ctx.computeOnClient(mc -> mc.getWindow().getGuiScale()));
		ctx.waitTicks(5);
		shoot("death_screen_hover");
		ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
		ctx.getInput().pressMouse(LEFT);
		ctx.waitFor(mc -> mc.player != null && !mc.player.isDeadOrDying());
		ctx.getInput().setCursorPos(4, 4);
		ctx.waitTicks(9);
		shoot("respawn_beam_1");
		ctx.waitTicks(8);
		shoot("respawn_beam_2");
		ctx.waitTicks(10);
		shoot("respawn_beam_3");
		ctx.waitTicks(40);
		ctx.runOnClient(mc -> {
			mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
			DeathFx.sample();
		});
		ctx.waitTicks(10);
		shoot("respawn_beam_first_person");
		ctx.waitTicks(40);
		tour.hud(false);
	}
}
