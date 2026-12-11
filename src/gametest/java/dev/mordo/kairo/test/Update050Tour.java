package dev.mordo.kairo.test;

import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Edition;
import dev.mordo.kairo.gui.menu.MenuScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import java.util.function.Consumer;

/**
 * Kairo 0.5.0 (run with build/tour-050, in both editions): the pages that changed. Kairo Void's Visuals as a list
 * beside its detail (a plain row, a picture picker, the presets gallery, Interface, search, "what's on"); plain
 * Kairo's Mods and Visuals without the parts.
 */
final class Update050Tour {
	void run(ClientGameTestContext ctx) {
		ctx.getInput().resizeWindow(1600, 900);
		ctx.waitFor(mc -> mc.gui.overlay() == null);
		ctx.runOnClient(mc -> ClientSettings.INSTANCE.onboarded.set(true));
		String e = Edition.isVoid() ? "void" : "kairo";
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = false);
			world.getServer().runCommand("time set 6000");
			world.getConnection().waitForChunksRender();
			ctx.waitTicks(20);
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK parts: {}", dev.mordo.kairo.part.Parts.loaded()));
			if (Edition.isVoid()) {
				ctx.runOnClient(mc -> {
					MenuScreen screen = MenuScreen.openOn(MenuScreen::visualsPage, null);
					String text = ((dev.mordo.kairo.gui.menu.VoidVisualsPage) screen.visualsPage()).describeAll();
					try {
						java.nio.file.Files.writeString(java.nio.file.Path.of(System.getProperty("user.dir"), "..", "void-visuals.md"), text);
					} catch (java.io.IOException ex) {
						throw new java.io.UncheckedIOException(ex);
					}
				});
				// The live previews, a few frames through each loop.
				voidPage(ctx, "050_void_00_y_peek_button", p -> p.openVisual("Low health"));
				ctx.runOnClient(mc -> dev.mordo.kairo.gui.preview.Peek.testHold = true);
				ctx.waitTicks(20);
				ctx.takeScreenshot("050_void_00_y_peek_on");
				ctx.runOnClient(mc -> dev.mordo.kairo.gui.preview.Peek.testHold = false);
				ctx.waitTicks(10);
				for (String id : new String[] {"hit_sounds", "fullbright"}) {
					ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.forModSettings(dev.mordo.kairo.core.ModuleManager.get(id), null)));
					ctx.waitTicks(30);
					ctx.takeScreenshot("050_void_00_z_mod_" + id);
				}
				if (ShowcaseTour.flag("tour-050-preview")) {
					return;
				}
				voidPage(ctx, "050_void_01_favourites", p -> p.select(dev.mordo.kairo.gui.menu.VoidVisualsPage.Group.FAVOURITES));
				voidPage(ctx, "050_void_02_hit_effects", p -> p.openVisual("Hit effects"));
				voidPage(ctx, "050_void_03_hit_feel", p -> p.openVisual("Hit feel"));
				voidPage(ctx, "050_void_04_damage_numbers", p -> p.openVisual("Damage numbers"));
				voidPage(ctx, "050_void_05_crystals", p -> p.openVisual("Crystals"));
				voidPage(ctx, "050_void_06_weapon_light", p -> p.openVisual("Weapon light"));
				voidPage(ctx, "050_void_07_ambient_lights", p -> p.openVisual("Ambient lights"));
				voidPage(ctx, "050_void_08_sky", p -> p.openVisual("Sky"));
				voidPage(ctx, "050_void_09_search_rift", p -> p.searchFor("rift"));
				voidPage(ctx, "050_void_10_atmosphere", p -> p.openVisual("Atmosphere"));
				voidPage(ctx, "050_void_11_aura", p -> p.openVisual("Aura"));
				voidPage(ctx, "050_void_12_lens", p -> p.openVisual("Lens"));
				voidPage(ctx, "050_void_13_presets", p -> p.select(dev.mordo.kairo.gui.menu.VoidVisualsPage.Group.PRESETS));
				voidPage(ctx, "050_void_14_interface", p -> p.select(dev.mordo.kairo.gui.menu.VoidVisualsPage.Group.INTERFACE));
				voidPage(ctx, "050_void_15_whats_on", dev.mordo.kairo.gui.menu.VoidVisualsPage::showOnlyOn);
				voidPage(ctx, "050_void_16_kills", p -> p.openVisual("Kill streak crown"));
			} else {
				ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(MenuScreen::visualsPage, null)));
				ctx.waitTicks(40);
				ctx.takeScreenshot("050_kairo_1_visuals");
				for (int i = 0; i < 8; i++) {
					int k = i;
					ctx.runOnClient(mc -> ((dev.mordo.kairo.gui.menu.VisualsPage) ((MenuScreen) mc.gui.screen()).visualsPage()).select(k));
					ctx.waitTicks(30);
					ctx.takeScreenshot("050_kairo_1_visuals_" + k);
				}
			}
			ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(MenuScreen::mods, null)));
			ctx.waitTicks(40);
			ctx.takeScreenshot("050_" + e + "_mods");
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
		}
	}

	private static void previews(net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext ctx, String name, String visual, int frames,
								 int every) {
		voidPage(ctx, "050_void_" + name, p -> p.openVisual(visual));
		for (int i = 0; i < frames; i++) {
			ctx.waitTicks(every);
			ctx.takeScreenshot(String.format("050_void_%s_%02d", name, i));
		}
	}

	private static void voidPage(ClientGameTestContext ctx, String name, Consumer<dev.mordo.kairo.gui.menu.VoidVisualsPage> setup) {
		ctx.runOnClient(mc -> {
			MenuScreen screen = MenuScreen.openOn(MenuScreen::visualsPage, null);
			mc.gui.setScreen(screen);
			setup.accept((dev.mordo.kairo.gui.menu.VoidVisualsPage) screen.visualsPage());
		});
		ctx.waitTicks(40);
		ctx.takeScreenshot(name);
	}
}
