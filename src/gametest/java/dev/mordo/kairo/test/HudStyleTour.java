package dev.mordo.kairo.test;

import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.gui.menu.MenuScreen;
import dev.mordo.kairo.hud.HudElement;
import dev.mordo.kairo.hud.HudManager;
import dev.mordo.kairo.hud.KeystrokesHud;
import dev.mordo.kairo.hud.SharedHudStyle;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** The shared HUD style: the move from 0.4 (nobody's HUD changes), reading it live, own styles, share codes, pages. */
final class HudStyleTour {
	void run(ClientGameTestContext ctx, String e) {
		ctx.runOnClient(mc -> {
			SharedHudStyle shared = ModuleManager.get(SharedHudStyle.class);
			ClientSettings.INSTANCE.onboarded.set(true);
			// Everyone the same (corner radius 4 everywhere): shared, with that value.
			for (HudElement h : HudManager.elements()) {
				h.background.set(true);
				h.cornerRadius.set(4.0);
			}
			shared.move();
			boolean sameShared = SharedHudStyle.on() && shared.cornerRadius.floatValue() == 4f;
			// One mod different: each its own, and every mod reads its own value again.
			ModuleManager.get(KeystrokesHud.class).cornerRadius.set(6.0);
			shared.move();
			boolean differentOwn = !SharedHudStyle.on() && ModuleManager.get(KeystrokesHud.class).cornerRadius.floatValue() == 6f;
			// Shared again: Keystrokes reads the shared value; giving it its own style starts from the shared one.
			shared.enabled.set(true);
			shared.cornerRadius.set(2.0);
			KeystrokesHud keys = ModuleManager.get(KeystrokesHud.class);
			boolean reads = keys.cornerRadius.floatValue() == 2f && keys.cornerRadius.getNormal() == 6.0;
			keys.takeOwnStyle();
			boolean own = keys.ownStyle.getNormal() && keys.cornerRadius.floatValue() == 2f;
			boolean code = dev.mordo.kairo.core.LookCodes.export().length() > 0;
			Kairo.LOGGER.info("CHECK hud style: same->shared {}, different->own {}, reads shared {}, own from shared {}, code {}",
				sameShared, differentOwn, reads, own, code);
			keys.ownStyle.set(false);
		});
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = false);
			world.getConnection().waitForChunksRender();
			ctx.waitTicks(20);
			ctx.runOnClient(mc -> {
				SharedHudStyle shared = ModuleManager.get(SharedHudStyle.class);
				shared.cornerRadius.set(5.0);
				shared.valueColor.set(0xFFFF9A52);
			});
			ctx.waitTicks(10);
			ctx.takeScreenshot("hudstyle_" + e + "_00_hud_shared");
			ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(MenuScreen::mods, null)));
			ctx.waitTicks(30);
			ctx.takeScreenshot("hudstyle_" + e + "_01_mods_card");
			ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.forModSettings(ModuleManager.get(SharedHudStyle.class), null)));
			ctx.waitTicks(30);
			ctx.takeScreenshot("hudstyle_" + e + "_02_style_page");
			ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.forModSettings(ModuleManager.get(KeystrokesHud.class), null)));
			ctx.waitTicks(30);
			ctx.takeScreenshot("hudstyle_" + e + "_03_mod_shared");
			ctx.runOnClient(mc -> ModuleManager.get(KeystrokesHud.class).takeOwnStyle());
			ctx.waitTicks(15);
			ctx.takeScreenshot("hudstyle_" + e + "_04_mod_own");
			ctx.runOnClient(mc -> {
				KeystrokesHud keys = ModuleManager.get(KeystrokesHud.class);
				keys.ownStyle.set(false);
				for (HudElement h : HudManager.elements()) {
					for (var s : h.style()) {
						s.reset();
					}
				}
				for (var s : ModuleManager.get(SharedHudStyle.class).style()) {
					s.reset();
				}
				mc.gui.setScreen(null);
			});
			ctx.waitTicks(5);
		}
	}
}
