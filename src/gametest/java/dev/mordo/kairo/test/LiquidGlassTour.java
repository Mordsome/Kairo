package dev.mordo.kairo.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.api.Addons;
import dev.mordo.kairo.api.Pointer;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Edition;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.gui.main.MainMenuScreen;
import dev.mordo.kairo.gui.menu.MenuScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * The Liquid Glass addon (run with build/tour-liquidglass and -Paddons=...): the main menu background, the ring, a
 * Kairo page with the cursor over a tab and then holding the picked tab (stretch), the pause menu with the cursor on
 * a button, glass HUD boxes, and each part switched off.
 */
final class LiquidGlassTour {
	private static final String P = "glass_" + (Edition.isVoid() ? "void_" : "kairo_");

	void run(ClientGameTestContext ctx) {
		ctx.getInput().resizeWindow(1280, 720);
		ctx.waitFor(mc -> mc.gui.overlay() == null);
		ctx.runOnClient(mc -> {
			ClientSettings s = ClientSettings.INSTANCE;
			s.onboarded.set(true);
			s.menuLook.set("liquid-glass");
			s.hudLook.set("liquid-glass");
			Kairo.LOGGER.info("CHECK addons loaded: {}", Addons.loaded().stream().map(Addons.Loaded::id).toList());
			Kairo.LOGGER.info("CHECK menu look: {}, HUD look: {}", s.menuLook.get(), s.hudLook.get());
			mc.gui.setScreen(new MainMenuScreen());
		});
		ctx.getInput().setCursorPos(245, 388);
		ctx.waitTicks(60);
		ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK fps on the main menu: {}", mc.getFps()));
		ctx.takeScreenshot(P + "1_main_menu");
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = false);
			world.getServer().runCommand("tp @p 0 -60 0 0 10");
			world.getServer().runCommand("time set noon");
			world.getConnection().waitForChunksRender();
			ctx.runOnClient(mc -> {
				for (String id : new String[]{"keystrokes", "fps", "coordinates"}) {
					var m = ModuleManager.get(id);
					if (m != null && !m.isEnabled()) {
						m.toggle();
					}
				}
				ModuleManager.syncAll();
			});
			ctx.waitTicks(20);
			ctx.takeScreenshot(P + "2_hud_plain");
			ctx.runOnClient(mc -> setting("liquidglass_hud").set(cast(true)));
			ctx.getInput().holdKey(InputConstants.KEY_W);
			ctx.waitTicks(4);
			ctx.takeScreenshot(P + "2b_hud_glass");
			ctx.getInput().releaseKey(InputConstants.KEY_W);

			ctx.getInput().setCursorPos(770, 260);
			ctx.runOnClient(mc -> mc.gui.setScreen(new MenuScreen()));
			ctx.waitTicks(60);
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK fps on the ring: {}", mc.getFps()));
			ctx.takeScreenshot(P + "3_ring");

			// Visuals → Theme, the cursor over the Glass tab, then holding the (already picked) Theme tab and dragging.
			ctx.runOnClient(mc -> {
				MenuScreen menu = MenuScreen.openOn(MenuScreen::visualsPage, null);
				mc.gui.setScreen(menu);
				if (!Edition.isVoid()) {
					menu.visuals().select(HudThemesTour.section(menu, "Theme"));
				}
			});
			ctx.getInput().setCursorPos(230, 329);
			ctx.waitTicks(60);
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK fps on Visuals: {}", mc.getFps()));
			ctx.takeScreenshot(P + "4_visuals_hover");
			ctx.getInput().setCursorPos(215, 297);
			ctx.waitTicks(3);
			ctx.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(3);
			ctx.getInput().setCursorPos(250, 300);
			ctx.waitTicks(6);
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK held: {}", Pointer.down()));
			ctx.takeScreenshot(P + "5_visuals_held");
			ctx.getInput().setCursorPos(290, 320);
			ctx.waitTicks(2);
			ctx.takeScreenshot(P + "5b_visuals_dragged");
			ctx.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(2);
			ctx.takeScreenshot(P + "5c_visuals_wobble");
			ctx.waitTicks(20);
			ctx.takeScreenshot(P + "5d_visuals_settled");

			ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(MenuScreen::mods, null)));
			ctx.waitTicks(40);
			ctx.takeScreenshot(P + "6_mods_page");

			ctx.getInput().setCursorPos(640, 233);
			ctx.runOnClient(mc -> mc.gui.setScreen(new PauseScreen(true)));
			ctx.waitTicks(30);
			ctx.takeScreenshot(P + "7_pause");

			// Click on release (Kairo 0.4.2): holding "Options..." keeps the pause menu; letting go over it opens Options;
			// dragging off and letting go elsewhere does nothing.
			ctx.getInput().setCursorPos(480, 449);
			ctx.waitTicks(3);
			ctx.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(3);
			ctx.getInput().setCursorPos(500, 452);
			ctx.waitTicks(4);
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK while holding Options...: {}", mc.gui.screen().getClass().getSimpleName()));
			ctx.takeScreenshot(P + "7b_pause_held");
			ctx.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(5);
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK after letting go over it: {}", mc.gui.screen().getClass().getSimpleName()));
			ctx.runOnClient(mc -> mc.gui.setScreen(new PauseScreen(true)));
			ctx.waitTicks(15);
			ctx.getInput().setCursorPos(480, 449);
			ctx.waitTicks(3);
			ctx.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(3);
			ctx.getInput().setCursorPos(640, 660);
			ctx.waitTicks(3);
			ctx.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(5);
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK after dragging off and letting go: {}", mc.gui.screen().getClass().getSimpleName()));
			ctx.runOnClient(mc -> mc.gui.setScreen(new PauseScreen(true)));
			ctx.waitTicks(10);

			// Each part off: Kairo's own glass on the menus, the panorama on the main menu.
			ctx.runOnClient(mc -> {
				setting("liquidglass_minecraft").set(cast(false));
				mc.gui.setScreen(new PauseScreen(true));
			});
			ctx.waitTicks(20);
			ctx.takeScreenshot(P + "8_pause_minecraft_off");
			ctx.runOnClient(mc -> {
				setting("liquidglass_minecraft").set(cast(true));
				setting("liquidglass_menus").set(cast(false));
				setting("liquidglass_background").set(cast(false));
				setting("liquidglass_hud").set(cast(false));
				mc.gui.setScreen(new MainMenuScreen());
			});
			ctx.waitTicks(30);
			ctx.takeScreenshot(P + "9_main_menu_all_off");
			ctx.runOnClient(mc -> {
				setting("liquidglass_menus").set(cast(true));
				setting("liquidglass_background").set(cast(true));
				mc.gui.setScreen(null);
			});
			ctx.waitTicks(5);
		}
		ctx.runOnClient(mc -> mc.gui.setScreen(new TitleScreen()));
		ctx.waitTicks(5);
	}

	@SuppressWarnings("unchecked")
	private static <T> T cast(Object o) {
		return (T) o;
	}

	@SuppressWarnings({"rawtypes"})
	private static dev.mordo.kairo.core.settings.Setting setting(String id) {
		for (var holder : ModuleManager.allHolders()) {
			for (var setting : holder.settings()) {
				if (setting.id().equals(id)) {
					return setting;
				}
			}
		}
		throw new IllegalStateException("No setting " + id);
	}
}
