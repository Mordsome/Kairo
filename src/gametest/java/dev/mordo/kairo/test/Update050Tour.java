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
		if (ShowcaseTour.flag("tour-050-welcome")) {
			// The first-run setup, every step (arrow keys move on; Escape or the last step ends it).
			ctx.runOnClient(mc -> mc.gui.setScreen(new dev.mordo.kairo.gui.welcome.WelcomeScreen(null)));
			ctx.getInput().setCursorPos(800, 870);
			ctx.waitTicks(50);
			ctx.takeScreenshot("setup_" + e + "_step_00");
			for (int i = 1; i <= 14; i++) {
				if (!ctx.computeOnClient(mc -> mc.gui.screen() instanceof dev.mordo.kairo.gui.welcome.WelcomeScreen)) {
					break;
				}
				ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD.getOrCreate(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT));
				ctx.waitTicks(30);
				ctx.takeScreenshot(String.format("setup_%s_step_%02d", e, i));
			}
			return;
		}
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = false);
			world.getServer().runCommand("time set 6000");
			world.getConnection().waitForChunksRender();
			ctx.waitTicks(20);
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK parts: {}", dev.mordo.kairo.part.Parts.loaded()));
			hudNeverOverlaps(ctx);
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
				// Part 4: the ring over the world (no HUD behind it), Mods, a folded PvP section, the crosshair, keybinds, the editor.
				shot(ctx, "050_void_00_p4_ring", () -> MenuScreen.openOn(MenuScreen::ring, null));
				shot(ctx, "050_void_00_p4_mods", () -> MenuScreen.openOn(MenuScreen::mods, null));
				ctx.runOnClient(mc -> dev.mordo.kairo.core.ModuleManager.get(dev.mordo.kairo.mods.Crosshair.class).size.set(20.0));
				ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.forModSettings(dev.mordo.kairo.core.ModuleManager.get("crosshair"), null)));
				ctx.waitTicks(30);
				ctx.takeScreenshot("050_void_00_p4_crosshair");
				ctx.runOnClient(mc -> dev.mordo.kairo.core.ModuleManager.get(dev.mordo.kairo.mods.Crosshair.class).size.reset());
				ctx.runOnClient(mc -> dev.mordo.kairo.core.ModuleManager.get(dev.mordo.kairo.mods.Zoom.class).key.set(
					dev.mordo.kairo.core.keybinds.ClientKeybinds.INSTANCE.openMenu.get()));
				shot(ctx, "050_void_00_p4_keybinds", () -> MenuScreen.openOn(MenuScreen::settings, null));
				ctx.runOnClient(mc -> dev.mordo.kairo.core.ModuleManager.get(dev.mordo.kairo.mods.Zoom.class).key.reset());
				shot(ctx, "050_void_00_p4_editor", () -> new dev.mordo.kairo.gui.layout.LayoutScreen());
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
				kairoShots(ctx);
			}
			ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(MenuScreen::mods, null)));
			ctx.waitTicks(40);
			ctx.takeScreenshot("050_" + e + "_mods");
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
		}
	}

	/** Every HUD element at its default place, at HUD sizes 50% to 200% and two window sizes: no two overlap. */
	private static void hudNeverOverlaps(ClientGameTestContext ctx) {
		double before = ClientSettings.INSTANCE.hudScale.getNormal();
		java.util.List<String> problems = new java.util.ArrayList<>();
		for (int[] size : new int[][] {{1600, 900}, {1024, 640}}) {
			ctx.getInput().resizeWindow(size[0], size[1]);
			for (int pct = 50; pct <= 200; pct += 10) {
				double hud = pct / 100.0;
				ctx.runOnClient(mc -> {
					ClientSettings.INSTANCE.hudScale.set(hud);
					for (var el : dev.mordo.kairo.hud.HudManager.elements()) {
						el.resetPosition();
					}
				});
				ctx.waitTicks(3);
				String where = size[0] + "x" + size[1] + " at " + pct + "%";
				ctx.runOnClient(mc -> {
					float gw = mc.getWindow().getGuiScaledWidth();
					float gh = mc.getWindow().getGuiScaledHeight();
					java.util.List<dev.mordo.kairo.hud.HudElement> shown = new java.util.ArrayList<>();
					java.util.List<float[]> rects = new java.util.ArrayList<>();
					for (var el : dev.mordo.kairo.hud.HudManager.elements()) {
						if (!dev.mordo.kairo.hud.HudManager.isShown(el)) {
							continue;
						}
						float[] p = dev.mordo.kairo.hud.HudManager.place(el, gw, gh).clone();
						shown.add(el);
						rects.add(new float[] {p[0], p[1], el.width() * p[2], el.height() * p[2]});
					}
					for (int i = 0; i < rects.size(); i++) {
						for (int j = i + 1; j < rects.size(); j++) {
							float[] a2 = rects.get(i);
							float[] b2 = rects.get(j);
							if (a2[0] < b2[0] + b2[2] - 0.5f && a2[0] + a2[2] > b2[0] + 0.5f && a2[1] < b2[1] + b2[3] - 0.5f && a2[1] + a2[3] > b2[1] + 0.5f) {
								problems.add(shown.get(i).id() + " and " + shown.get(j).id() + " overlap, " + where);
							}
						}
					}
				});
			}
		}
		ctx.getInput().resizeWindow(1600, 900);
		ctx.runOnClient(mc -> ClientSettings.INSTANCE.hudScale.set(before));
		ctx.waitTicks(3);
		Kairo.LOGGER.info("CHECK hud overlaps: {}", problems.isEmpty() ? "none" : problems);
		if (!problems.isEmpty()) {
			throw new AssertionError("HUD defaults overlap: " + problems);
		}
	}

	/** Plain Kairo 0.5.0: every Visuals section, the Mods page in each layout, and every mod with a preview. */
	private static void kairoShots(ClientGameTestContext ctx) {
		String tag = dev.mordo.kairo.api.Features.ANIMATIONS.has() ? "with_addons" : "no_addons";
		ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(MenuScreen::visualsPage, null)));
		ctx.waitTicks(40);
		java.util.List<String> names = ctx.computeOnClient(mc ->
			((dev.mordo.kairo.gui.menu.VisualsPage) ((MenuScreen) mc.gui.screen()).visualsPage()).sectionNames());
		for (int i = 0; i < names.size(); i++) {
			int k = i;
			ctx.runOnClient(mc -> ((dev.mordo.kairo.gui.menu.VisualsPage) ((MenuScreen) mc.gui.screen()).visualsPage()).select(k));
			ctx.waitTicks(45);
			String file = String.format("kairo_%s_visuals_%02d_%s", tag, i, names.get(i).toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "_"));
			ctx.takeScreenshot(file);
		}
		for (var layout : ClientSettings.ModsLayout.values()) {
			ctx.runOnClient(mc -> ClientSettings.INSTANCE.modsLayout.set(layout));
			shot(ctx, "kairo_" + tag + "_mods_" + layout.name().toLowerCase(java.util.Locale.ROOT), () -> MenuScreen.openOn(MenuScreen::mods, null));
		}
		ctx.runOnClient(mc -> ClientSettings.INSTANCE.modsLayout.reset());
		java.util.List<dev.mordo.kairo.core.Module> withPreview = ctx.computeOnClient(mc -> dev.mordo.kairo.core.ModuleManager.modules().stream()
			.filter(m -> dev.mordo.kairo.gui.preview.ModPreviews.scene(m) != null || dev.mordo.kairo.gui.preview.ModPreviews.flat(m) != null
				|| dev.mordo.kairo.gui.preview.ModPreviews.tools(m) != null || m instanceof dev.mordo.kairo.hud.HudElement).toList());
		for (var module : withPreview) {
			ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.forModSettings(module, null)));
			ctx.waitTicks(50);
			ctx.takeScreenshot("kairo_" + tag + "_mod_" + module.id());
		}
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
	}

	private static void shot(ClientGameTestContext ctx, String name, java.util.function.Supplier<net.minecraft.client.gui.screens.Screen> screen) {
		ctx.runOnClient(mc -> mc.gui.setScreen(screen.get()));
		ctx.waitTicks(40);
		ctx.takeScreenshot(name);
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
