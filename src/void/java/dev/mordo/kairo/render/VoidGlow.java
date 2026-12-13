package dev.mordo.kairo.render;

import dev.mordo.kairo.cosmetics.Geo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jspecify.annotations.Nullable;

/**
 * How the visuals of 0.5.0 draw their light: as Geo.glowType(), but the same from both sides. Minecraft shades the back
 * of see-through entities darker, which puts grey wedges into rings and round lights.
 */
public final class VoidGlow {
	private static @Nullable RenderType type;

	private VoidGlow() {
	}

	public static RenderType type() {
		if (type == null) {
			type = RenderType.create("kairo_void_glow", RenderSetup.builder(VoidPipelines.GLOW).setOitPipelines(RenderPipelines.OIT_ENTITY_EMISSIVE)
				.withTexture("Sampler0", Geo.white()).useOverlay().sortOnUpload().createRenderSetup());
		}
		return type;
	}
}
