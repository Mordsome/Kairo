package dev.mordo.kairo.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.core.Edition;
import dev.mordo.kairo.core.ModuleManager;
import dev.mordo.kairo.gui.menu.MenuScreen;
import dev.mordo.kairo.gui.menu.VoidVisualsPage;
import dev.mordo.kairo.gui.preview.Peek;
import dev.mordo.kairo.gui.welcome.FirstStart;
import dev.mordo.kairo.gui.welcome.IntroScreen;
import dev.mordo.kairo.hud.SharedHudStyle;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Screenshots of everything new in 0.5.0, at 1920 x 1080 (run with build/tour-050 and build/tour-050-features, in
 * both editions, with the parts and Music): the first start, Void's Visuals, the live previews (3D and Hold to peek),
 * the HUD style, and the parts. Files are called feat_<edition>_<nn>_<what it shows>.
 */
final class FeatureShots {
	private static final float[] KAIRO_MOMENTS = {2.2f, 3.5f, 5.2f, 6.7f, 7.6f, 9.6f};
	private static final float[] VOID_MOMENTS = {1.4f, 2.75f, 3.45f, 3.95f, 4.5f, 5.8f};

	private ClientGameTestContext ctx;
	private String e;
	private int n;

	void run(ClientGameTestContext ctx) {
		this.ctx = ctx;
		this.e = Edition.isVoid() ? "void" : "kairo";
		ctx.getInput().resizeWindow(1920, 1080);
		ctx.waitTicks(10);
		away();
		if (ShowcaseTour.flag("tour-050-tabs")) {
			everyVoidTab();
			return;
		}
		firstStart();
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = false);
			world.getServer().runCommand("time set 6000");
			world.getServer().runCommand("gamerule advance_time false");
			world.getConnection().waitForChunksRender();
			ctx.waitTicks(40);
			away();
			if (Edition.isVoid()) {
				voidVisuals();
			} else {
				kairoVisuals();
			}
			previews();
			hudStyle();
			music();
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
		}
	}

	/** The cursor in a corner, so nothing shows a hover. */
	private void away() {
		ctx.getInput().setCursorPos(4, 4);
	}

	private void shoot(String what) {
		ctx.runOnClient(mc -> mc.gui.toastManager().clear());
		ctx.takeScreenshot(String.format(Locale.ROOT, "feat_%s_%02d_%s", e, n++, what));
	}

	private void key(int key, int wait) {
		ctx.getInput().pressKey(InputConstants.Type.KEYBOARD.getOrCreate(key));
		ctx.waitTicks(wait);
	}

	// ---- the first start ----

	private void firstStart() {
		ctx.runOnClient(mc -> mc.gui.setScreen(FirstStart.begin(null, null)));
		ctx.waitTicks(60);
		shoot("first_start_before_we_start");
		key(InputConstants.KEY_RETURN, 10);
		float[] moments = Edition.isVoid() ? VOID_MOMENTS : KAIRO_MOMENTS;
		for (int i = 0; i < moments.length; i++) {
			float at = moments[i];
			ctx.runOnClient(mc -> IntroScreen.testTime = at);
			ctx.waitTicks(i == 0 ? 30 : 8);
			shoot("first_start_intro_" + Float.toString(at).replace('.', '_') + "s");
		}
		ctx.runOnClient(mc -> IntroScreen.testTime = -1);
		key(InputConstants.KEY_SPACE, 40);
		String[] steps = Edition.isVoid() ? new String[] {"setup_1_preset", "setup_2_quality", "setup_3_comfort", "finish"}
			: new String[] {"setup_1_colour", "setup_2_menu_and_hud", "setup_3_comfort", "finish"};
		for (int step = 0; step < steps.length; step++) {
			ctx.waitTicks(step == 3 ? 60 : 30);
			shoot("first_start_" + steps[step]);
			if (step < 3) {
				key(InputConstants.KEY_RETURN, 0);
			}
		}
		key(InputConstants.KEY_RETURN, 40);
		ctx.runOnClient(mc -> {
			ClientSettings.INSTANCE.onboarded.set(true);
			mc.gui.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
		});
		ctx.waitTicks(20);
	}

	/** build/tour-050-tabs, Void only: every effect in every group, every Interface section, and the other new pages. */
	private void everyVoidTab() {
		String[][] groups = {
			{"combat", "Hit effects", "Hit feel", "Damage numbers", "Kills", "Crystals", "Shield flare", "Mace slam", "Death and respawn", "Sound pack", "Totem blast", "Light particles"},
			{"hand", "Attack animation", "Mining animation", "Inspect", "Weapon light", "Held item"},
			{"world", "Ambient lights", "Block effects", "Block overlay", "XP glow", "Portal glow", "Projectile trails", "Item physics", "Explosions", "Nametags"},
			{"sky", "Sky", "Sky wonders", "Reactive sky", "Atmosphere"},
			{"you", "Aura", "Player trail", "Your look", "Movement effects", "Companion"},
			{"screen", "Colour filter", "Lens", "Motion", "Low health"}};
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = false);
			world.getServer().runCommand("time set 6000");
			world.getServer().runCommand("gamerule advance_time false");
			world.getConnection().waitForChunksRender();
			ctx.waitTicks(40);
			away();
			screen("ring_menu", () -> MenuScreen.openOn(MenuScreen::ring, null));
			screen("mods_page", () -> MenuScreen.openOn(MenuScreen::mods, null));
			voidPage("favourites", p -> p.select(VoidVisualsPage.Group.FAVOURITES));
			voidPage("presets", p -> p.select(VoidVisualsPage.Group.PRESETS));
			for (String[] group : groups) {
				for (int i = 1; i < group.length; i++) {
					String name = group[i];
					voidPage(group[0] + "_" + name.toLowerCase(Locale.ROOT).replace(' ', '_'), p -> p.openVisual(name));
				}
			}
			for (String section : new String[] {"Colours", "Ring", "HUD", "Menus", "Size", "Motion"}) {
				voidPage("interface_" + section.toLowerCase(Locale.ROOT), p -> {
					p.select(VoidVisualsPage.Group.INTERFACE);
					focusSection(p, section);
				});
			}
			voidPage("search", p -> p.searchFor("rift"));
			voidPage("whats_on", VoidVisualsPage::showOnlyOn);
			screen("layout_editor", () -> new dev.mordo.kairo.gui.layout.LayoutScreen());
			screen("settings_page", () -> MenuScreen.openOn(MenuScreen::settings, null));
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
		}
	}

	/** Scrolls Interface to a section ("Motion" is also an effect's name, so openVisual can't reach it). */
	private static void focusSection(VoidVisualsPage page, String title) {
		try {
			var method = VoidVisualsPage.class.getDeclaredMethod("interfaceList");
			method.setAccessible(true);
			((dev.mordo.kairo.gui.widgets.SettingsList) method.invoke(page)).focus(title.toUpperCase(Locale.ROOT));
		} catch (ReflectiveOperationException ex) {
			throw new AssertionError(ex);
		}
	}

	// ---- Visuals ----

	private void voidVisuals() {
		voidPage("void_visuals_favourites", p -> p.select(VoidVisualsPage.Group.FAVOURITES));
		voidPage("void_visuals_presets", p -> p.select(VoidVisualsPage.Group.PRESETS));
		voidPage("void_visuals_combat_hit_effects", p -> p.openVisual("Hit effects"));
		voidPage("void_visuals_hand_weapon_light", p -> p.openVisual("Weapon light"));
		voidPage("void_visuals_world_ambient_lights", p -> p.openVisual("Ambient lights"));
		voidPage("void_visuals_sky_sky_wonders", p -> p.openVisual("Sky wonders"));
		voidPage("void_visuals_you_aura", p -> p.openVisual("Aura"));
		voidPage("void_visuals_screen_colour_filter", p -> p.openVisual("Colour filter"));
		voidPage("void_visuals_interface", p -> p.select(VoidVisualsPage.Group.INTERFACE));
	}

	private void kairoVisuals() {
		ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(MenuScreen::visualsPage, null)));
		ctx.waitTicks(40);
		java.util.List<String> names = ctx.computeOnClient(mc ->
			((dev.mordo.kairo.gui.menu.VisualsPage) ((MenuScreen) mc.gui.screen()).visualsPage()).sectionNames());
		Kairo.LOGGER.info("CHECK feature shots: Visuals sections {}", names);
		for (int i = 0; i < names.size(); i++) {
			int k = i;
			ctx.runOnClient(mc -> ((dev.mordo.kairo.gui.menu.VisualsPage) ((MenuScreen) mc.gui.screen()).visualsPage()).select(k));
			ctx.waitTicks(50);
			shoot("visuals_" + names.get(i).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_"));
		}
		screen("mods_page_with_parts", () -> MenuScreen.openOn(MenuScreen::mods, null));
	}

	// ---- live previews ----

	private void previews() {
		if (Edition.isVoid()) {
			// 3D: the stage turns; two frames apart.
			voidPage("preview_3d_hit_effects", p -> p.openVisual("Hit effects"));
			ctx.waitTicks(30);
			shoot("preview_3d_hit_effects_later");
			voidPage("preview_3d_crystals", p -> p.openVisual("Crystals"));
			voidPage("preview_picture_atmosphere", p -> p.openVisual("Atmosphere"));
			// An atmosphere on, so peeking shows it on the real world.
			ctx.runOnClient(mc -> dev.mordo.kairo.core.VoidSettings.INSTANCE.atmosphere.set(dev.mordo.kairo.core.VoidSettings.Atmosphere.SAKURA));
			peek("preview_hold_to_peek_atmosphere_sakura", () -> {
				MenuScreen s = MenuScreen.openOn(MenuScreen::visualsPage, null);
				((VoidVisualsPage) s.visualsPage()).openVisual("Atmosphere");
				return s;
			});
			ctx.runOnClient(mc -> dev.mordo.kairo.core.VoidSettings.INSTANCE.atmosphere.reset());
		} else {
			mod("preview_3d_block_outline", "block_outline");
			mod("preview_3d_totem_pops", "totem_pops");
			mod("preview_3d_item_scale", "item_scale");
			mod("preview_picture_time_changer", "time_changer");
			// Time Changer on at sunset, so peeking shows the change on the real world.
			ctx.runOnClient(mc -> {
				var time = ModuleManager.get(dev.mordo.kairo.mods.TimeChanger.class);
				time.hour.set(19.0);
				if (!time.isEnabled()) {
					time.toggle();
				}
			});
			peek("preview_hold_to_peek_time_changer_sunset", () -> MenuScreen.forModSettings(ModuleManager.get("time_changer"), null));
			ctx.runOnClient(mc -> {
				var time = ModuleManager.get(dev.mordo.kairo.mods.TimeChanger.class);
				time.hour.reset();
				if (time.isEnabled()) {
					time.toggle();
				}
			});
		}
	}

	private void peek(String what, Supplier<net.minecraft.client.gui.screens.Screen> screen) {
		ctx.runOnClient(mc -> mc.gui.setScreen(screen.get()));
		ctx.waitTicks(40);
		ctx.runOnClient(mc -> Peek.testHold = true);
		ctx.waitTicks(30);
		shoot(what);
		ctx.runOnClient(mc -> Peek.testHold = false);
		ctx.waitTicks(20);
	}

	// ---- HUD style ----

	private void hudStyle() {
		screen("hud_style_page", () -> MenuScreen.forModSettings(ModuleManager.get(SharedHudStyle.class), null));
		screen("hud_style_mod_shared", () -> MenuScreen.forModSettings(ModuleManager.get("keystrokes"), null));
		ctx.runOnClient(mc -> ((dev.mordo.kairo.hud.HudElement) ModuleManager.get("keystrokes")).takeOwnStyle());
		ctx.waitTicks(30);
		shoot("hud_style_only_this_mod_banner");
		ctx.runOnClient(mc -> ((dev.mordo.kairo.hud.HudElement) ModuleManager.get("keystrokes")).ownStyle.set(false));
		ctx.waitTicks(10);
	}

	// ---- Music (an addon in both editions) ----

	private void music() {
		if (ModuleManager.get("now_playing") == null) {
			Kairo.LOGGER.warn("CHECK feature shots: Music isn't loaded");
			return;
		}
		mod("music_now_playing", "now_playing");
		mod("music_visualiser", "music_visualizer");
	}

	// ---- helpers ----

	private void mod(String what, String id) {
		screen(what, () -> MenuScreen.forModSettings(ModuleManager.get(id), null));
	}

	private void screen(String what, Supplier<net.minecraft.client.gui.screens.Screen> screen) {
		ctx.runOnClient(mc -> mc.gui.setScreen(screen.get()));
		ctx.waitTicks(50);
		shoot(what);
	}

	private void voidPage(String what, Consumer<VoidVisualsPage> setup) {
		ctx.runOnClient(mc -> {
			MenuScreen screen = MenuScreen.openOn(MenuScreen::visualsPage, null);
			mc.gui.setScreen(screen);
			setup.accept((VoidVisualsPage) screen.visualsPage());
		});
		ctx.waitTicks(50);
		shoot(what);
	}
}
