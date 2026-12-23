package dev.mordo.kairo.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.api.Addons;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Edition;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.gui.main.MainMenuScreen;
import dev.mordo.kairo.gui.menu.MenuScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/**
 * The Overload addon (run with build/tour-overload and -Paddons=...): the main menu with each ornament level, the
 * HUD, the ring, Kairo's pages, the Theme picker, the pause menu, the inventory and a chest (repainted), an accent
 * change without a reload, and the start-up screen.
 */
final class OverloadTour {
	private static final String P = "overload_" + (Edition.isVoid() ? "void_" : "kairo_");

	void run(ClientGameTestContext ctx) {
		ctx.getInput().resizeWindow(1280, 720);
		ctx.waitFor(mc -> mc.gui.overlay() == null);
		ctx.runOnClient(mc -> {
			ClientSettings s = ClientSettings.INSTANCE;
			s.onboarded.set(true);
			s.menuLook.set("overload");
			s.hudLook.set("overload");
			Kairo.LOGGER.info("CHECK addons loaded: {}", Addons.loaded().stream().map(Addons.Loaded::id).toList());
			Kairo.LOGGER.info("CHECK menu look: {}, HUD look: {}, look pack active: {}", s.menuLook.get(), s.hudLook.get(),
				dev.mordo.kairo.gui.LookPack.active());
			setEnum("overload_ornaments", "FEW");
			mc.gui.setScreen(new MainMenuScreen());
		});
		ctx.waitTicks(60);
		ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK fps on the main menu: {}", mc.getFps()));
		ctx.takeScreenshot(P + "1_main_menu_few");
		ctx.runOnClient(mc -> setEnum("overload_ornaments", "FULL"));
		ctx.waitTicks(5);
		ctx.takeScreenshot(P + "1b_main_menu_full");
		ctx.runOnClient(mc -> setEnum("overload_ornaments", "CLEAN"));
		ctx.waitTicks(5);
		ctx.takeScreenshot(P + "1c_main_menu_clean");
		ctx.runOnClient(mc -> setEnum("overload_ornaments", "FEW"));
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = false);
			world.getServer().runCommand("tp @p 0 -60 0 0 20");
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("give @p diamond_sword");
			world.getServer().runCommand("give @p bread 12");
			world.getServer().runCommand("give @p oak_planks 40");
			world.getServer().runCommand("experience add @p 5 levels");
			world.getServer().runCommand("experience add @p 40 points");
			world.getServer().runCommand("setblock 1 -60 2 chest");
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
			ctx.waitTicks(60);
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK fps in the world: {}", mc.getFps()));
			ctx.getInput().holdKey(InputConstants.KEY_W);
			ctx.waitTicks(4);
			ctx.takeScreenshot(P + "2_hud");
			ctx.getInput().releaseKey(InputConstants.KEY_W);
			ctx.runOnClient(mc -> mc.gui.setScreen(new MenuScreen()));
			ctx.waitTicks(60);
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK fps on the ring: {}", mc.getFps()));
			ctx.takeScreenshot(P + "3_ring");
			ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(MenuScreen::mods, null)));
			ctx.waitTicks(60);
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK fps on the Mods page: {}", mc.getFps()));
			ctx.takeScreenshot(P + "4_mods_page");
			ctx.runOnClient(mc -> {
				MenuScreen menu = MenuScreen.openOn(MenuScreen::visualsPage, null);
				mc.gui.setScreen(menu);
				if (!Edition.isVoid()) {
					menu.visuals().select(HudThemesTour.section(menu, "Theme"));
				}
			});
			ctx.waitTicks(30);
			ctx.takeScreenshot(P + "5_visuals_theme");
			ctx.runOnClient(mc -> setEnum("overload_ornaments", "FULL"));
			ctx.waitTicks(5);
			ctx.takeScreenshot(P + "5b_visuals_theme_full");
			ctx.runOnClient(mc -> {
				setEnum("overload_ornaments", "FEW");
				mc.gui.setScreen(new PauseScreen(true));
			});
			ctx.waitTicks(20);
			ctx.takeScreenshot(P + "6_pause");
			ctx.runOnClient(mc -> mc.gui.setScreen(new InventoryScreen(mc.player)));
			ctx.waitTicks(15);
			ctx.takeScreenshot(P + "7_inventory");
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
			world.getServer().runCommand("item replace block 1 -60 2 container.0 with gold_ingot 7");
			ctx.runOnClient(mc -> {
				var hit = new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(1.5, -59.5, 2.5),
					net.minecraft.core.Direction.UP, new net.minecraft.core.BlockPos(1, -60, 2), false);
				mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
			});
			ctx.waitTicks(15);
			ctx.takeScreenshot(P + "8_chest");
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
			// Another accent: no reload (no loading overlay); the inventory and HUD take the new colour.
			ctx.runOnClient(mc -> setEnum("overload_accent", "PINK"));
			boolean[] overlay = {false};
			for (int i = 0; i < 80; i++) {
				ctx.waitTicks(1);
				if (ctx.computeOnClient(mc -> mc.gui.overlay() != null)) {
					overlay[0] = true;
				}
			}
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK accent change showed a loading screen: {}", overlay[0]));
			ctx.takeScreenshot(P + "9_pink_hud");
			ctx.runOnClient(mc -> mc.gui.setScreen(new MenuScreen()));
			ctx.waitTicks(30);
			ctx.takeScreenshot(P + "9b_pink_ring");
			ctx.runOnClient(mc -> {
				mc.gui.setScreen(null);
				setEnum("overload_accent", "ACID");
			});
			ctx.waitTicks(40);
			// The black picked block (Kairo 0.5.0 asks for text per surface): Visuals, the ring and the pause menu.
			ctx.runOnClient(mc -> {
				setEnum("overload_selected", "BLACK");
				MenuScreen menu = MenuScreen.openOn(MenuScreen::visualsPage, null);
				mc.gui.setScreen(menu);
				if (!Edition.isVoid()) {
					menu.visuals().select(HudThemesTour.section(menu, "Theme"));
				}
			});
			ctx.waitTicks(30);
			ctx.takeScreenshot(P + "11_black_visuals");
			ctx.runOnClient(mc -> mc.gui.setScreen(new MenuScreen()));
			ctx.waitTicks(30);
			ctx.takeScreenshot(P + "11b_black_ring");
			ctx.runOnClient(mc -> mc.gui.setScreen(new MainMenuScreen()));
			ctx.waitTicks(30);
			ctx.takeScreenshot(P + "11c_black_main_menu");
			ctx.runOnClient(mc -> {
				setEnum("overload_selected", "ACID");
				mc.gui.setScreen(null);
			});
			ctx.waitTicks(10);
			// The start-up screen: a resource reload shows it.
			ctx.runOnClient(mc -> mc.reloadResourcePacks());
			ctx.waitTicks(12);
			ctx.takeScreenshot(P + "10_boot_screen");
			ctx.waitFor(mc -> mc.gui.overlay() == null, 1200);
		}
		ctx.runOnClient(mc -> mc.gui.setScreen(new TitleScreen()));
		ctx.waitTicks(5);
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

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void setEnum(String id, String name) {
		dev.mordo.kairo.core.settings.Setting setting = setting(id);
		for (Object value : setting.getDefault().getClass().getEnumConstants()) {
			if (((Enum<?>) value).name().equals(name)) {
				setting.set(value);
			}
		}
	}
}
