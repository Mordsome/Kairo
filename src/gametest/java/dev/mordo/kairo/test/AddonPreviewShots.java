package dev.mordo.kairo.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.api.Addons;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.GameVisuals;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.gui.menu.MenuScreen;
import dev.mordo.kairo.gui.widgets.ThemePicker;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The addons' preview pictures for the launcher (-Ppictures -PaddonPreviews=<KairoAddons' addons folder>, with every
 * addon and part loaded): one real 1280 x 720 picture per addon in the picture test's fixed scene, written as
 * {@code <addon>/preview.jpg}. An addon that isn't loaded is skipped (and named in the log). Kairo 98 doesn't go
 * together with the other looks, so run once per look addon.
 */
final class AddonPreviewShots {
	static final int W = 1280;
	static final int H = 720;

	private final PictureTour tour;
	private final Path out;
	private Set<String> loaded;

	AddonPreviewShots(PictureTour tour, Path out) {
		this.tour = tour;
		this.out = out;
	}

	static boolean wanted() {
		return System.getProperty("kairo.addonpreviews") != null;
	}

	void run() {
		var ctx = tour.ctx();
		loaded = ctx.computeOnClient(mc -> Addons.loaded().stream().map(Addons.Loaded::id).collect(Collectors.toSet()));
		dev.mordo.kairo.Kairo.LOGGER.info("CHECK addon previews: loaded {}", loaded);
		GameVisuals v = GameVisuals.INSTANCE;

		if (has("animations")) {
			tour.handShots(true);
			tour.scene();
			tour.hold("minecraft:netherite_sword[minecraft:enchantments={\"minecraft:sharpness\":5}]");
			// Weapon inspect, with the shimmer and outline and the shimmer in your colour: the addon's looks at once.
			ctx.runOnClient(mc -> {
				v.inspectStyle.set(GameVisuals.InspectStyle.LOOK_OVER);
				v.heldShine.set(GameVisuals.HeldShine.BOTH);
				v.glintColor.set(GameVisuals.GlintColor.ACCENT);
			});
			ctx.waitTicks(15);
			ctx.runOnClient(mc -> dev.mordo.kairo.animations.HandAnimations.inspect());
			ctx.waitTicks(14);
			shoot("animations");
			ctx.waitTicks(40);
			ctx.runOnClient(mc -> {
				v.inspectStyle.reset();
				v.heldShine.reset();
				v.glintColor.reset();
			});
			tour.handShots(false);
		}

		if (has("combat-effects")) {
			tour.handShots(true);
			tour.scene();
			tour.hold("minecraft:netherite_axe");
			ctx.runOnClient(mc -> {
				v.hitBurst.set(GameVisuals.HitBurst.SPARKS);
				v.hitAmount.set(2.0);
				v.damageNumbers.set(true);
			});
			int id = tour.dummy(2.6, 20);
			tour.attack(id);
			ctx.waitTicks(4);
			shoot("combat-effects");
			ctx.runOnClient(mc -> {
				v.hitBurst.reset();
				v.hitAmount.reset();
				v.damageNumbers.reset();
			});
			tour.clearMobs();
			tour.handShots(false);
		}

		if (has("music")) {
			tour.scene();
			ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.forModSettings(ModuleManager.get("now_playing"), null)));
			ctx.waitTicks(40);
			shoot("music");
			closeMenu();
		}

		if (has("plastic-menus")) {
			theme("plastic");
			tour.scene();
			ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(MenuScreen::mods, null)));
			ctx.waitTicks(40);
			shoot("plastic-menus");
			closeMenu();
		}

		if (has("themes")) {
			theme("neon");
			tour.scene();
			ctx.runOnClient(mc -> mc.gui.setScreen(new MenuScreen()));
			ctx.waitTicks(40);
			shoot("themes");
			closeMenu();
		}

		if (has("kairo-98")) {
			theme("kairo-98");
			ctx.runOnClient(mc -> ClientSettings.INSTANCE.homeMenu.set("kairo-98-start"));
			tour.scene();
			ctx.runOnClient(mc -> mc.gui.setScreen(new MenuScreen()));
			ctx.waitTicks(40);
			shoot("kairo-98");
			closeMenu();
			ctx.runOnClient(mc -> ClientSettings.INSTANCE.homeMenu.reset());
		}

		if (has("command-bar")) {
			theme(Addons.DEFAULT_LOOK);
			ctx.runOnClient(mc -> ClientSettings.INSTANCE.homeMenu.set("command-bar"));
			tour.scene();
			ctx.runOnClient(mc -> mc.gui.setScreen(new MenuScreen()));
			ctx.waitTicks(30);
			ctx.takeScreenshot("addon_check_command_bar_tiles");
			ctx.getInput().typeChars("sky");
			ctx.waitTicks(15);
			shoot("command-bar");
			closeMenu();
			ctx.runOnClient(mc -> ClientSettings.INSTANCE.homeMenu.reset());
		}
		theme(Addons.DEFAULT_LOOK);
		themeCards();
	}

	/**
	 * Since Kairo 0.5.0: each addon theme's card in Look → Themes, the ring screen with its corners and HUD mods in the
	 * theme, saved in the addon at assets/kairo/pictures/theme/addon/&lt;look id&gt;.jpg (see SPEC.md).
	 */
	private void themeCards() {
		var ctx = tour.ctx();
		tour.scene();
		tour.hud(true);
		for (dev.mordo.kairo.gui.look.Themes.Theme t : ctx.computeOnClient(mc -> dev.mordo.kairo.gui.look.Themes.all())) {
			if (t.entry() == null) {
				continue;
			}
			String look = t.entry().id();
			String owner = ctx.computeOnClient(mc -> Addons.ownerOf(look));
			if (owner == null) {
				continue;
			}
			String folder = owner.startsWith("kairo-addon-") ? owner.substring("kairo-addon-".length()) : owner;
			ctx.runOnClient(mc -> dev.mordo.kairo.gui.look.Themes.use(t));
			// A look that repaints Minecraft's images reloads them first: wait for that.
			// (the reload can start a little after the pick, so wait twice).
			ctx.waitTicks(40);
			ctx.waitFor(mc -> mc.gui.overlay() == null);
			ctx.waitTicks(20);
			ctx.waitFor(mc -> mc.gui.overlay() == null);
			// and for a start-up screen to fade out.
			ctx.waitTicks(40);
			// Kairo 98's taskbar replaces the ring: its card shows that, as its launcher picture does.
			boolean start = look.equals("kairo-98");
			ctx.runOnClient(mc -> {
				if (start) {
					ClientSettings.INSTANCE.homeMenu.set("kairo-98-start");
				}
				mc.gui.setScreen(new MenuScreen());
			});
			ctx.getInput().setCursorPos(2, 2);
			ctx.waitTicks(60);
			ctx.runOnClient(mc -> mc.gui.toastManager().clear());
			Path png = ctx.takeScreenshot("addon_theme_" + look);
			try {
				PictureTour.save(ImageIO.read(png.toFile()), out.resolve(folder).resolve("src/main/resources/assets/kairo/pictures/theme/addon")
					.resolve(look + ".jpg"));
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			dev.mordo.kairo.Kairo.LOGGER.info("CHECK addon theme picture: {} ({})", look, folder);
			closeMenu();
			if (look.equals("glass")) {
				// A check, not a picture: Look → Ring and corners says the ring comes from the theme.
				ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(m -> m.look().at(dev.mordo.kairo.gui.menu.LookPage.RING), null)));
				ctx.waitTicks(30);
				ctx.takeScreenshot("addon_check_ring_page_" + look);
				String says = ctx.computeOnClient(mc -> ClientSettings.INSTANCE.ringStyle.descriptionText());
				dev.mordo.kairo.Kairo.LOGGER.info("CHECK ring style says: {}", says);
				closeMenu();
			}
			ctx.runOnClient(mc -> ClientSettings.INSTANCE.homeMenu.reset());
		}
		ctx.runOnClient(mc -> dev.mordo.kairo.gui.look.Themes.use(dev.mordo.kairo.gui.look.Themes.all().getFirst()));
		tour.hud(false);
	}

	private boolean has(String id) {
		// Parts aren't listed as loaded addons: they count when Fabric loaded them.
		boolean part = java.util.List.of("animations", "combat-effects", "music").contains(id);
		boolean on = part ? net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("kairo-addon-" + id)
			: loaded.contains(id) || loaded.contains("kairo-addon-" + id);
		if (!on) {
			dev.mordo.kairo.Kairo.LOGGER.warn("CHECK addon previews: {} isn't loaded, no picture", id);
		}
		return on;
	}

	private void theme(String id) {
		tour.ctx().runOnClient(mc -> {
			for (ThemePicker.Entry e : ThemePicker.entries()) {
				if (e.id().equals(id)) {
					e.apply();
					return;
				}
			}
			ClientSettings.INSTANCE.menuLook.set(id);
			ClientSettings.INSTANCE.hudLook.set(id);
		});
		tour.ctx().waitTicks(10);
	}

	private void closeMenu() {
		tour.ctx().getInput().pressKey(InputConstants.KEY_ESCAPE);
		tour.ctx().waitTicks(10);
		tour.ctx().runOnClient(mc -> mc.gui.setScreen(null));
		tour.ctx().waitTicks(10);
	}

	private void shoot(String addon) {
		var ctx = tour.ctx();
		ctx.runOnClient(mc -> mc.gui.toastManager().clear());
		Path png = ctx.takeScreenshot("addon_preview_" + addon);
		try {
			Path dir = out.resolve(addon);
			if (!Files.isDirectory(dir)) {
				throw new AssertionError("No folder for addon " + addon + " in " + out);
			}
			PictureTour.save(ImageIO.read(png.toFile()), dir.resolve("preview.jpg"), W, H);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
