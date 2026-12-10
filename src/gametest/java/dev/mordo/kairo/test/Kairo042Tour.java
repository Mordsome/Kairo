package dev.mordo.kairo.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.api.Addons;
import dev.mordo.kairo.api.MenuLook;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.gui.menu.MenuScreen;
import dev.mordo.kairo.gui.widgets.Widget;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;

import java.util.Map;

/**
 * Kairo 0.4.2 (run with build/tour-042): clicks on release while the menu look asks for it. A stand-in look (the
 * 0.4.1 test look, plus clickOnRelease) and the real mouse: a Kairo button, a ring segment and Minecraft's own
 * "Options..." button act only when let go over them, dragging off cancels; with the look saying no, clicks act on
 * press as before.
 */
final class Kairo042Tour {
	static boolean release = true;

	static final class ReleaseLook extends Kairo041Tour.InvertingLook {
		@Override
		public String id() {
			return "test-release";
		}

		@Override
		public boolean clickOnRelease() {
			return release;
		}
	}

	void run(ClientGameTestContext ctx) {
		ctx.getInput().resizeWindow(1280, 720);
		ctx.waitFor(mc -> mc.gui.overlay() == null);
		ctx.runOnClient(mc -> {
			ClientSettings.INSTANCE.onboarded.set(true);
			install(new ReleaseLook());
		});
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = false);
			world.getConnection().waitForChunksRender();
			var input = ctx.getInput();

			// 1. A Kairo button: Visuals' "Back to ring".
			openVisuals(ctx);
			double[] back = ctx.computeOnClient(Kairo042Tour::backButton);
			input.setCursorPos(back[0], back[1]);
			ctx.waitTicks(2);
			input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(5);
			log(ctx, "Kairo button pressed (should still be VisualsPage)");
			ctx.takeScreenshot("k042_1_button_held");
			input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(10);
			log(ctx, "Kairo button released over it (should be RingPage)");

			// 2. Pressed, dragged off, let go elsewhere: nothing.
			openVisuals(ctx);
			back = ctx.computeOnClient(Kairo042Tour::backButton);
			input.setCursorPos(back[0], back[1]);
			ctx.waitTicks(2);
			input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(3);
			input.setCursorPos(back[0] + 400, back[1] + 300);
			ctx.waitTicks(3);
			input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(10);
			log(ctx, "Kairo button dragged off (should still be VisualsPage)");

			// 3. A ring segment: the top one (Mods), and one dragged to another segment.
			ctx.runOnClient(mc -> mc.gui.setScreen(new MenuScreen(MenuScreen::ring)));
			ctx.waitTicks(30);
			double[] top = ctx.computeOnClient(mc -> new double[]{mc.getWindow().getWidth() / 2.0, mc.getWindow().getHeight() * 0.3});
			double[] bottom = ctx.computeOnClient(mc -> new double[]{mc.getWindow().getWidth() / 2.0, mc.getWindow().getHeight() * 0.7});
			input.setCursorPos(top[0], top[1]);
			ctx.waitTicks(3);
			input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(3);
			input.setCursorPos(bottom[0], bottom[1]);
			ctx.waitTicks(3);
			input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(10);
			log(ctx, "ring segment pressed, let go over another (should still be RingPage)");
			input.setCursorPos(top[0], top[1]);
			ctx.waitTicks(3);
			input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(4);
			log(ctx, "ring segment held (should still be RingPage)");
			input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(10);
			log(ctx, "ring segment let go over it (should be ModsPage)");

			// 4. Minecraft's own button: the pause menu's "Options...".
			ctx.runOnClient(mc -> mc.gui.setScreen(new PauseScreen(true)));
			ctx.waitTicks(15);
			double[] options = ctx.computeOnClient(Kairo042Tour::optionsButton);
			input.setCursorPos(options[0], options[1]);
			ctx.waitTicks(2);
			input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(4);
			log(ctx, "Options... pressed (should still be PauseScreen)");
			input.setCursorPos(options[0] + 500, options[1] + 200);
			ctx.waitTicks(3);
			input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(6);
			log(ctx, "Options... dragged off (should still be PauseScreen)");
			input.setCursorPos(options[0], options[1]);
			ctx.waitTicks(3);
			input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(3);
			input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(8);
			log(ctx, "Options... let go over it (should be OptionsScreen)");

			// 5. The look says no: clicks act on press again.
			ctx.runOnClient(mc -> release = false);
			openVisuals(ctx);
			back = ctx.computeOnClient(Kairo042Tour::backButton);
			input.setCursorPos(back[0], back[1]);
			ctx.waitTicks(2);
			input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(10);
			log(ctx, "look says no, Kairo button pressed (should be RingPage already)");
			input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
		}
		ctx.runOnClient(mc -> {
			uninstall();
			mc.gui.setScreen(new TitleScreen());
		});
		ctx.waitTicks(5);
	}

	private static void openVisuals(ClientGameTestContext ctx) {
		ctx.runOnClient(mc -> mc.gui.setScreen(MenuScreen.openOn(MenuScreen::visualsPage, null)));
		ctx.waitTicks(30);
	}

	private static void log(ClientGameTestContext ctx, String what) {
		ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK {}: {}", what, mc.gui.screen() instanceof MenuScreen m
			? m.currentPage().getClass().getSimpleName() : mc.gui.screen() == null ? "no screen" : mc.gui.screen().getClass().getSimpleName()));
	}

	/** The centre of the open page's "Back" button, in window pixels. */
	private static double[] backButton(Minecraft mc) {
		try {
			MenuScreen menu = (MenuScreen) mc.gui.screen();
			var field = dev.mordo.kairo.gui.menu.PanelPage.class.getDeclaredField("back");
			field.setAccessible(true);
			Widget back = (Widget) field.get(menu.currentPage());
			double unit = menu.unit() * mc.getWindow().getGuiScale();
			return new double[]{(back.x + back.w / 2) * unit, (back.y + back.h / 2) * unit};
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
	}

	/** The centre of the pause menu's "Options..." button, in window pixels. */
	private static double[] optionsButton(Minecraft mc) {
		for (var child : mc.gui.screen().children()) {
			if (child instanceof AbstractWidget widget && widget.getMessage().getString().startsWith("Options")) {
				double scale = mc.getWindow().getGuiScale();
				return new double[]{(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
			}
		}
		throw new IllegalStateException("No Options... button");
	}

	@SuppressWarnings("unchecked")
	private static Map<String, MenuLook> looks() {
		try {
			var field = Addons.class.getDeclaredField("LOOKS");
			field.setAccessible(true);
			return (Map<String, MenuLook>) field.get(null);
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
	}

	private static void install(MenuLook look) {
		looks().put(look.id(), look);
		ClientSettings.INSTANCE.menuLook.set(look.id());
	}

	private static void uninstall() {
		looks().remove("test-release");
		ClientSettings.INSTANCE.menuLook.reset();
	}
}
