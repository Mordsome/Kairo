package dev.mordo.kairo.test;

import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Edition;
import dev.mordo.kairo.gui.menu.LookPage;
import dev.mordo.kairo.gui.menu.MenuScreen;
import dev.mordo.kairo.gui.menu.RingCorners;
import dev.mordo.kairo.gui.menu.RingSection;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Kairo 0.5.0's Look and the ring screen's corner buttons (run with build/tour-050 and build/tour-050-look, in both
 * editions). The flag file says which parts to take: {@code pages ring map}; empty means all. Pictures are called
 * {@code look_<edition>_...}.
 */
final class LookShots {
	private ClientGameTestContext ctx;
	private String e;

	void run(ClientGameTestContext ctx) {
		this.ctx = ctx;
		e = Edition.isVoid() ? "void" : "kairo";
		String wanted;
		try {
			wanted = Files.readString(Path.of(System.getProperty("user.dir")).resolve("../../tour-050-look").normalize()).trim();
		} catch (java.io.IOException ex) {
			wanted = "";
		}
		List<String> parts = wanted.isEmpty() ? List.of("migration", "pages", "ring", "map", "sky", "font", "full", "moves", "accent", "presets") : List.of(wanted.split("\\s+"));
		boolean sky = parts.contains("sky") && Edition.isVoid();
		if (parts.contains("migration")) {
			migration();
		}
		if (parts.contains("back")) {
			ctx.runOnClient(mc -> dev.mordo.kairo.core.ClientSettings.INSTANCE.onboarded.set(true));
			new BackCheck(ctx).menus();
			try (var world = ctx.worldBuilder().create()) {
				ctx.waitTicks(20);
				new BackCheck(ctx).world();
			}
			return;
		}
		if (parts.contains("on-menus")) {
			new MenuBackdropShots(ctx, e).run();
			return;
		}
		if (parts.contains("backdrops")) {
			new BackdropShots(ctx, e).run();
			return;
		}
		if (sky) {
			skyRows("noworld");
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = false);
			world.getServer().runCommand("time set 6000");
			world.getConnection().waitForChunksRender();
			ctx.waitTicks(20);
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK look theme: {} edited {}", dev.mordo.kairo.gui.look.Themes.current().id(),
				dev.mordo.kairo.gui.look.Themes.edited(dev.mordo.kairo.gui.look.Themes.current())));
			if (parts.contains("pages")) {
				pages();
			}
			if (parts.contains("ring")) {
				ring();
			}
			if (parts.contains("map")) {
				map();
			}
			if (parts.contains("font")) {
				ctx.runOnClient(mc -> ClientSettings.INSTANCE.menuFont.set(ClientSettings.MenuFont.PIXELIFY));
				shot("font_pixelify_menus", () -> MenuScreen.openOn(m -> m.look().at(LookPage.MENUS), null));
				shot("font_pixelify_ring", () -> MenuScreen.openOn(MenuScreen::ring, null));
				shot("font_pixelify_sizes", FontSample::new);
				// A newer Kairo that's only out for a newer Minecraft: information, no Update button.
				ctx.runOnClient(mc -> dev.mordo.kairo.core.update.UpdateChecker.showForTest(
					new dev.mordo.kairo.core.update.ReleasePicker.Elsewhere("0.6.0", "26.4", "https://github.com/Mordsome/Kairo/releases/tag/v0.6.0")));
				java.util.function.Supplier<net.minecraft.client.gui.screens.Screen> about = () -> {
					ClientSettings.INSTANCE.checkUpdates.set(true);
					MenuScreen menu = MenuScreen.openOn(MenuScreen::settings, null);
					menu.settings().showAbout();
					return menu;
				};
				shot("about_newer_minecraft_pixelify", about);
				ctx.runOnClient(mc -> ClientSettings.INSTANCE.menuFont.reset());
				shot("about_newer_minecraft", about);
				ctx.runOnClient(mc -> {
					ClientSettings.INSTANCE.menuFont.reset();
					mc.gui.setScreen(null);
				});
			}
			if (parts.contains("accent")) {
				accentOff();
			}
			if (parts.contains("moves")) {
				moves();
			}
			if (parts.contains("full")) {
				fullScreen();
			}
			if (parts.contains("presets") && Edition.isVoid()) {
				presets();
			}
			if (sky) {
				skyRows("world");
				gpuMemory();
			}
		}
	}

	/**
	 * Profiles from before 0.5.0 (config v2): the old default ring gets the new one with Settings in a corner; a ring
	 * the player made stays exactly as it was, with Look and the rest in the corners; "Client fonts" off becomes the
	 * Minecraft font; Look's notice shows once; the colour stays; the old file is kept as a backup.
	 */
	private void migration() {
		ctx.runOnClient(mc -> {
			try {
				Path dir = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("kairo").resolve("profiles");
				Files.createDirectories(dir);
				ClientSettings s = ClientSettings.INSTANCE;
				Files.writeString(dir.resolve("mig050a.json"), """
					{"configVersion": 2, "pvpMode": false, "holders": {
					  "client": {"settings": {"onboarded": true, "accent": "#FF55AAFF", "ring_segments": "%s", "custom_fonts": false}}}}""".formatted(RingSection.OLD_DEFAULT));
				dev.mordo.kairo.core.config.ConfigManager.switchProfile("mig050a");
				boolean ringOk = s.ringSegments.get().equals(RingSection.DEFAULT) && s.ringCorners.get().equals(RingCorners.DEFAULT);
				boolean fontOk = s.menuFont.get() == ClientSettings.MenuFont.MINECRAFT;
				boolean noticeOk = !s.lookNoticeShown.isOn();
				boolean accentOk = s.accent.getNormal() == 0xFF55AAFF;
				String saved = Files.readString(dir.resolve("mig050a.json"));
				boolean savedOk = saved.contains("\"configVersion\": 3");
				boolean backupOk = Files.exists(dir.resolve("mig050a.json.v2-backup"));
				Kairo.LOGGER.info("CHECK migration 0.5.0 old default ring: ring {} corners {} -> {}, Minecraft font {}, Look notice to show {}, colour kept {}, saved as v3 {}, backup {}",
					s.ringSegments.get(), s.ringCorners.get(), ringOk, fontOk, noticeOk, accentOk, savedOk, backupOk);

				String own = "MODS,PVP,VISUALS,COSMETICS";
				Files.writeString(dir.resolve("mig050b.json"), """
					{"configVersion": 2, "pvpMode": false, "holders": {
					  "client": {"settings": {"onboarded": true, "ring_segments": "%s"}}}}""".formatted(own));
				dev.mordo.kairo.core.config.ConfigManager.switchProfile("mig050b");
				boolean ownOk = s.ringSegments.get().equals(own) && s.ringCorners.get().equals(RingCorners.forOwnRing(own))
					&& s.ringCorners.get().startsWith("LOOK") && s.ringCorners.get().contains("SETTINGS");
				boolean fontKept = s.menuFont.get() != ClientSettings.MenuFont.MINECRAFT;
				Kairo.LOGGER.info("CHECK migration 0.5.0 own ring: ring {} corners {} -> {}, font not changed {}", s.ringSegments.get(), s.ringCorners.get(), ownOk, fontKept);

				// Never finished the welcome setup, but changed things: not a new player, so nothing is put back.
				Files.writeString(dir.resolve("mig050c.json"), """
					{"configVersion": 2, "pvpMode": false, "holders": {
					  "client": {"settings": {"onboarded": false, "accent": "#FF12AB34", "button_glow": false}}}}""");
				dev.mordo.kairo.core.config.ConfigManager.switchProfile("mig050c");
				boolean skippedOk = s.accent.getNormal() == 0xFF12AB34 && !s.buttonGlow.getNormal();
				Kairo.LOGGER.info("CHECK migration 0.5.0 without the welcome setup: settings kept {}", skippedOk);

				dev.mordo.kairo.core.config.ConfigManager.switchProfile("default");
				for (String name : List.of("mig050a", "mig050b", "mig050c")) {
					dev.mordo.kairo.core.config.ConfigManager.deleteProfile(name);
					Files.deleteIfExists(dir.resolve(name + ".json.v2-backup"));
				}
				if (!(ringOk && fontOk && noticeOk && accentOk && savedOk && backupOk && ownOk && fontKept && skippedOk)) {
					throw new AssertionError("0.5.0 migration");
				}
			} catch (java.io.IOException ex) {
				throw new java.io.UncheckedIOException(ex);
			}
		});
	}

	private void shot(String name, java.util.function.Supplier<net.minecraft.client.gui.screens.Screen> screen) {
		ctx.runOnClient(mc -> mc.gui.setScreen(screen.get()));
		ctx.waitTicks(40);
		ctx.takeScreenshot("look_" + e + "_" + name);
	}

	/** Accent colour off: grey menus, white accent-only mod colours, picked ones kept, and all of it back when it's on. */
	private void accentOff() {
		ClientSettings s = ClientSettings.INSTANCE;
		var hud = (java.util.function.Function<String, dev.mordo.kairo.hud.HudElement>) id -> (dev.mordo.kairo.hud.HudElement)
			dev.mordo.kairo.core.ModuleManager.get(id);
		boolean shared = ctx.computeOnClient(mc -> dev.mordo.kairo.hud.SharedHudStyle.on());
		int before = ctx.computeOnClient(mc -> {
			dev.mordo.kairo.hud.SharedHudStyle.get().enabled.set(false);
			for (String id : new String[] {"fps", "cps", "coordinates"}) {
				dev.mordo.kairo.core.ModuleManager.get(id).enabled.set(true);
			}
			hud.apply("fps").valueColor.set(0xFFFF4040);
			hud.apply("fps").backgroundColor.set(0x90302010);
			int accent = s.accent.argb();
			s.accentOn.set(false);
			s.accentEverywhere.set(true); // no colour to spread: the picked red stays
			var fps = hud.apply("fps");
			var cps = hud.apply("cps");
			Kairo.LOGGER.info("CHECK accent off: menus grey {}, untouched mod {} on {}, picked mod {} on {}",
				grey(dev.mordo.kairo.gui.Theme.accent()) && grey(dev.mordo.kairo.gui.Theme.glassTint()) && grey(dev.mordo.kairo.gui.Theme.POPUP)
					&& grey(dev.mordo.kairo.gui.Theme.TEXT) && grey(dev.mordo.kairo.gui.Theme.pvpAccent()),
				Integer.toHexString(cps.valueColor.argb()), Integer.toHexString(cps.backgroundColor.argb()),
				Integer.toHexString(fps.valueColor.argb()), Integer.toHexString(fps.backgroundColor.argb()));
			return accent;
		});
		ctx.waitTicks(20);
		ctx.takeScreenshot("look_" + e + "_accent_off_hud");
		shot("accent_off_colour", () -> MenuScreen.openOn(m -> m.look().at(LookPage.COLOUR), null));
		shot("accent_off_ring", MenuScreen::new);
		shot("accent_off_mods", () -> MenuScreen.openOn(MenuScreen::mods, null));
		shot("accent_off_themes", () -> MenuScreen.openOn(m -> m.look().at(LookPage.THEMES), null));
		shot("accent_off_visuals", () -> MenuScreen.openOn(MenuScreen::visualsPage, null));
		shot("accent_off_pause", () -> new net.minecraft.client.gui.screens.PauseScreen(true));
		ctx.runOnClient(mc -> {
			s.accentOn.set(true);
			s.accentEverywhere.reset();
			var cps = hud.apply("cps");
			Kairo.LOGGER.info("CHECK accent back on: accent back {}, mod follows it {}, picked kept {}", s.accent.argb() == before,
				(cps.valueColor.argb() & 0xFFFFFF) == (before & 0xFFFFFF), hud.apply("fps").valueColor.argb() == 0xFFFF4040);
			hud.apply("fps").valueColor.reset();
			hud.apply("fps").backgroundColor.reset();
			dev.mordo.kairo.hud.SharedHudStyle.get().enabled.set(shared);
			mc.gui.setScreen(null);
		});
	}

	private static boolean grey(int c) {
		return (c >> 16 & 0xFF) == (c >> 8 & 0xFF) && (c >> 8 & 0xFF) == (c & 0xFF);
	}

	/** Scrolled previews stay in their list, an edited theme's card, and the ring map moving (with the real mouse). */
	private void moves() {
		ClientSettings s = ClientSettings.INSTANCE;
		if (!Edition.isVoid()) {
			ctx.runOnClient(mc -> {
				MenuScreen menu = MenuScreen.openOn(MenuScreen::visualsPage, null);
				mc.gui.setScreen(menu);
				menu.visuals().select(1);
			});
			ctx.waitTicks(30);
			point(0.6, 0.6);
			ctx.getInput().scroll(-1);
			ctx.waitTicks(20);
			ctx.takeScreenshot("look_" + e + "_moves_scrolled_preview");
		}
		ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.forModSettings(dev.mordo.kairo.core.ModuleManager.get("block_outline"), null)));
		ctx.waitTicks(30);
		point(0.6, 0.7);
		ctx.getInput().scroll(-1);
		ctx.waitTicks(20);
		ctx.takeScreenshot("look_" + e + "_moves_scrolled_mod");
		ctx.runOnClient(mc -> s.panelRadius.set(20.0));
		shot("moves_theme_edited", () -> MenuScreen.openOn(m -> m.look().at(LookPage.THEMES), null));
		getMore();
		ctx.runOnClient(mc -> s.panelRadius.reset());

		// Look in a corner: its whole name shows. A box measured for a text always holds it, at any size.
		ctx.runOnClient(mc -> {
			RingCorners.move(RingSection.LOOK, RingCorners.Spot.TOP_LEFT, -1);
			for (RingSection section : RingSection.values()) {
				RingCorners.move(section, RingCorners.Spot.TOP_LEFT, -1);
			}
			int cut = 0;
			for (float size = 8; size < 24; size += 0.25f) {
				for (RingSection section : RingSection.values()) {
					var face = dev.mordo.kairo.render.font.Typeface.OUTFIT_SEMIBOLD;
					float w = dev.mordo.kairo.render.font.Fonts.width(face, section.title, size) + 14 * 2 + 24;
					cut += dev.mordo.kairo.render.font.Fonts.ellipsize(face, section.title, size, w - 14 * 2 - 24).equals(section.title) ? 0 : 1;
				}
			}
			Kairo.LOGGER.info("CHECK corner names cut off: {}", cut);
			mc.gui.setScreen(new MenuScreen());
		});
		ctx.waitTicks(30);
		ctx.takeScreenshot("look_" + e + "_moves_corner_names");
		ctx.runOnClient(mc -> {
			s.ringSegments.reset();
			s.ringCorners.reset();
		});

		ctx.runOnClient(mc -> s.animationSpeed.set(0.5)); // slow enough to catch it on the way
		shot("moves_map", () -> MenuScreen.openOn(m -> m.look().at(LookPage.RING), null));
		// Click the top segment: its menu opens; pick Hidden: it closes and the ring closes up.
		onMap(0, -200);
		ctx.waitTicks(6);
		ctx.takeScreenshot("look_" + e + "_moves_hover");
		ctx.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(1);
		ctx.takeScreenshot("look_" + e + "_moves_menu_opening");
		ctx.waitTicks(20);
		ctx.takeScreenshot("look_" + e + "_moves_menu_open");
		for (int i = 0; i < 5; i++) {
			ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_DOWN);
		}
		ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_RETURN);
		ctx.waitTicks(2);
		ctx.takeScreenshot("look_" + e + "_moves_hiding");
		ctx.waitTicks(30);
		ctx.takeScreenshot("look_" + e + "_moves_hidden");
		boolean hid = ctx.computeOnClient(mc -> RingCorners.hidden().size() > 0);
		// Drag the new top segment to the bottom right corner.
		onMap(0, -200);
		ctx.getInput().holdMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(2);
		onMap(250, 100);
		ctx.waitTicks(2);
		onMap(480, 250);
		ctx.waitTicks(20);
		ctx.takeScreenshot("look_" + e + "_moves_dragging");
		ctx.getInput().releaseMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(2);
		ctx.takeScreenshot("look_" + e + "_moves_dropping");
		ctx.waitTicks(30);
		ctx.takeScreenshot("look_" + e + "_moves_dropped");
		int dropped = ctx.computeOnClient(mc -> RingCorners.in(RingCorners.Spot.BOTTOM_RIGHT).size());
		ctx.runOnClient(mc -> {
			Kairo.LOGGER.info("CHECK ring map moves: hidden with the menu {}, dragged to the corner {}", hid, dropped == 1);
			s.animationSpeed.reset();
			s.ringSegments.reset();
			s.ringCorners.reset();
			mc.gui.setScreen(null);
		});
	}

	/** Look → Themes → Get more themes: the plus opens the addons' page, "How to get them" its steps. */
	private void getMore() {
		List<String> opened = new java.util.ArrayList<>();
		ctx.runOnClient(mc -> dev.mordo.kairo.gui.Links.opener = opened::add);
		onGetMore(0);
		ctx.waitTicks(8);
		ctx.takeScreenshot("look_" + e + "_moves_plus");
		ctx.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(2);
		onGetMore(1);
		ctx.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(12);
		ctx.takeScreenshot("look_" + e + "_moves_how");
		boolean open = ctx.computeOnClient(mc -> ((MenuScreen) mc.gui.screen()).look().explaining());
		onGetMore(2);
		ctx.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(2);
		boolean closed = ctx.computeOnClient(mc -> !((MenuScreen) mc.gui.screen()).look().explaining());
		Kairo.LOGGER.info("CHECK get more themes: plus opened {}, steps shown {}, closed {}", opened, open, closed);
		ctx.runOnClient(mc -> dev.mordo.kairo.gui.Links.opener = org.lwjgl.sdl.SDLMisc::SDL_OpenURL);
	}

	private void onGetMore(int what) {
		double[] at = ctx.computeOnClient(mc -> {
			MenuScreen menu = (MenuScreen) mc.gui.screen();
			float[] p = menu.look().getMoreSpot(what);
			double unit = menu.unit() * mc.getWindow().getGuiScale();
			return new double[] {p[0] * unit, p[1] * unit};
		});
		ctx.getInput().setCursorPos(at[0], at[1]);
		ctx.waitTicks(2);
	}

	/** The mouse at a part of the window. */
	private void point(double x, double y) {
		double[] at = ctx.computeOnClient(mc -> new double[] {mc.getWindow().getScreenWidth() * x, mc.getWindow().getScreenHeight() * y});
		ctx.getInput().setCursorPos(at[0], at[1]);
		ctx.waitTicks(2);
	}

	/** The mouse on the ring map, in the ring screen's units from its centre. */
	private void onMap(float dx, float dy) {
		double[] at = ctx.computeOnClient(mc -> {
			MenuScreen menu = (MenuScreen) mc.gui.screen();
			float[] m = menu.look().ringMap().bounds();
			double unit = menu.unit() * mc.getWindow().getGuiScale();
			return new double[] {(m[0] + m[2] / 2 + dx * m[4]) * unit, (m[1] + m[3] / 2 + dy * m[4]) * unit};
		});
		ctx.getInput().setCursorPos(at[0], at[1]);
		ctx.waitTicks(1);
	}

	/** Look → Menus → Full screen menus: every page over the whole screen, and the switch flipped with a page open. */
	private void fullScreen() {
		ClientSettings s = ClientSettings.INSTANCE;
		ctx.runOnClient(mc -> s.fullScreenMenus.set(true));
		shot("full_mods", () -> MenuScreen.openOn(MenuScreen::mods, null));
		shot("full_look", () -> MenuScreen.openOn(m -> m.look().at(LookPage.MENUS), null));
		shot("full_themes", () -> MenuScreen.openOn(m -> m.look().at(LookPage.THEMES), null));
		shot("full_visuals", () -> MenuScreen.openOn(MenuScreen::visualsPage, null));
		shot("full_settings", () -> MenuScreen.openOn(MenuScreen::settings, null));
		shot("full_cosmetics", () -> MenuScreen.openOn(MenuScreen::cosmetics, null));
		shot("full_pvp", () -> MenuScreen.openOn(MenuScreen::pvp, null));
		shot("full_screenshots", () -> MenuScreen.openOn(MenuScreen::screenshots, null));
		shot("full_mod_settings", () -> MenuScreen.forModSettings(dev.mordo.kairo.core.ModuleManager.get("time_changer"), null));
		ctx.runOnClient(mc -> s.menuScale.set(0.6));
		shot("full_mods_small", () -> MenuScreen.openOn(MenuScreen::mods, null));
		ctx.runOnClient(mc -> s.menuScale.set(1.3));
		shot("full_mods_big", () -> MenuScreen.openOn(MenuScreen::mods, null));
		ctx.runOnClient(mc -> s.menuScale.reset());
		shot("full_ring", () -> MenuScreen.openOn(MenuScreen::ring, null));
		// Off again with the page open: it goes back to a window.
		ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(m -> m.look().at(LookPage.MENUS), null)));
		ctx.waitTicks(20);
		ctx.runOnClient(mc -> s.fullScreenMenus.reset());
		ctx.waitTicks(20);
		ctx.takeScreenshot("look_" + e + "_full_off_again");
		ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK full screen menus: off by default {}, in themes or look codes {}", !s.fullScreenMenus.isOn(),
			dev.mordo.kairo.gui.look.Themes.keys().contains("client:full_screen_menus")));
	}

	/** Kairo Void's live sky rows: Sky (a sunset, then the cosmic night), Sky wonders, Atmosphere, Reactive sky. */
	private void skyRows(String where) {
		dev.mordo.kairo.core.VoidSettings v = dev.mordo.kairo.core.VoidSettings.INSTANCE;
		// The game tests start with clouds off; the previews follow your clouds setting.
		ctx.runOnClient(mc -> {
			mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.FANCY);
			v.cosmicSky.set(false);
		});
		voidRow("sky_" + where + "_sunset", "Sky");
		ctx.runOnClient(mc -> {
			v.cosmicSky.set(true);
			v.aurora.set(true);
		});
		voidRow("sky_" + where + "_cosmic", "Sky");
		voidRow("sky_" + where + "_wonders", "Sky wonders");
		ctx.runOnClient(mc -> v.atmosphere.set(dev.mordo.kairo.core.VoidSettings.Atmosphere.BLOOD_MOON));
		voidRow("sky_" + where + "_atmosphere", "Atmosphere");
		// The air: snow in a blizzard (only with a world).
		ctx.runOnClient(mc -> v.atmosphere.set(dev.mordo.kairo.core.VoidSettings.Atmosphere.BLIZZARD));
		voidRow("sky_" + where + "_air", "Atmosphere");
		ctx.runOnClient(mc -> {
			v.atmosphere.reset();
			v.cosmicSky.reset();
			v.aurora.reset();
		});
		// Part way through the ripple, so the picture shows it.
		ctx.runOnClient(mc -> dev.mordo.kairo.render.SkyReact.testAge = 0.9f);
		voidRow("sky_" + where + "_reactive", "Reactive sky");
		ctx.runOnClient(mc -> dev.mordo.kairo.render.SkyReact.testAge = -1);
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
	}

	private void voidRow(String name, String row) {
		ctx.runOnClient(mc -> {
			MenuScreen screen = MenuScreen.openOn(MenuScreen::visualsPage, null);
			mc.gui.setScreen(screen);
			((dev.mordo.kairo.gui.menu.VoidVisualsPage) screen.visualsPage()).openVisual(row);
		});
		ctx.waitTicks(40);
		ctx.takeScreenshot("look_" + e + "_" + name);
	}

	/** Opens and closes the Atmosphere row 50 times: the previews must let go of their textures each time. */
	private void gpuMemory() {
		for (int i = 0; i < 50; i++) {
			ctx.runOnClient(mc -> {
				MenuScreen screen = MenuScreen.openOn(MenuScreen::visualsPage, null);
				mc.gui.setScreen(screen);
				((dev.mordo.kairo.gui.menu.VoidVisualsPage) screen.visualsPage()).openVisual("Atmosphere");
			});
			ctx.waitTicks(2);
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
			ctx.waitTicks(i % 10 == 9 ? 25 : 1);
		}
		ctx.waitTicks(30);
		int holding = ctx.computeOnClient(mc -> dev.mordo.kairo.render.SkyPreview.holding());
		Kairo.LOGGER.info("CHECK sky previews holding textures after 50 opens: {}", holding);
		if (holding != 0) {
			throw new AssertionError("Sky previews still hold " + holding + " textures after the page closed");
		}
	}

	/** Visuals → Presets: each tab, a new preset of yours, and Hold to try putting everything back exactly. */
	private void presets() {
		presetPage("presets_levels", 0, 2);
		presetPage("presets_moods", 1, 1);
		// Keys: right and down move between cards, Tab goes to the next tab.
		ctx.runOnClient(mc -> {
			MenuScreen screen = MenuScreen.openOn(MenuScreen::visualsPage, null);
			mc.gui.setScreen(screen);
			((dev.mordo.kairo.gui.menu.VoidVisualsPage) screen.visualsPage()).showPreset(0, 0);
		});
		ctx.waitTicks(20);
		ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT);
		ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_DOWN);
		ctx.waitTicks(2);
		String moved = ctx.computeOnClient(mc -> ((dev.mordo.kairo.gui.menu.VoidVisualsPage) ((MenuScreen) mc.gui.screen()).visualsPage()).presetState());
		ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_TAB);
		ctx.waitTicks(2);
		String tabbed = ctx.computeOnClient(mc -> ((dev.mordo.kairo.gui.menu.VoidVisualsPage) ((MenuScreen) mc.gui.screen()).visualsPage()).presetState());
		Kairo.LOGGER.info("CHECK presets keys: after right and down {}, after Tab {}", moved, tabbed);
		if (!moved.equals("LEVELS:3") || !tabbed.startsWith("MOODS:")) {
			throw new AssertionError("Presets keys: " + moved + ", " + tabbed);
		}
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
		ctx.runOnClient(mc -> {
			MenuScreen screen = MenuScreen.openOn(MenuScreen::visualsPage, null);
			mc.gui.setScreen(screen);
			var page = (dev.mordo.kairo.gui.menu.VoidVisualsPage) screen.visualsPage();
			page.showPreset(2, 0);
			page.testNewPreset();
		});
		ctx.waitTicks(40);
		ctx.takeScreenshot("look_" + e + "_presets_yours");
		// Hold to try: the Insane level on the world, then everything back.
		String before = ctx.computeOnClient(mc -> snapshot());
		ctx.runOnClient(mc -> {
			MenuScreen screen = MenuScreen.openOn(MenuScreen::visualsPage, null);
			mc.gui.setScreen(screen);
			var page = (dev.mordo.kairo.gui.menu.VoidVisualsPage) screen.visualsPage();
			page.showPreset(0, 3);
			page.testTry(true);
		});
		ctx.waitTicks(30);
		ctx.takeScreenshot("look_" + e + "_presets_trying");
		ctx.runOnClient(mc -> ((dev.mordo.kairo.gui.menu.VoidVisualsPage) ((MenuScreen) mc.gui.screen()).visualsPage()).testTry(false));
		ctx.waitTicks(5);
		String after = ctx.computeOnClient(mc -> snapshot());
		Kairo.LOGGER.info("CHECK hold to try puts everything back: {}", before.equals(after));
		if (!before.equals(after)) {
			java.util.List<String> b1 = java.util.List.of(before.split(";"));
			java.util.List<String> a1 = java.util.List.of(after.split(";"));
			for (int i = 0; i < b1.size(); i++) {
				if (!b1.get(i).equals(a1.get(i))) {
					Kairo.LOGGER.info("CHECK differs: {} -> {}", b1.get(i), a1.get(i));
				}
			}
		}
		if (!before.equals(after)) {
			throw new AssertionError("Hold to try changed your settings");
		}
		boolean file = ctx.computeOnClient(mc -> java.nio.file.Files.exists(dev.mordo.kairo.core.ClientInfo.configDir("presets-trying.json")));
		Kairo.LOGGER.info("CHECK trying file gone: {}", !file);
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
	}

	private static String snapshot() {
		StringBuilder b = new StringBuilder();
		for (var s : dev.mordo.kairo.core.VoidSettings.INSTANCE.settings()) {
			b.append(s.id()).append('=').append(s.normalJson()).append(';');
		}
		for (var s : dev.mordo.kairo.core.GameVisuals.INSTANCE.settings()) {
			b.append(s.id()).append('=').append(s.normalJson()).append(';');
		}
		return b.toString();
	}

	private void presetPage(String name, int tab, int card) {
		ctx.runOnClient(mc -> {
			MenuScreen screen = MenuScreen.openOn(MenuScreen::visualsPage, null);
			mc.gui.setScreen(screen);
			((dev.mordo.kairo.gui.menu.VoidVisualsPage) screen.visualsPage()).showPreset(tab, card);
		});
		ctx.waitTicks(40);
		ctx.takeScreenshot("look_" + e + "_" + name);
	}

	/** Every Look page. */
	private void pages() {
		List<String> names = ctx.computeOnClient(mc -> new MenuScreen().look().sectionNames());
		for (int i = 0; i < names.size(); i++) {
			String name = names.get(i);
			shot(String.format("page_%02d_%s", i, name.toLowerCase(java.util.Locale.ROOT).replace(' ', '_')), () -> MenuScreen.openOn(m -> m.look().at(name), null));
		}
		// Visuals: the row that leads to Look, and its toast.
		ctx.runOnClient(mc -> ClientSettings.INSTANCE.lookNoticeShown.set(false));
		shot("visuals_link", () -> MenuScreen.openOn(MenuScreen::visualsPage, null));
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
	}

	/** The ring screen: default corners, backgrounds off, icons off, a full corner, GUI scale 2 and 4. */
	private void ring() {
		ClientSettings s = ClientSettings.INSTANCE;
		shot("ring_default", () -> MenuScreen.openOn(MenuScreen::ring, null));
		ctx.runOnClient(mc -> s.cornerBackgrounds.set(false));
		shot("ring_no_backgrounds", () -> MenuScreen.openOn(MenuScreen::ring, null));
		ctx.runOnClient(mc -> {
			s.cornerBackgrounds.set(true);
			s.cornerIcons.set(false);
		});
		shot("ring_no_icons", () -> MenuScreen.openOn(MenuScreen::ring, null));
		ctx.runOnClient(mc -> {
			s.cornerIcons.reset();
			for (RingSection r : List.of(RingSection.WAYPOINTS, RingSection.EMOTES, RingSection.PROFILES, RingSection.PVP_OPTIONS)) {
				RingCorners.move(r, RingCorners.Spot.TOP_LEFT, -1);
			}
			Kairo.LOGGER.info("CHECK full corner: {} (try one more: {})", RingCorners.in(RingCorners.Spot.TOP_LEFT),
				RingCorners.move(RingSection.COSMETICS, RingCorners.Spot.TOP_LEFT, -1));
		});
		shot("ring_full_corner", () -> MenuScreen.openOn(MenuScreen::ring, null));
		for (int scale : new int[]{2, 4}) {
			ctx.runOnClient(mc -> {
				mc.options.guiScale().set(scale);
				mc.resizeGui();
			});
			ctx.waitTicks(5);
			shot("ring_gui" + scale, () -> MenuScreen.openOn(MenuScreen::ring, null));
		}
		ctx.runOnClient(mc -> {
			mc.options.guiScale().set(0);
			mc.resizeGui();
			s.ringSegments.reset();
			s.ringCorners.reset();
			mc.gui.setScreen(null);
		});
	}

	/** Look → Ring and corners before and after moving Waypoints onto the ring and Settings to the bottom right. */
	private void map() {
		shot("map_before", () -> MenuScreen.openOn(m -> m.look().at(LookPage.RING), null));
		ctx.runOnClient(mc -> {
			RingCorners.move(RingSection.WAYPOINTS, RingCorners.Spot.RING, 2);
			RingCorners.move(RingSection.SETTINGS, RingCorners.Spot.BOTTOM_RIGHT, -1);
		});
		ctx.waitTicks(10);
		ctx.takeScreenshot("look_" + e + "_map_after");
		ctx.runOnClient(mc -> {
			ClientSettings.INSTANCE.ringSegments.reset();
			ClientSettings.INSTANCE.ringCorners.reset();
			mc.gui.setScreen(null);
		});
	}

	/** English and Polish sentences in the menu font, at the sizes the menus use and bigger. */
	private static final class FontSample extends dev.mordo.kairo.port.PortScreen {
		FontSample() {
			super(net.minecraft.network.chat.Component.empty());
		}

		@Override
		protected void drawScreen(net.minecraft.client.gui.GuiGraphicsExtractor g, float delta) {
			g.fill(0, 0, width, height, 0xFF101420);
			float y = 16;
			for (float size : new float[] {7, 9, 12, 16}) {
				for (String text : new String[] {"The quick brown fox jumps over the lazy dog", "Zażółć gęślą jaźń. Pchnąć w tę łódź jeża"}) {
					dev.mordo.kairo.render.font.Fonts.draw(g, dev.mordo.kairo.render.font.Typeface.OUTFIT_REGULAR, text, 12, y, size, 0xFFFFFFFF);
					y += size * 1.7f;
				}
			}
		}
	}
}
