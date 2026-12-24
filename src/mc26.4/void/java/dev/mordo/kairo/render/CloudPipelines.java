package dev.mordo.kairo.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.jspecify.annotations.Nullable;

/** Which of Minecraft's cloud pipelines the cloud styles stand in for: Fancy and Fast (Improved Transparency uses the same two). */
final class CloudPipelines {
	private CloudPipelines() {
	}

	/** Ours for one of Minecraft's that colours clouds; null for any other. */
	static @Nullable RenderPipeline styled(RenderPipeline vanilla) {
		if (vanilla == RenderPipelines.clouds(new RenderPipelines.CloudParameters(true))) {
			return VoidPipelines.CLOUDS;
		}
		return vanilla == RenderPipelines.clouds(new RenderPipelines.CloudParameters(false)) ? VoidPipelines.FLAT_CLOUDS : null;
	}

	static boolean isOurs(RenderPipeline pipeline) {
		return pipeline == VoidPipelines.CLOUDS || pipeline == VoidPipelines.FLAT_CLOUDS;
	}
}
