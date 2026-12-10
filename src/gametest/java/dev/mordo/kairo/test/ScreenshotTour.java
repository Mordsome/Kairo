package dev.mordo.kairo.test;

import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Edition;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.gui.main.MainMenuScreen;
import dev.mordo.kairo.gui.menu.MenuScreen;
import dev.mordo.kairo.gui.menu.VoidVisualsPage;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * Screenshots of every main screen, for planning a big update (run with build/tour-shots, and -Pvoid for Kairo
 * Void): the ring, Mods (and Crosshair's and Block Outline's settings), Visuals (Kairo: the Theme tab; Void: every
 * group and one card opened), Settings, Cosmetics, the HUD layout editor, the main menu and the pause menu.
 */
final class ScreenshotTour {
	private static final String P = "shot_" + (Edition.isVoid() ? "void_" : "kairo_");

	void run(ClientGameTestContext ctx) {
		ctx.getInput().resizeWindow(1920, 1080);
		ctx.waitFor(mc -> mc.gui.overlay() == null);
		ctx.runOnClient(mc -> {
			ClientSettings.INSTANCE.onboarded.set(true);
			ClientSettings.INSTANCE.addonsNoticeShown.set(true); // the one-time notice would cover the main menu
			mc.gui.toastManager().clear();
			mc.gui.setScreen(new MainMenuScreen());
		});
		ctx.waitTicks(60);
		shot(ctx, "01_main_menu");
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = false);
			world.getServer().runCommand("tp @p 0 -60 0 30 10");
			world.getServer().runCommand("time set 1000");
			world.getServer().runCommand("give @p diamond_sword");
			world.getServer().runCommand("give @p golden_apple 8");
			world.getConnection().waitForChunksRender();
			ctx.runOnClient(mc -> {
				for (String id : new String[]{"keystrokes", "cps", "fps", "coordinates", "ping", "armor_status", "direction"}) {
					var m = ModuleManager.get(id);
					if (m != null && !m.isEnabled()) {
						m.toggle();
					}
				}
				ModuleManager.syncAll();
			});
			ctx.waitTicks(20);

			open(ctx, () -> new MenuScreen(MenuScreen::ring), 40);
			shot(ctx, "02_ring");
			open(ctx, () -> MenuScreen.openOn(MenuScreen::mods, null), 40);
			shot(ctx, "03_mods");
			openMod(ctx, "crosshair");
			shot(ctx, "04_mods_crosshair_settings");
			openMod(ctx, "block_outline");
			shot(ctx, "05_mods_block_outline_settings");

			if (Edition.isVoid()) {
				String[][] groups = {{"COMBAT", "06_visuals_combat"}, {"HAND", "07_visuals_hand"}, {"SCREEN", "08_visuals_screen"},
					{"WORLD", "09_visuals_world"}, {"YOU", "10_visuals_you"}, {"INTERFACE", "11_visuals_interface"}};
				for (String[] group : groups) {
					ctx.runOnClient(mc -> {
						MenuScreen menu = MenuScreen.openOn(MenuScreen::visualsPage, null);
						mc.gui.setScreen(menu);
						((dev.mordo.kairo.gui.menu.VoidVisualsPage) menu.visualsPage()).select(VoidVisualsPage.Group.valueOf(group[0]).ordinal() + 1);
					});
					ctx.waitTicks(40);
					shot(ctx, group[1]);
				}
				for (String[] card : new String[][]{{"Block shatter", "12_visuals_block_shatter_open"}, {"Energy blades", "13_visuals_energy_blades_open"}}) {
					ctx.runOnClient(mc -> {
						MenuScreen menu = MenuScreen.openOn(MenuScreen::visualsPage, null);
						mc.gui.setScreen(menu);
						((dev.mordo.kairo.gui.menu.VoidVisualsPage) menu.visualsPage()).openVisual(card[0]);
					});
					ctx.waitTicks(40);
					shot(ctx, card[1]);
				}
			} else {
				open(ctx, () -> MenuScreen.openOn(MenuScreen::visualsPage, null), 40);
				shot(ctx, "06_visuals");
				ctx.runOnClient(mc -> {
					MenuScreen menu = MenuScreen.openOn(MenuScreen::visualsPage, null);
					mc.gui.setScreen(menu);
					menu.visuals().select(HudThemesTour.section(menu, "Theme"));
				});
				ctx.waitTicks(40);
				shot(ctx, "07_visuals_theme");
			}

			open(ctx, () -> MenuScreen.openOn(MenuScreen::settings, null), 40);
			shot(ctx, "14_settings");
			open(ctx, () -> MenuScreen.openOn(MenuScreen::cosmetics, null), 50);
			shot(ctx, "15_cosmetics");
			ctx.runOnClient(mc -> mc.gui.setScreen(new dev.mordo.kairo.gui.layout.LayoutScreen()));
			ctx.waitTicks(40);
			shot(ctx, "16_hud_layout_editor");
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
			ctx.waitTicks(10);
			shot(ctx, "17_in_game_hud");
			ctx.runOnClient(mc -> mc.gui.setScreen(new PauseScreen(true)));
			ctx.waitTicks(30);
			shot(ctx, "18_pause_menu");
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
		}
		ctx.runOnClient(mc -> mc.gui.setScreen(new TitleScreen()));
		ctx.waitTicks(5);
	}

	private static void open(ClientGameTestContext ctx, java.util.function.Supplier<net.minecraft.client.gui.screens.Screen> screen, int ticks) {
		ctx.runOnClient(mc -> mc.gui.setScreen(screen.get()));
		ctx.waitTicks(ticks);
	}

	private static void openMod(ClientGameTestContext ctx, String id) {
		ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.forModSettings(ModuleManager.get(id), null)));
		ctx.waitTicks(40);
	}

	private static void shot(ClientGameTestContext ctx, String name) {
		ctx.getInput().setCursorPos(0, 0);
		ctx.takeScreenshot(P + name);
	}
}
