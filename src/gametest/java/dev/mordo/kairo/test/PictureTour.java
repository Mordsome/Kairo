package dev.mordo.kairo.test;

import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Edition;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The picture test (-Ppictures): one fixed scene (the same seed, place, time, weather and camera), then every choice
 * applied in turn and shot as a small JPEG (480 x 270) into the source set that ships it. Kairo's run takes main,
 * Animations and Combat Effects; Kairo Void's run takes Void's own.
 */
final class PictureTour {
	static final String SEED = "kairo";
	static final int W = 480;
	static final int H = 270;

	private ClientGameTestContext ctx;
	private Path src;

	/** The same scene and helpers in a world another tour made. */
	static PictureTour in(ClientGameTestContext ctx, TestSingleplayerContext world) {
		PictureTour t = new PictureTour();
		t.ctx = ctx;
		t.world = world;
		return t;
	}

	static boolean wanted() {
		return System.getProperty("kairo.pictures") != null;
	}

	void run(ClientGameTestContext ctx) {
		this.ctx = ctx;
		this.src = Path.of(System.getProperty("kairo.pictures"));
		ctx.getInput().resizeWindow(1280, 720);
		ctx.waitFor(mc -> mc.gui.overlay() == null);
		ctx.runOnClient(mc -> {
			ClientSettings s = ClientSettings.INSTANCE;
			s.onboarded.set(true);
			s.musicNoticeShown.set(true);
			s.addonsNoticeShown.set(true);
			mc.options.pauseOnLostFocus = false;
		});
		try (TestSingleplayerContext world = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(PictureTour::settings).create()) {
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule advance_weather false");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule mob_griefing false");
			world.getServer().runCommand("gamerule send_command_feedback false");
			world.getServer().runCommand("gamerule show_death_messages false");
			world.getServer().runCommand("gamerule show_advancement_messages false");
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("time set 2000");
			world.getConnection().waitForChunksRender();
			ctx.waitTicks(40);
			if (System.getProperty("kairo.pictures.scout") != null) {
				scout(world);
				return;
			}
			this.world = world;
			if (AddonPreviewShots.wanted()) {
				new AddonPreviewShots(this, Path.of(System.getProperty("kairo.addonpreviews"))).run();
				return;
			}
			if (Edition.isVoid()) {
				new VoidPictureShots(this).run();
			} else {
				kairo();
			}
			themes();
		}
		if (!Edition.isVoid()) {
			menus();
		}
		missing();
	}

	TestSingleplayerContext world;

	// ---- the fixed scene ----

	static final int SCENE_X = 512;
	static final int SCENE_Z = -64;
	/** Looking north over the meadow, a little down. */
	static final float YAW = 180;
	static final float PITCH = 3;

	ClientGameTestContext ctx() {
		return ctx;
	}

	int ground(int x, int z) {
		return world.getServer().computeOnServer(server -> {
			var level = server.overworld();
			level.getChunk(x >> 4, z >> 4); // loads it, so the height is real
			return level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		});
	}

	/** Back to the scene's place and camera, in creative, first person. */
	void scene() {
		scene(YAW, PITCH);
	}

	void scene(float yaw, float pitch) {
		int y = ground(SCENE_X, SCENE_Z);
		command("gamemode creative");
		command(String.format(java.util.Locale.ROOT, "tp @p %.1f %d %.1f %.1f %.1f", SCENE_X + 0.5, y, SCENE_Z + 0.5, yaw, pitch));
		ctx.runOnClient(mc -> {
			mc.gui.hud.getChat().clearMessages(false);
			mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
			mc.player.getAbilities().flying = false;
			mc.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
			mc.player.setYRot(yaw);
			mc.player.setXRot(pitch);
		});
		hold("air");
		world.getConnection().waitForChunksRender();
		ctx.waitTicks(4);
	}

	void command(String c) {
		world.getServer().runCommand(c);
	}

	void time(int t) {
		command("time set " + t);
	}

	void hold(String item) {
		command("item replace entity @p weapon.mainhand with " + item);
	}

	/** A point {@code ahead} blocks in front of the camera, on the ground. */
	net.minecraft.world.phys.Vec3 ahead(double ahead, double side) {
		double x = SCENE_X + 0.5 + side;
		double z = SCENE_Z + 0.5 - ahead;
		return new net.minecraft.world.phys.Vec3(x, ground((int) Math.floor(x), (int) Math.floor(z)), z);
	}

	/** A still zombie (helmet on, so the sun doesn't burn it) {@code ahead} blocks away, facing the camera. */
	int dummy(double ahead, float health) {
		net.minecraft.world.phys.Vec3 at = ahead(ahead, 0);
		int id = world.getServer().computeOnServer(server -> {
			var level = server.overworld();
			var zombie = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			zombie.snapTo(at.x, at.y, at.z, 0, 0);
			zombie.setYHeadRot(0);
			zombie.setYBodyRot(0);
			zombie.setNoAi(true);
			zombie.setSilent(true);
			zombie.setPersistenceRequired();
			zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
			zombie.setHealth(health);
			level.addFreshEntity(zombie);
			return zombie.getId();
		});
		ctx.waitTicks(10);
		return id;
	}

	/** Hits the entity with the held item, from the client, at full strength. */
	void attack(int id) {
		ctx.waitTicks(20);
		ctx.runOnClient(mc -> {
			var target = mc.level.getEntity(id);
			if (target != null) {
				mc.gameMode.attack(mc.player, target);
				mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
			}
		});
	}

	void clearMobs() {
		world.getServer().runOnServer(server -> {
			java.util.List<net.minecraft.world.entity.Entity> all = new java.util.ArrayList<>();
			server.overworld().getAllEntities().forEach(all::add);
			for (var e : all) {
				if (e != null && !(e instanceof net.minecraft.world.entity.player.Player)) {
					e.discard();
				}
			}
		});
		ctx.waitTicks(30);
	}

	void explode(double ahead) {
		net.minecraft.world.phys.Vec3 at = ahead(ahead, 0);
		world.getServer().runOnServer(server -> server.overworld().explode(null, at.x, at.y + 1, at.z, 3.0f,
			net.minecraft.world.level.Level.ExplosionInteraction.NONE));
	}

	/** An arrow flying across the view, left to right, as if you shot it. */
	void arrow() {
		net.minecraft.world.phys.Vec3 at = ahead(7, -6);
		world.getServer().runOnServer(server -> {
			var level = server.overworld();
			var player = server.getPlayerList().getPlayers().getFirst();
			var arrow = new net.minecraft.world.entity.projectile.arrow.Arrow(level, at.x, at.y + 2.2, at.z,
				new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null);
			arrow.setOwner(player);
			arrow.setNoGravity(true);
			arrow.shoot(1, 0.02, 0.12, 0.9f, 0);
			level.addFreshEntity(arrow);
		});
	}

	// ---- Kairo's run: main, Animations and Combat Effects ----

	private void kairo() {
		dev.mordo.kairo.core.GameVisuals v = dev.mordo.kairo.core.GameVisuals.INSTANCE;
		hud(false);
		scene();
		ctx.waitTicks(40);
		for (var f : dev.mordo.kairo.core.GameVisuals.Filter.values()) {
			ctx.runOnClient(mc -> v.filter.set(f));
			ctx.waitTicks(8);
			shoot("main", dev.mordo.kairo.gui.pictures.Pictures.key("filter", f));
		}
		ctx.runOnClient(mc -> v.filter.reset());

		// Whole-world mods: Fullbright at night, a sunset, rain.
		var fullbright = dev.mordo.kairo.core.ModuleManager.get(dev.mordo.kairo.mods.Fullbright.class);
		time(18000);
		ctx.runOnClient(mc -> {
			fullbright.fade.set(0.0);
			fullbright.enabled.set(true);
		});
		ctx.waitTicks(20);
		shoot("main", "world/fullbright");
		ctx.runOnClient(mc -> {
			fullbright.enabled.set(false);
			fullbright.fade.reset();
		});
		time(2000);
		var timeChanger = dev.mordo.kairo.core.ModuleManager.get(dev.mordo.kairo.mods.TimeChanger.class);
		ctx.runOnClient(mc -> {
			timeChanger.hour.set(18.2);
			timeChanger.enabled.set(true);
		});
		ctx.waitTicks(30);
		shoot("main", "world/time_changer");
		ctx.runOnClient(mc -> {
			timeChanger.enabled.set(false);
			timeChanger.hour.reset();
		});
		var weather = dev.mordo.kairo.core.ModuleManager.get(dev.mordo.kairo.mods.WeatherChanger.class);
		ctx.runOnClient(mc -> {
			weather.fade.set(0.0);
			weather.weather.set(dev.mordo.kairo.mods.WeatherChanger.Weather.RAIN);
			weather.enabled.set(true);
		});
		ctx.waitTicks(60);
		shoot("main", "world/weather_changer");
		ctx.runOnClient(mc -> {
			weather.enabled.set(false);
			weather.weather.reset();
			weather.fade.reset();
		});
		ctx.waitTicks(40);

		// HUD presets, with the HUD on.
		hud(true);
		for (var preset : dev.mordo.kairo.hud.HudPresets.ALL) {
			ctx.runOnClient(mc -> dev.mordo.kairo.hud.HudPresets.apply(preset));
			ctx.waitTicks(10);
			shoot("main", dev.mordo.kairo.gui.pictures.PictureKeys.hud(preset.id()));
		}
		ctx.runOnClient(mc -> dev.mordo.kairo.hud.HudPresets.apply(dev.mordo.kairo.hud.HudPresets.ALL.get(0)));
		hud(false);

		// Jumps, from behind.
		for (var j : dev.mordo.kairo.core.GameVisuals.JumpEffect.values()) {
			scene(YAW, 18);
			ctx.runOnClient(mc -> {
				v.jumpEffect.set(j);
				mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
			});
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> mc.player.jumpFromGround());
			ctx.waitTicks(3);
			shoot("main", dev.mordo.kairo.gui.pictures.Pictures.key("jump", j));
		}
		ctx.runOnClient(mc -> v.jumpEffect.reset());

		for (var e : dev.mordo.kairo.core.GameVisuals.ExplosionStyle.values()) {
			scene();
			ctx.runOnClient(mc -> v.explosionStyle.set(e));
			explode(9);
			ctx.waitTicks(3);
			shoot("main", dev.mordo.kairo.gui.pictures.Pictures.key("explosion", e));
			ctx.waitTicks(40);
		}
		ctx.runOnClient(mc -> v.explosionStyle.reset());

		for (var t : dev.mordo.kairo.core.GameVisuals.ProjectileTrail.values()) {
			scene();
			ctx.runOnClient(mc -> v.projectileTrail.set(t));
			arrow();
			ctx.waitTicks(9);
			shoot("main", dev.mordo.kairo.gui.pictures.Pictures.key("projectile", t));
			clearMobs();
		}
		ctx.runOnClient(mc -> v.projectileTrail.reset());

		if (dev.mordo.kairo.api.Features.ANIMATIONS.has()) {
			animations(v);
		} else {
			dev.mordo.kairo.Kairo.LOGGER.warn("PICTURES: no Animations part (add -Pparts=animations,combat-effects)");
		}
		if (dev.mordo.kairo.api.Features.COMBAT_EFFECTS.has()) {
			combat(v);
		} else {
			dev.mordo.kairo.Kairo.LOGGER.warn("PICTURES: no Combat Effects part (add -Pparts=animations,combat-effects)");
		}
	}

	/** Your hand and what it holds, with no HUD. */
	void handShots(boolean on) {
		hud(on);
		ctx.runOnClient(mc -> {
			dev.mordo.kairo.gui.pictures.Pictures.hideHud = on;
			var crosshair = dev.mordo.kairo.core.ModuleManager.get(dev.mordo.kairo.mods.Crosshair.class).enabled;
			if (on) {
				crosshair.set(false);
			} else {
				crosshair.reset();
			}
			dev.mordo.kairo.hud.HudPresets.apply(dev.mordo.kairo.hud.HudPresets.ALL.get(on ? 3 : 0));
		});
	}

	private void animations(dev.mordo.kairo.core.GameVisuals v) {
		handShots(true);
		for (var style : dev.mordo.kairo.core.GameVisuals.SwingStyle.values()) {
			scene();
			hold("minecraft:netherite_sword");
			ctx.runOnClient(mc -> v.swingStyle.set(style));
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true));
			ctx.waitTicks(2);
			shoot("animations", dev.mordo.kairo.gui.pictures.Pictures.key("swing", style));
		}
		ctx.runOnClient(mc -> v.swingStyle.reset());
		for (var style : dev.mordo.kairo.core.GameVisuals.MiningStyle.values()) {
			scene(YAW, 0);
			// A block at eye height, straight ahead, so the crosshair is on it.
			int feet = ground(SCENE_X, SCENE_Z);
			String block = String.format(java.util.Locale.ROOT, "%d %d %d", SCENE_X, feet + 1, SCENE_Z - 2);
			command("setblock " + block + " minecraft:obsidian");
			command("gamemode survival");
			hold("minecraft:diamond_pickaxe");
			ctx.runOnClient(mc -> v.miningStyle.set(style));
			ctx.waitTicks(10);
			ctx.getInput().holdMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(14);
			shoot("animations", dev.mordo.kairo.gui.pictures.Pictures.key("mining", style));
			ctx.getInput().releaseMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
			command("setblock " + block + " minecraft:air");
		}
		ctx.runOnClient(mc -> v.miningStyle.reset());
		for (var style : dev.mordo.kairo.core.GameVisuals.InspectStyle.values()) {
			scene();
			hold("minecraft:netherite_sword");
			ctx.runOnClient(mc -> v.inspectStyle.set(style));
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> dev.mordo.kairo.animations.HandAnimations.inspect());
			ctx.waitTicks(12);
			shoot("animations", dev.mordo.kairo.gui.pictures.Pictures.key("inspect", style));
			ctx.waitTicks(40);
		}
		ctx.runOnClient(mc -> v.inspectStyle.reset());
		for (var shine : dev.mordo.kairo.core.GameVisuals.HeldShine.values()) {
			scene();
			hold("minecraft:diamond_sword");
			ctx.runOnClient(mc -> v.heldShine.set(shine));
			ctx.waitTicks(15);
			shoot("animations", dev.mordo.kairo.gui.pictures.Pictures.key("shine", shine));
		}
		ctx.runOnClient(mc -> v.heldShine.reset());
		for (var glint : dev.mordo.kairo.core.GameVisuals.GlintColor.values()) {
			scene();
			hold("minecraft:netherite_sword[minecraft:enchantments={\"minecraft:sharpness\":5}]");
			ctx.runOnClient(mc -> v.glintColor.set(glint));
			ctx.waitTicks(15);
			shoot("animations", dev.mordo.kairo.gui.pictures.Pictures.key("glint", glint));
		}
		ctx.runOnClient(mc -> v.glintColor.reset());
		handShots(false);
	}

	private void combat(dev.mordo.kairo.core.GameVisuals v) {
		handShots(true);
		for (var burst : dev.mordo.kairo.core.GameVisuals.HitBurst.values()) {
			scene();
			hold("minecraft:netherite_axe");
			ctx.runOnClient(mc -> v.hitBurst.set(burst));
			int id = dummy(2.6, 20);
			attack(id);
			ctx.waitTicks(5);
			shoot("combatEffects", dev.mordo.kairo.gui.pictures.Pictures.key("hit", burst));
			clearMobs();
		}
		ctx.runOnClient(mc -> v.hitBurst.reset());
		for (var kill : dev.mordo.kairo.core.GameVisuals.KillEffect.values()) {
			scene();
			hold("minecraft:netherite_axe");
			ctx.runOnClient(mc -> v.killEffect.set(kill));
			int id = dummy(3.2, 1);
			attack(id);
			ctx.waitTicks(6);
			shoot("combatEffects", dev.mordo.kairo.gui.pictures.Pictures.key("kill", kill));
			clearMobs();
		}
		ctx.runOnClient(mc -> v.killEffect.reset());
		handShots(false);
	}

	// ---- main menus (out of the world) ----

	private void menus() {
		var s = ClientSettings.INSTANCE;
		var m = dev.mordo.kairo.core.MainMenuSettings.INSTANCE;
		String[] ids = {"classic", "dock", "orbit", "vanilla"};
		dev.mordo.kairo.core.MainMenuSettings.Layout[] layouts = {dev.mordo.kairo.core.MainMenuSettings.Layout.CLASSIC,
			dev.mordo.kairo.core.MainMenuSettings.Layout.DOCK, dev.mordo.kairo.core.MainMenuSettings.Layout.ORBIT, null};
		for (int i = 0; i < ids.length; i++) {
			var layout = layouts[i];
			ctx.runOnClient(mc -> {
				s.customMainMenu.set(layout != null);
				if (layout != null) {
					m.layout.set(layout);
				}
			});
			ctx.runOnClient(mc -> dev.mordo.kairo.gui.main.MainScreens.testOverride = true);
			ctx.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
			ctx.runOnClient(mc -> dev.mordo.kairo.gui.main.MainScreens.testOverride = false);
			ctx.getInput().setCursorPos(2, 2);
			ctx.waitTicks(90);
			shoot("main", dev.mordo.kairo.gui.pictures.PictureKeys.menu(ids[i]));
		}
		ctx.runOnClient(mc -> {
			s.customMainMenu.reset();
			m.layout.reset();
		});
	}

	/** Fails the run if this edition's pictures aren't all there. */
	private void missing() {
		java.util.List<String> missing = new java.util.ArrayList<>();
		java.util.Map<String, java.util.List<String>> required = new java.util.LinkedHashMap<>();
		if (Edition.isVoid()) {
			required.put("void", dev.mordo.kairo.gui.pictures.VoidPictures.required());
		} else {
			required.putAll(dev.mordo.kairo.gui.pictures.PictureKeys.required());
		}
		required.forEach((set, keys) -> keys.forEach(key -> {
			if (!Files.isRegularFile(src.resolve(set).resolve("resources/assets/kairo/pictures").resolve(key + ".jpg"))) {
				missing.add(set + ": " + key);
			}
		}));
		if (!missing.isEmpty()) {
			throw new AssertionError("Pictures not taken: " + missing);
		}
	}

	static void settings(WorldCreationUiState s) {
		s.setSeed(SEED);
		s.setWorldType(s.getNormalPresetList().getFirst());
		s.setAllowCommands(true);
		s.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
		s.setGenerateStructures(false);
	}

	/** Shots in a few biomes in four directions, to pick the scene. */
	private void scout(TestSingleplayerContext world) {
		hud(false);
		String[] biomes = {"meadow", "plains", "sunflower_plains", "cherry_grove", "savanna"};
		for (String biome : biomes) {
			net.minecraft.core.BlockPos at = world.getServer().computeOnServer(server -> {
				var level = server.overworld();
				var found = level.findClosestBiome3d(h -> h.is(net.minecraft.resources.Identifier.withDefaultNamespace(biome)),
					net.minecraft.core.BlockPos.ZERO, 3000, 32, 64);
				return found == null ? null : found.getFirst();
			});
			if (at == null) {
				continue;
			}
			world.getServer().runCommand("tp @p " + at.getX() + " 250 " + at.getZ());
			ctx.waitTicks(5);
			world.getServer().runCommand("spreadplayers " + at.getX() + " " + at.getZ() + " 0 1 false @p");
			world.getConnection().waitForChunksRender();
			ctx.waitTicks(30);
			for (int yaw = 0; yaw < 360; yaw += 90) {
				int y = yaw;
				ctx.runOnClient(mc -> {
					mc.player.setYRot(y);
					mc.player.setXRot(4);
				});
				world.getConnection().waitForChunksRender();
				ctx.waitTicks(10);
				ctx.takeScreenshot("biome_" + biome + "_" + at.getX() + "_" + at.getZ() + "_" + y);
			}
		}
	}

	/** Takes the screenshot and saves it as {@code <set>/resources/assets/kairo/pictures/<key>.jpg}. */
	void shoot(String set, String key) {
		if (set.equals("void") && dev.mordo.kairo.gui.pictures.VoidPictures.FULL.contains(key)) {
			// Shown over the whole first-start screen: also a sharp 1920 x 1080 copy under full/.
			ctx.getInput().resizeWindow(1920, 1080);
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> mc.gui.toastManager().clear());
			Path big = ctx.takeScreenshot("picture_full_" + key.replace('/', '_'));
			ctx.getInput().resizeWindow(1280, 720);
			ctx.waitTicks(10);
			try {
				save(ImageIO.read(big.toFile()), src.resolve(set).resolve("resources/assets/kairo/pictures/full").resolve(key + ".jpg"), 1920, 1080);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		ctx.runOnClient(mc -> mc.gui.toastManager().clear());
		Path png = ctx.takeScreenshot("picture_" + key.replace('/', '_'));
		try {
			save(ImageIO.read(png.toFile()), src.resolve(set).resolve("resources/assets/kairo/pictures").resolve(key + ".jpg"));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Crops to 16:9, scales down in halves (sharp but not jagged) and writes a JPEG. */
	static void save(BufferedImage source, Path out) throws IOException {
		save(source, out, W, H);
	}

	/** The same, at w x h (the addons' launcher pictures are 1280 x 720). */
	static void save(BufferedImage source, Path out, int W, int H) throws IOException {
		int sw = source.getWidth();
		int sh = source.getHeight();
		int cw = sw;
		int ch = Math.round(sw * 9 / 16f);
		if (ch > sh) {
			ch = sh;
			cw = Math.round(sh * 16 / 9f);
		}
		BufferedImage image = source.getSubimage((sw - cw) / 2, (sh - ch) / 2, cw, ch);
		while (image.getWidth() > W * 2) {
			image = scale(image, image.getWidth() / 2, image.getHeight() / 2);
		}
		image = scale(image, W, H);
		Files.createDirectories(out.getParent());
		ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
		ImageWriteParam param = writer.getDefaultWriteParam();
		param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
		param.setCompressionQuality(0.84f);
		Files.deleteIfExists(out);
		try (ImageOutputStream stream = ImageIO.createImageOutputStream(out.toFile())) {
			writer.setOutput(stream);
			writer.write(null, new IIOImage(image, null, null), param);
		} finally {
			writer.dispose();
		}
	}

	private static BufferedImage scale(BufferedImage in, int w, int h) {
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.drawImage(in, 0, 0, w, h, null);
		g.dispose();
		return out;
	}

	/** Look → Themes: each built-in theme's card, the ring screen with its corners and HUD mods over the fixed scene. */
	private void themes() {
		String set = Edition.isVoid() ? "void" : "main";
		scene();
		hud(true);
		for (dev.mordo.kairo.gui.look.Themes.Theme t : ctx.computeOnClient(mc -> dev.mordo.kairo.gui.look.Themes.all())) {
			if (t.picture() == null || t.id().startsWith("addon:")) {
				continue;
			}
			ctx.runOnClient(mc -> dev.mordo.kairo.gui.look.Themes.use(t));
			ctx.setScreen(() -> dev.mordo.kairo.gui.menu.MenuScreen.openOn(dev.mordo.kairo.gui.menu.MenuScreen::ring, null));
			ctx.getInput().setCursorPos(2, 2);
			ctx.waitTicks(60);
			shoot(set, t.picture());
			ctx.setScreen(() -> null);
		}
		ctx.runOnClient(mc -> dev.mordo.kairo.gui.look.Themes.use(dev.mordo.kairo.gui.look.Themes.all().getFirst()));
		hud(false);
	}

	/** Minecraft's own F1: the HUD on or off. */
	void hud(boolean shown) {
		ctx.runOnClient(mc -> {
			if (mc.gui.hud.isHidden() == shown) {
				mc.gui.hud.toggle();
			}
		});
	}

	static String edition() {
		return Edition.isVoid() ? "void" : "kairo";
	}
}
