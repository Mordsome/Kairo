package dev.mordo.kairo.render;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import org.jspecify.annotations.Nullable;

/** Which of Minecraft's cloud pipelines the cloud styles stand in for: Fancy and Fast, and both again with Improved Transparency. */
final class CloudPipelines {
	private static final RenderPipeline OIT_CLOUDS = VoidPipelines.clouds("void_oit_clouds", RenderPipelines.OIT_CLOUDS_SNIPPET,
		RenderPipelines.OIT_ACCUMULATE_SNIPPET).build();
	private static final RenderPipeline OIT_FLAT_CLOUDS = VoidPipelines.clouds("void_oit_flat_clouds", RenderPipelines.OIT_CLOUDS_SNIPPET,
		RenderPipelines.OIT_ACCUMULATE_SNIPPET).withCull(false).build();

	private CloudPipelines() {
	}

	/** Ours for one of Minecraft's that colours clouds; null for any other. */
	static @Nullable RenderPipeline styled(RenderPipeline vanilla) {
		if (vanilla == RenderPipelines.CLOUDS) {
			return VoidPipelines.CLOUDS;
		}
		if (vanilla == RenderPipelines.FLAT_CLOUDS) {
			return VoidPipelines.FLAT_CLOUDS;
		}
		if (vanilla == RenderPipelines.OIT_CLOUDS.accumulatePipeline()) {
			return OIT_CLOUDS;
		}
		return vanilla == RenderPipelines.OIT_FLAT_CLOUDS.accumulatePipeline() ? OIT_FLAT_CLOUDS : null;
	}

	static boolean isOurs(RenderPipeline pipeline) {
		return pipeline == VoidPipelines.CLOUDS || pipeline == VoidPipelines.FLAT_CLOUDS || pipeline == OIT_CLOUDS || pipeline == OIT_FLAT_CLOUDS;
	}
}
