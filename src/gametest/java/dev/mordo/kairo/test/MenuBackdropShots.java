package dev.mordo.kairo.test;

import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.api.Addons;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.MainMenuSettings;
import dev.mordo.kairo.core.settings.Setting;
import dev.mordo.kairo.gui.main.MainMenuScreen;
import dev.mordo.kairo.gui.menu.MenuScreen;
import dev.mordo.kairo.gui.menu.Page;
import dev.mordo.kairo.render.background.MenuBackdrop;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

/** Custom Backgrounds on Kairo's windows, the ring and a world's menus (needs the addon: -Paddons). */
final class MenuBackdropShots {
	private static final String ID = "addon:custom-backgrounds/";
	private final ClientGameTestContext ctx;
	private final String e;

	MenuBackdropShots(ClientGameTestContext ctx, String e) {
		this.ctx = ctx;
		this.e = e;
	}

	private void set(String setting, String json) {
		ctx.runOnClient(mc -> {
			Setting<?> found = null;
			for (Setting<?> s : Addons.visualsTabs().stream().filter(t -> t.name().equals("Backgrounds")).findFirst().orElseThrow().settings()) {
				if (s.id().equals(setting) || s.id().endsWith("." + setting)) {
					found = s;
				}
			}
			if (found == null) {
				throw new AssertionError("no setting " + setting);
			}
			found.loadNormal(com.google.gson.JsonParser.parseString(json));
		});
	}

	private void open(Function<MenuScreen, Page> page, @Nullable Screen back, String name) {
		ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(page, back)));
		shot(name);
	}

	private void shot(String name) {
		ctx.waitTicks(28);
		ctx.takeScreenshot("onmenu_" + e + "_" + name);
	}

	private void check(String what, boolean ok) {
		Kairo.LOGGER.info("CHECK on menus: {} {}", what, ok);
		if (!ok) {
			throw new AssertionError(what);
		}
	}

	void run() {
		ctx.runOnClient(mc -> {
			ClientSettings.INSTANCE.onboarded.set(true);
			MainMenuSettings.INSTANCE.background.set(ID + "aurora");
		});
		check("off to begin with", ctx.computeOnClient(mc -> MenuBackdrop.page("mods") == null && MenuBackdrop.page("ring") == null));
		Screen main = ctx.computeOnClient(mc -> new MainMenuScreen());
		set("windows", "\"main\"");
		open(MenuScreen::mods, main, "menu_mods_same");
		set("windows", '"' + ID + "water\"");
		open(MenuScreen::mods, main, "menu_mods_water");
		open(menu -> menu.look().at("Backgrounds"), main, "menu_look_options");
		ctx.runOnClient(mc -> mc.gui.setScreen(new TitleScreen()));
		ctx.waitTicks(5);
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			ctx.waitTicks(40);
			set("windows", '"' + ID + "aquarium\"");
			open(MenuScreen::cosmetics, null, "world_cosmetics");
			ctx.runOnClient(mc -> {
				try {
					VisualTour.writeTestBackgrounds();
				} catch (java.io.IOException ex) {
					throw new RuntimeException(ex);
				}
				dev.mordo.kairo.render.background.Backgrounds.rescanSoon();
			});
			for (String file : new String[]{"tour-sunset.png", "tour-pulse.gif"}) {
				set("windows", "\"image:" + file + '"');
				open(MenuScreen::settings, null, "world_own_" + file.substring(5, 10));
			}
			set("windows", '"' + ID + "aquarium\"");
			set("windows_each", "true");
			set("window_mods", '"' + ID + "blocks\"");
			set("window_settings", "\"off\"");
			open(MenuScreen::mods, null, "world_mods_blocks");
			open(MenuScreen::settings, null, "world_settings_off");
			set("windows_each", "false");
			set("windows", '"' + ID + "seasons\"");
			set("windows_clear", "0.9");
			open(MenuScreen::visualsPage, null, "world_visuals_clear");
			set("windows", '"' + ID + "day-night\"");
			open(MenuScreen::settings, null, "world_settings_clear");
			set("windows_clear", "0.5");
			set("windows_where", "\"SCREEN\"");
			open(MenuScreen::mods, null, "world_mods_screen");
			ctx.runOnClient(mc -> ClientSettings.INSTANCE.fullScreenMenus.set(true));
			open(MenuScreen::mods, null, "world_mods_full");
			ctx.runOnClient(mc -> ClientSettings.INSTANCE.fullScreenMenus.set(false));
			set("windows_where", "\"WINDOW\"");
			open(MenuScreen::ring, null, "world_ring_off");
			set("ring", '"' + ID + "space\"");
			open(MenuScreen::ring, null, "world_ring_space");
			// From the ring to a page and back, caught half-way.
			ctx.runOnClient(mc -> {
				MenuScreen menu = (MenuScreen) mc.gui.screen();
				menu.navigate(menu.mods());
			});
			ctx.waitTicks(3);
			ctx.takeScreenshot("onmenu_" + e + "_world_moving");
			set("pause", '"' + ID + "fireflies\"");
			ctx.runOnClient(mc -> mc.gui.setScreen(new PauseScreen(true)));
			shot("world_pause");
			set("inventory", '"' + ID + "lava-lamp\"");
			ctx.runOnClient(mc -> mc.gui.setScreen(new InventoryScreen(mc.player)));
			shot("world_inventory");
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
			shot("world_closed");
		}
		check("everything still works", ctx.computeOnClient(mc -> MenuBackdrop.page("mods") != null));
	}
}
