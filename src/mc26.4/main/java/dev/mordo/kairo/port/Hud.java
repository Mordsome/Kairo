package dev.mordo.kairo.port;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;

import java.util.function.UnaryOperator;

/** Adds layers to Minecraft's HUD and replaces its own. */
public final class Hud {
	private Hud() {
	}

	/** On top of everything on the HUD. */
	public static void addLast(Identifier id, HudDraw draw) {
		HudElementRegistry.addLast(id, g -> draw.draw(g, g.deltaTracker()));
	}

	/** Swaps one of Minecraft's own layers; {@code replacement} gets the old one, to draw it or not. */
	public static void replace(Identifier id, UnaryOperator<HudDraw> replacement) {
		HudElementRegistry.replaceElement(id, vanilla -> {
			HudDraw draw = replacement.apply((g, delta) -> vanilla.extractRenderState(g));
			return g -> draw.draw(g, g.deltaTracker());
		});
	}
}
