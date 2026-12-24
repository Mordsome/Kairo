package dev.mordo.kairo.test;

import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.gui.KairoScreen;
import dev.mordo.kairo.gui.main.MainMenuScreen;
import dev.mordo.kairo.gui.main.MainMenuSettingsScreen;
import dev.mordo.kairo.gui.menu.LookPage;
import dev.mordo.kairo.gui.menu.MenuScreen;
import dev.mordo.kairo.gui.widgets.Button;
import dev.mordo.kairo.gui.widgets.Widget;
import dev.mordo.kairo.gui.widgets.WidgetHost;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

import java.lang.reflect.Field;
import java.util.List;

/** Back leads where you came from: Look's buttons to the main menu's settings, with either main menu, and in a world. */
final class BackCheck {
	private final ClientGameTestContext ctx;

	BackCheck(ClientGameTestContext ctx) {
		this.ctx = ctx;
	}

	void menus() {
		boolean before = ctx.computeOnClient(mc -> ClientSettings.INSTANCE.customMainMenu.isOn());
		dev.mordo.kairo.gui.main.MainScreens.testOverride = true; // the real swap to Kairo's main menu
		for (boolean kairo : new boolean[]{false, true}) {
			ctx.runOnClient(mc -> {
				ClientSettings.INSTANCE.customMainMenu.set(kairo);
				mc.gui.setScreen(new TitleScreen());
			});
			ctx.waitTicks(15);
			ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(m -> m.look().at("Wallpaper"), mc.gui.screen())));
			for (String button : new String[]{"More main menu options", "Choose a background"}) {
				thereAndBack(button);
			}
			ctx.runOnClient(mc -> mc.gui.screen().onClose());
			ctx.waitTicks(20);
			Class<?> want = kairo ? MainMenuScreen.class : TitleScreen.class;
			check("then Esc shows the main menu (Kairo's: " + kairo + ")", ctx.computeOnClient(mc -> want.isInstance(mc.gui.screen())));
		}
		// The style changed in Look: Esc leads to the new one.
		ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(m -> m.look().at("Wallpaper"), new MainMenuScreen())));
		ctx.waitTicks(15);
		ctx.runOnClient(mc -> {
			ClientSettings.INSTANCE.customMainMenu.set(false);
			mc.gui.screen().onClose();
		});
		ctx.waitTicks(20);
		check("a style changed in Look is there after Esc", ctx.computeOnClient(mc -> mc.gui.screen() instanceof TitleScreen));
		ctx.runOnClient(mc -> {
			ClientSettings.INSTANCE.customMainMenu.set(before);
			dev.mordo.kairo.gui.main.MainScreens.testOverride = false;
			mc.gui.setScreen(new TitleScreen());
		});
		ctx.waitTicks(10);
	}

	void world() {
		ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(m -> m.look().at("Wallpaper"), null)));
		thereAndBack("More main menu options");
		ctx.runOnClient(mc -> mc.gui.screen().onClose());
		ctx.waitTicks(20);
		check("then Esc is back in the world", ctx.computeOnClient(mc -> mc.gui.screen() == null && mc.level != null));
	}

	private void thereAndBack(String button) {
		ctx.waitTicks(20);
		press(button);
		ctx.waitTicks(25);
		check(button + " opens the main menu's settings", ctx.computeOnClient(mc -> mc.gui.screen() instanceof MainMenuSettingsScreen));
		ctx.runOnClient(mc -> mc.gui.screen().onClose()); // what Back, Done and Esc all do
		ctx.waitTicks(25);
		check("Back from " + button + " is Look again", ctx.computeOnClient(mc -> mc.gui.screen() instanceof MenuScreen m && m.currentPage() instanceof LookPage));
	}

	/** A real click in the middle of the button with this text. */
	private void press(String text) {
		double[] at = ctx.computeOnClient(mc -> {
			Screen screen = mc.gui.screen();
			try {
				Field widgets = WidgetHost.class.getDeclaredField("current");
				Field label = Button.class.getDeclaredField("label");
				widgets.setAccessible(true);
				label.setAccessible(true);
				for (Object w : (List<?>) widgets.get(((MenuScreen) screen).host())) {
					if (w instanceof Button b && text.equals(label.get(b))) {
						double k = ((KairoScreen) screen).unit() * mc.getWindow().getGuiScale();
						return new double[]{(((Widget) b).x + b.w / 2) * k, (b.y + b.h / 2) * k};
					}
				}
			} catch (ReflectiveOperationException ex) {
				throw new RuntimeException(ex);
			}
			return null;
		});
		if (at == null) {
			throw new AssertionError("no button " + text);
		}
		ctx.getInput().setCursorPos(at[0], at[1]);
		ctx.waitTicks(2);
		ctx.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
	}

	private static void check(String what, boolean ok) {
		Kairo.LOGGER.info("CHECK back: {} {}", what, ok);
		if (!ok) {
			throw new AssertionError(what);
		}
	}
}
