package dev.mordo.kairo.port;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;

/** Drawing Minecraft's own images, HUD and screens. */
public final class Gui {
	/** How Minecraft draws its GUI images, and its crosshair (which inverts what's behind it). */
	public static final RenderPipeline TEXTURED = RenderPipelines.GUI_TEXTURED;
	public static final RenderPipeline CROSSHAIR = RenderPipelines.CROSSHAIR;

	private Gui() {
	}

	/** The whole HUD, as in game. */
	public static void hud(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		mc.gui.hud.extractRenderState(g, mc.getDeltaTracker());
	}

	/** A screen's contents without its background, with the mouse nowhere near it. */
	public static void screen(GuiGraphicsExtractor g, Screen screen) {
		screen.extractRenderState(g, -1000, -1000, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
	}

	/** A chat box as it looks while you play. */
	public static void chat(GuiGraphicsExtractor g, ChatComponent chat) {
		Minecraft mc = Minecraft.getInstance();
		chat.extractRenderState(g, mc.font, mc.gui.hud.getGuiTicks(), -1, -1, ChatComponent.DisplayMode.FOREGROUND, false);
	}
}
