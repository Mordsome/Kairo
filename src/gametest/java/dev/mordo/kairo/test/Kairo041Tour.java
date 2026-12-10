package dev.mordo.kairo.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mordo.kairo.Kairo;
import dev.mordo.kairo.api.Addons;
import dev.mordo.kairo.api.MenuLook;
import dev.mordo.kairo.api.Pointer;
import dev.mordo.kairo.core.ClientSettings;
import dev.mordo.kairo.gui.main.MainMenuScreen;
import dev.mordo.kairo.gui.menu.MenuScreen;
import dev.mordo.kairo.render.Colors;
import dev.mordo.kairo.render.Shapes;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

import java.util.Map;

/**
 * Kairo 0.4.1 (run with build/tour-041): text colour per surface (a stand-in look whose picked items are black blocks
 * with yellow text), accent text on light looks, the Pointer, and liquid glass (a test screen over the world).
 */
final class Kairo041Tour {
	/** A light look that draws picked surfaces as solid ink blocks and asks for yellow text on them. */
	static final class InvertingLook implements MenuLook {
		static boolean picked(int tint, int stroke) {
			return coloured(tint) && Colors.alpha(tint) > 30 || coloured(stroke) && Colors.alpha(stroke) > 150;
		}

		static boolean coloured(int c) {
			int r = c >> 16 & 255;
			int g = c >> 8 & 255;
			int b = c & 255;
			return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) >= 24;
		}

		@Override
		public String id() {
			return "test-inverting";
		}

		@Override
		public String name() {
			return "Test inverting";
		}

		@Override
		public void panel(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int tint, int stroke, float sw, float opacity) {
			boolean ink = picked(tint, stroke) && !(w > 400 && h > 240);
			Shapes.rect(g, x, y, w, h, Math.min(radius, 6), Colors.multiplyAlpha(ink ? 0xFF15151B : 0xFFF7F4EC, opacity),
				Colors.multiplyAlpha(0xFF15151B, opacity), 1.5f);
		}

		@Override
		public void sector(GuiGraphicsExtractor g, float cx, float cy, float innerR, float outerR, float midAngle, float halfAngle, float gap,
						   float cornerRadius, int tint, int stroke, float sw, float opacity) {
			Shapes.sector(g, cx, cy, innerR, outerR, midAngle, halfAngle, gap, cornerRadius,
				Colors.multiplyAlpha(picked(tint, stroke) ? 0xFF15151B : 0xFFF7F4EC, opacity), Colors.multiplyAlpha(0xFF15151B, opacity), 1.5f);
		}

		@Override
		public void backdrop(GuiGraphicsExtractor g, float opacity, float dim, float vignette) {
			g.fill(0, 0, g.guiWidth(), g.guiHeight(), Colors.withAlpha(0xFFE9E4D6, 0.92f * opacity));
		}

		@Override
		public int textColor() {
			return 0xFF15151B;
		}

		@Override
		public int textColorOn(int tint, int stroke) {
			return picked(tint, stroke) ? 0xFFFFD34D : 0;
		}
	}

	/** Liquid glass samples over the world: panels, a lit button, a held (stretched) one and ring segments. */
	static final class GlassScreen extends Screen {
		GlassScreen() {
			super(Component.literal("Liquid glass"));
		}

		@Override
		public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
			int w = g.guiWidth();
			int h = g.guiHeight();
			float lx = Pointer.x();
			float ly = Pointer.y();
			Shapes.LiquidGlass panel = new Shapes.LiquidGlass(0x40FFFFFF, 0x18A0C8FF, 0x66FFFFFF, 1, 10, 14, 0.6f, 0.8f, lx, ly, 0.35f, 0xFFFFFFFF);
			Shapes.liquidGlass(g, w * 0.06f, h * 0.06f, w * 0.4f, h * 0.22f, 18, panel, 1);
			Shapes.LiquidGlass button = new Shapes.LiquidGlass(0x30FFFFFF, 0x10FFFFFF, 0x55FFFFFF, 1, 7, 9, 0.8f, 1f, lx, ly, 0.5f, 0xFF9ED8FF);
			Shapes.liquidGlass(g, w * 0.55f, h * 0.12f, w * 0.3f, 34, 17, button, 1);
			// A held control, stretched a little around its centre.
			float bx = w * 0.55f + w * 0.15f;
			float by = h * 0.32f + 17;
			g.pose().pushMatrix();
			g.pose().translate(bx, by);
			g.pose().scale(Pointer.down() ? 1.12f : 1f, Pointer.down() ? 0.92f : 1f);
			g.pose().translate(-bx, -by);
			Shapes.liquidGlass(g, w * 0.55f, h * 0.32f, w * 0.3f, 34, 17, button, 1);
			g.pose().popMatrix();
			// Ring segments.
			float cx = w * 0.7f;
			float cy = h * 0.72f;
			for (int i = 0; i < 6; i++) {
				Shapes.liquidGlassSector(g, cx, cy, 26, 70, (float) (i * Math.PI / 3), (float) (Math.PI / 6), 4, 8, panel, 1);
			}
			// A strong strip straddling the horizon: the bending and the colour fringe should show along its edges.
			Shapes.liquidGlass(g, w * 0.04f, h * 0.33f, w * 0.42f, h * 0.14f, 20,
				new Shapes.LiquidGlass(0x10FFFFFF, 0x10FFFFFF, 0x80FFFFFF, 1, 30, 24, 1f, 0.9f, lx, ly, 0, 0), 1);
			// The no-bend fallback for comparison (no blur behind it would look the same).
			Shapes.liquidGlass(g, w * 0.06f, h * 0.72f, w * 0.3f, h * 0.18f, 12,
				new Shapes.LiquidGlass(0x50FFFFFF, 0x20FFFFFF, 0x66FFFFFF, 1, 0, 0, 0, 0.6f, Float.NaN, Float.NaN, 0, 0), 1);
		}

		@Override
		public boolean isPauseScreen() {
			return false;
		}
	}

	void run(ClientGameTestContext ctx) {
		ctx.getInput().resizeWindow(1280, 720);
		ctx.waitFor(mc -> mc.gui.overlay() == null);
		ctx.runOnClient(mc -> ClientSettings.INSTANCE.onboarded.set(true));
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = false);
			world.getServer().runCommand("tp @p 0 -60 0 0 10");
			world.getServer().runCommand("time set noon");
			world.getConnection().waitForChunksRender();
			ctx.waitTicks(10);

			// Liquid glass over the world, with the cursor on the top button, then held.
			ctx.runOnClient(mc -> mc.gui.setScreen(new GlassScreen()));
			ctx.waitTicks(10);
			double scale = ctx.computeOnClient(mc -> mc.getWindow().getGuiScale());
			double[] over = ctx.computeOnClient(mc -> new double[]{mc.getWindow().getGuiScaledWidth() * 0.62 * scale, (mc.getWindow().getGuiScaledHeight() * 0.12 + 17) * scale});
			ctx.getInput().setCursorPos(over[0], over[1]);
			ctx.waitTicks(5);
			ctx.takeScreenshot("k041_1_liquid_glass");
			ctx.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(5);
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK pointer while held: down {}, at ({}, {}), went down at ({}, {})",
				Pointer.down(), Math.round(Pointer.x()), Math.round(Pointer.y()), Math.round(Pointer.downX()), Math.round(Pointer.downY())));
			ctx.takeScreenshot("k041_2_liquid_glass_held");
			ctx.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(3);
			ctx.runOnClient(mc -> Kairo.LOGGER.info("CHECK pointer after release: down {}", Pointer.down()));

			// Text per surface: the stand-in look, picked items black with yellow text.
			ctx.runOnClient(mc -> {
				install(new InvertingLook());
				MenuScreen menu = MenuScreen.openOn(MenuScreen::visualsPage, null);
				mc.gui.setScreen(menu);
			});
			ctx.waitTicks(30);
			ctx.takeScreenshot("k041_3_visuals_inverting");
			ctx.runOnClient(mc -> mc.gui.setScreen(new MenuScreen(MenuScreen::ring)));
			ctx.waitTicks(30);
			double[] seg = ctx.computeOnClient(mc -> new double[]{mc.getWindow().getWidth() / 2.0, mc.getWindow().getHeight() / 2.0 - mc.getWindow().getHeight() * 0.2});
			ctx.getInput().setCursorPos(seg[0], seg[1]);
			ctx.waitTicks(15);
			ctx.takeScreenshot("k041_4_ring_inverting");
			ctx.runOnClient(mc -> mc.gui.setScreen(new PauseScreen(true)));
			ctx.waitTicks(15);
			double[] back = ctx.computeOnClient(mc -> new double[]{mc.getWindow().getWidth() / 2.0, mc.getWindow().getHeight() * 0.33});
			ctx.getInput().setCursorPos(back[0], back[1]);
			ctx.waitTicks(10);
			ctx.takeScreenshot("k041_5_pause_inverting");
			ctx.runOnClient(mc -> mc.gui.setScreen(null));
		}
		ctx.runOnClient(mc -> mc.gui.setScreen(new MainMenuScreen()));
		ctx.waitTicks(40);
		ctx.takeScreenshot("k041_6_main_menu_inverting");
		ctx.runOnClient(mc -> {
			uninstall();
			mc.gui.setScreen(new TitleScreen());
		});
		ctx.waitTicks(5);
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
		looks().remove("test-inverting");
		ClientSettings.INSTANCE.menuLook.reset();
	}
}
