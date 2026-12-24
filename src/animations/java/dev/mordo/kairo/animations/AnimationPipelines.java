package dev.mordo.kairo.animations;

import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.mordo.kairo.core.ClientInfo;
import dev.mordo.kairo.port.Pipelines;

/** The held outline's pipeline, compiled the first time an outline draws. */
final class AnimationPipelines {
	/** Held item outline: vanilla's entity vertex shader, our flat-colour fragment shader, item texture alpha as the shape. */
	public static final RenderPipeline ITEM_SILHOUETTE = RenderPipeline.builder(Pipelines.ENTITY_LIGHT)
		.withLocation(ClientInfo.id("pipeline/item_silhouette"))
		.withFragmentShader(ClientInfo.id("core/silhouette"))
		.withShaderDefine("NO_OVERLAY")
		.withColorTargetState(ColorTargetState.DEFAULT)
		.withCull(false)
		.build();

	private AnimationPipelines() {
	}
}
