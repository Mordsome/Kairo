package dev.mordo.kairo.port;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;

import java.util.function.Consumer;

/** What Kairo's own pipelines start from, and how they join Improved Transparency (which draws in three stages). */
public final class Pipelines {
	/** Minecraft's entity drawing at full brightness. */
	public static final RenderPipeline.Snippet ENTITY_LIGHT = RenderPipelines.ENTITY_EMISSIVE_SNIPPET;
	/** The same for a {@link SeeThrough}. */
	public static final RenderPipeline.Snippet SEE_THROUGH_ENTITY = RenderPipelines.OIT_ENTITY_SNIPPET;
	public static final RenderPipeline.Snippet CLOUDS = RenderPipelines.CLOUDS_SNIPPET;

	private Pipelines() {
	}

	/** One pipeline for each stage of Improved Transparency. */
	public record SeeThrough(OitPipelineSet stages) {
		/** Minecraft's own for glowing entities. */
		public static final SeeThrough ENTITY_LIGHT = new SeeThrough(RenderPipelines.OIT_ENTITY_EMISSIVE);

		/** {@code colour} changes the last stage, the one that has colours. */
		public static SeeThrough of(String name, RenderPipeline.Builder base, Consumer<RenderPipeline.Builder> colour) {
			return new SeeThrough(OitPipelineSet.builder(name, base).withAccumulateModifier(colour).build());
		}
	}

	/** A render type drawn with {@code pipeline}, always. */
	public static RenderSetup.RenderSetupBuilder setup(RenderPipeline pipeline) {
		return RenderSetup.builder(pipeline);
	}

	/** A see-through render type: {@code pipeline}, or {@code improved} with Improved Transparency on. */
	public static RenderSetup.RenderSetupBuilder setup(RenderPipeline pipeline, SeeThrough improved) {
		return RenderSetup.builder(pipeline).setOitPipelines(improved.stages());
	}
}
