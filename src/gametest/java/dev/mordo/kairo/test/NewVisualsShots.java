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
		tour.command("tp @p ~ 215 ~ 180 25");
		ctx.runOnClient(mc -> mc.player.getAbilities().flying = true);
		ctx.waitTicks(40);
		shoot("clouds_neon_above");
		ctx.runOnClient(mc -> vs.cloudStyle.set(VoidSettings.CloudStyle.GLOW));
		ctx.waitTicks(10);
		shoot("clouds_glow_above");
		tour.command("tp @p ~ 193 ~ 180 5");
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
		tour.command("tp @p ~ ~45 ~");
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
		tour.hud(false);
	}
}
