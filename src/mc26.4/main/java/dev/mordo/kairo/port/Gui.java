package dev.mordo.kairo.port;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.Screen;

/** Drawing Minecraft's own images, HUD and screens. */
public final class Gui {
	/** How Minecraft draws its GUI images, and its crosshair (which inverts what's behind it). */
	public static final GuiPipeline TEXTURED = GuiPipeline.TEXTURED;
	public static final GuiPipeline CROSSHAIR = GuiPipeline.CROSSHAIR;

	private Gui() {
	}

	/** The whole HUD, as in game. */
	public static void hud(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		mc.gui.hud.extractRenderState(g);
	}

	/** A screen's contents without its background, with the mouse nowhere near it. */
	public static void screen(GuiGraphicsExtractor g, Screen screen) {
		g.extractWithoutMouse(() -> screen.extractRenderState(g));
	}

	/** A chat box as it looks while you play. */
	public static void chat(GuiGraphicsExtractor g, ChatComponent chat) {
		Minecraft mc = Minecraft.getInstance();
		chat.extractRenderState(g, mc.font, mc.gui.hud.getGuiTicks(), ChatComponent.DisplayMode.FOREGROUND, false);
	}
}
