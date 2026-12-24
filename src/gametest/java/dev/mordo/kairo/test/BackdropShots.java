package dev.mordo.kairo.test;

import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.api.Addons;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.MainMenuSettings;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.gui.main.MainMenuScreen;
import dev.mordo.kairo.gui.main.MainMenuSettingsScreen;
import dev.mordo.kairo.gui.menu.LookPage;
import dev.mordo.kairo.gui.menu.MenuScreen;
import dev.mordo.kairo.render.background.Backdrops;
import dev.mordo.kairo.render.background.Backgrounds;
import dev.mordo.kairo.render.background.MenuBackground;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * The backgrounds addons add (run with build/tour-050-look = "backdrops" and -Paddons=<Custom Backgrounds' jar>): each
 * one on its own after the mouse moved and clicked (also the pictures for the picker), then the picker, own pictures,
 * a background per menu, Reduce motion and coming back to Kairo's own.
 */
final class BackdropShots {
	/** Nothing but the background. */
	private static final class Bare extends dev.mordo.kairo.port.PortScreen {
		Bare() {
			super(Component.literal("background"));
		}

		@Override
		protected void drawScreen(GuiGraphicsExtractor g, float partialTick) {
			drawPanorama(g, partialTick);
		}
	}

	private final ClientGameTestContext ctx;
	private final String e;

	BackdropShots(ClientGameTestContext ctx, String e) {
		this.ctx = ctx;
		this.e = e;
	}

	void run() {
		MainMenuSettings m = MainMenuSettings.INSTANCE;
		List<Backgrounds.Entry> all = ctx.computeOnClient(mc -> {
			Kairo.LOGGER.info("CHECK backdrops: picked after installing: {}", m.background.get());
			ClientSettings.INSTANCE.onboarded.set(true);
			m.backgroundDim.set(0.0);
			return Addons.backdropEntries();
		});
		int[] window = ctx.computeOnClient(mc -> new int[]{mc.getWindow().getScreenWidth(), mc.getWindow().getScreenHeight()});
		boolean ok = !all.isEmpty();
		for (Backgrounds.Entry entry : all) {
			String id = entry.id().substring(entry.id().indexOf('/') + 1);
			if (id.equals("your-pictures")) {
				continue;
			}
			ctx.runOnClient(mc -> {
				m.background.set(entry.id());
				mc.gui.setScreen(new Bare());
			});
			ctx.waitTicks(24);
			moveAndClick(window);
			ctx.takeScreenshot("backdrop_" + e + "_" + id);
			boolean alive = ctx.computeOnClient(mc -> Addons.backdrop(entry.id()) != null && MenuBackground.choice().equals(entry.id()));
			Kairo.LOGGER.info("CHECK backdrop {}: alive {}", id, alive);
			ok &= alive;
		}
		rest(m, window);
		Kairo.LOGGER.info("CHECK backdrops all alive: {}", ok);
		if (!ok) {
			throw new AssertionError("a backdrop failed (see the log)");
		}
	}

	/** Milliseconds from the start of the backdrop to its end on the graphics card (the fastest of a few frames). */
	private double cost() {
		if (!ctx.computeOnClient(mc -> com.mojang.blaze3d.systems.RenderSystem.getDevice().getDeviceInfo().backendName()).equals("OpenGL")) {
			return -1; // only OpenGL can be waited for like this
		}
		double best = Double.MAX_VALUE;
		for (int i = 0; i < 6; i++) {
			ctx.runOnClient(mc -> Backdrops.timeNext = org.lwjgl.opengl.GL11::glFinish);
			ctx.waitTicks(1);
			long nanos = Backdrops.timed;
			if (nanos > 0) {
				best = Math.min(best, nanos / 1e6);
			}
		}
		return best;
	}

	private void moveAndClick(int[] window) {
		for (int i = 0; i <= 24; i++) {
			double f = i / 24.0;
			ctx.getInput().setCursorPos(window[0] * (0.2 + 0.42 * f), window[1] * (0.62 - 0.22 * Math.sin(f * 5)));
			ctx.waitTick();
			if (i == 8 || i == 20) {
				ctx.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
			}
		}
		ctx.waitTicks(6);
	}

	private void set(String backdrop, String setting, String value) {
		ctx.runOnClient(mc -> {
			for (Setting<?> s : Addons.backdrop("addon:custom-backgrounds/" + backdrop).settings()) {
				if (s.id().equals(setting)) {
					s.loadNormal(com.google.gson.JsonParser.parseString(value));
				}
			}
		});
	}

	private void bare(String backdrop, String name) {
		ctx.runOnClient(mc -> {
			MainMenuSettings.INSTANCE.background.set("addon:custom-backgrounds/" + backdrop);
			mc.gui.setScreen(new Bare());
		});
		ctx.waitTicks(20);
		ctx.takeScreenshot("backdrop_" + e + "_x_" + name);
	}

	private void rest(MainMenuSettings m, int[] window) {
		for (String season : new String[]{"SPRING", "SUMMER", "AUTUMN"}) {
			set("seasons", "season", '"' + season + '"');
			bare("seasons", "season_" + season.toLowerCase(java.util.Locale.ROOT));
		}
		for (String clock : new String[]{"MORNING", "NOON", "EVENING"}) {
			set("day-night", "clock", '"' + clock + '"');
			bare("day-night", "clock_" + clock.toLowerCase(java.util.Locale.ROOT));
		}
		for (String wall : new String[]{"DEEPSLATE", "NETHER"}) {
			set("blocks", "wall", '"' + wall + '"');
			bare("blocks", "wall_" + wall.toLowerCase(java.util.Locale.ROOT));
		}
		// Own pictures: none yet, then two that change, then weather.
		bare("your-pictures", "own_none");
		ctx.runOnClient(mc -> {
			try {
				Path dir = MenuBackground.folder();
				Files.createDirectories(dir);
				ImageIO.write(picture(new Color(0x2B3A67), new Color(0xE98A5B)), "png", dir.resolve("a_evening.png").toFile());
				ImageIO.write(picture(new Color(0x0F4C45), new Color(0xBFE3A0)), "png", dir.resolve("b_forest.png").toFile());
				Backgrounds.rescanSoon();
			} catch (java.io.IOException ex) {
				throw new RuntimeException(ex);
			}
		});
		set("your-pictures", "every", "5");
		set("your-pictures", "weather", "\"SNOW\"");
		ctx.waitTicks(60); // real time for the folder and the files
		bare("your-pictures", "own_snow");
		ctx.waitTicks(116);
		ctx.takeScreenshot("backdrop_" + e + "_x_own_next");
		set("your-pictures", "weather", "\"RAIN\"");
		ctx.waitTicks(20);
		ctx.takeScreenshot("backdrop_" + e + "_x_own_rain");

		// The picker with its options, and the main menu itself.
		for (String id : new String[]{"your-pictures", "fireflies"}) {
			ctx.runOnClient(mc -> {
				m.background.set("addon:custom-backgrounds/" + id);
				mc.gui.setScreen(new MainMenuSettingsScreen(null));
			});
			ctx.waitTicks(25);
			ctx.takeScreenshot("backdrop_" + e + "_x_picker_" + id);
		}
		ctx.runOnClient(mc -> mc.gui.setScreen(new MainMenuScreen()));
		ctx.waitTicks(35);
		ctx.takeScreenshot("backdrop_" + e + "_x_main_menu");

		// A menu with its own background, and Look's page for it.
		var tab = ctx.computeOnClient(mc -> Addons.visualsTabs().stream().filter(t -> t.name().equals("Backgrounds")).findFirst().orElseThrow());
		ctx.runOnClient(mc -> {
			((dev.mordo.kairo.core.settings.ChoiceSetting) tab.settings().stream().filter(s -> s.name().equals("Multiplayer")).findFirst().orElseThrow()).set("addon:custom-backgrounds/rain");
			mc.gui.setScreen(new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(new MainMenuScreen()));
		});
		ctx.waitTicks(25);
		boolean own = ctx.computeOnClient(mc -> MenuBackground.choice().equals("addon:custom-backgrounds/rain"));
		ctx.takeScreenshot("backdrop_" + e + "_x_multiplayer");
		ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(menu -> menu.look().at("Backgrounds"), new MainMenuScreen())));
		ctx.waitTicks(25);
		boolean back = ctx.computeOnClient(mc -> MenuBackground.choice().equals("addon:custom-backgrounds/fireflies"));
		ctx.takeScreenshot("backdrop_" + e + "_x_look_page");
		Kairo.LOGGER.info("CHECK backdrops per menu: multiplayer has its own {}, Kairo's menu the main one {}", own, back);

		// Reduce motion: everything stands still.
		ctx.runOnClient(mc -> ClientSettings.INSTANCE.reduceMotion.set(true));
		for (String id : new String[]{"fireworks", "constellations", "paint", "fireflies", "music"}) {
			bare(id, "still_" + id);
		}
		ctx.runOnClient(mc -> ClientSettings.INSTANCE.reduceMotion.set(false));

		// An addon that's gone: Kairo's own background, the choice kept.
		boolean gone = ctx.computeOnClient(mc -> {
			m.background.set("addon:not-there/x");
			mc.gui.setScreen(new Bare());
			return MenuBackground.choice().equals(MainMenuSettings.VANILLA_BACKGROUND) && m.background.get().equals("addon:not-there/x");
		});
		ctx.waitTicks(20);
		ctx.takeScreenshot("backdrop_" + e + "_x_gone");
		Kairo.LOGGER.info("CHECK backdrops addon gone: Kairo's own background, choice kept {}", gone);
		moving(m);
		// What each one costs the graphics card.
		for (Backgrounds.Entry entry : ctx.computeOnClient(mc -> Addons.backdropEntries())) {
			ctx.runOnClient(mc -> {
				m.background.set(entry.id());
				mc.gui.setScreen(new Bare());
			});
			ctx.waitTicks(10);
			// Inside real frames: 40 frames with the backdrop, timed by the graphics card itself.
			double ms = cost();
			Kairo.LOGGER.info("CHECK backdrop cost {} at {}x{}: {} ms", entry.label(), window[0], window[1], String.format(java.util.Locale.ROOT, "%.3f", ms));
		}
		// The addon's own preview: the main menu over the northern lights.
		ctx.runOnClient(mc -> {
			m.background.set("addon:custom-backgrounds/aurora");
			mc.gui.setScreen(new MainMenuScreen());
		});
		ctx.getInput().setCursorPos(window[0] * 0.6, window[1] * 0.3);
		ctx.waitTicks(110); // toasts are gone by then
		ctx.takeScreenshot("backdrop_" + e + "_x_preview");
		ctx.runOnClient(mc -> {
			m.background.set(MainMenuSettings.VANILLA_BACKGROUND);
			mc.gui.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
		});
		if (!own || !back || !gone) {
			throw new AssertionError("backdrops: per menu " + own + " " + back + ", gone " + gone);
		}
	}

	/** A GIF plays, and Music waves follow the Music addon (when it is loaded). */
	private void moving(MainMenuSettings m) {
		ctx.runOnClient(mc -> {
			try {
				VisualTour.writeTestBackgrounds();
			} catch (java.io.IOException ex) {
				throw new RuntimeException(ex);
			}
			Backgrounds.rescanSoon();
		});
		ctx.waitTicks(60);
		String gif = ctx.computeOnClient(mc -> Backgrounds.list().stream().filter(b -> b.kind() == Backgrounds.Kind.GIF).findFirst().orElseThrow().id());
		set("your-pictures", "which", '"' + gif + '"');
		set("your-pictures", "weather", "\"NONE\"");
		bare("your-pictures", "gif");
		ctx.waitTicks(30);
		java.util.Set<Integer> seen = new java.util.HashSet<>();
		for (int i = 0; i < 6; i++) {
			seen.add(sum(ctx.takeScreenshot("backdrop_" + e + "_x_gif_" + i)));
			ctx.waitTicks(2);
		}
		Kairo.LOGGER.info("CHECK backdrops GIF {}: {} different pictures of 6", gif, seen.size());
		if (seen.size() < 3) {
			throw new AssertionError("the GIF stands still");
		}
		if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("kairo-addon-music")) {
			for (float level : new float[]{0.05f, 0.95f}) {
				ctx.runOnClient(mc -> {
					float[] bands = new float[dev.mordo.kairo.music.MediaHelper.BANDS];
					for (int i = 0; i < bands.length; i++) {
						bands[i] = level * (0.75f + 0.25f * (float) Math.sin(i * 0.9));
					}
					dev.mordo.kairo.music.MediaHelper.testBands = bands;
				});
				bare("music", level < 0.5f ? "music_quiet" : "music_loud");
			}
			ctx.runOnClient(mc -> dev.mordo.kairo.music.MediaHelper.testBands = null);
			Kairo.LOGGER.info("CHECK backdrops music levels shown");
		}
	}

	private static int sum(Path png) {
		try {
			BufferedImage img = ImageIO.read(png.toFile());
			int sum = 0;
			for (int y = 0; y < img.getHeight(); y += 15) {
				for (int x = 0; x < img.getWidth(); x += 15) {
					sum = sum * 31 + img.getRGB(x, y);
				}
			}
			return sum;
		} catch (java.io.IOException ex) {
			throw new RuntimeException(ex);
		}
	}

	private static BufferedImage picture(Color top, Color bottom) {
		BufferedImage img = new BufferedImage(960, 540, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = img.createGraphics();
		g.setPaint(new GradientPaint(0, 0, top, 0, 540, bottom));
		g.fillRect(0, 0, 960, 540);
		g.setColor(top.darker());
		for (int i = 0; i < 9; i++) {
			g.fillPolygon(new int[]{i * 120 - 80, i * 120 + 40, i * 120 + 160}, new int[]{540, 300 + i % 3 * 50, 540}, 3);
		}
		g.dispose();
		return img;
	}
}
