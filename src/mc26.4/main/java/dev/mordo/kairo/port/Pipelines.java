package dev.mordo.kairo.port;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/** What Kairo's own pipelines start from, and how they join Improved Transparency (which draws in three stages). */
public final class Pipelines {
	/** Minecraft's entity drawing at full brightness. */
	public static final RenderPipeline.Snippet ENTITY_LIGHT = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
		.withBindGroupLayout(BindGroupLayouts.LIGHTING)
		.withVertexShader("core/entity")
		.withFragmentShader("core/entity")
		.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
		.withVertexBinding(0, DefaultVertexFormat.ENTITY)
		.withPrimitiveTopology(PrimitiveTopology.QUADS)
		.withShaderDefine("EMISSIVE")
		.withDepthStencilState(DepthStencilState.DEFAULT)
		.buildSnippet();
	/** The same for a {@link SeeThrough}. */
	public static final RenderPipeline.Snippet SEE_THROUGH_ENTITY = RenderPipeline.builder()
		.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
		.withBindGroupLayout(BindGroupLayouts.FOG)
		.withBindGroupLayout(BindGroupLayouts.LIGHTING)
		.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
		.withVertexShader("core/entity")
		.withFragmentShader("core/entity")
		.withVertexBinding(0, DefaultVertexFormat.ENTITY)
		.withPrimitiveTopology(PrimitiveTopology.QUADS)
		.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
		.withShaderDefine("ALPHA_CUTOUT", 0.1F)
		.buildSnippet();
	public static final RenderPipeline.Snippet CLOUDS = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
		.withVertexShader("core/clouds")
		.withFragmentShader("core/clouds")
		.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
		.withPrimitiveTopology(PrimitiveTopology.QUADS)
		.withBindGroupLayout(BindGroupLayouts.CLOUD_INFO)
		.withDepthStencilState(DepthStencilState.DEFAULT)
		.buildSnippet();

	private Pipelines() {
	}

	/** One pipeline for each stage of Improved Transparency. */
	public record SeeThrough(Function<OitStage, RenderPipeline> stages) {
		/** Minecraft's own for glowing entities. */
		public static final SeeThrough ENTITY_LIGHT = new SeeThrough(stage -> RenderPipelines.entity(
			new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.TRANSLUCENT_EMISSIVE, stage)));

		/** {@code colour} changes the last stage, the one that has colours. */
		public static SeeThrough of(String name, RenderPipeline.Builder base, Consumer<RenderPipeline.Builder> colour) {
			RenderPipeline.Snippet shared = base.buildSnippet();
			Map<OitStage, RenderPipeline> stages = new EnumMap<>(OitStage.class);
			for (OitStage stage : OitStage.values()) {
				RenderPipeline.Builder builder = RenderPipeline.builder(shared, switch (stage) {
					case DEPTH_BOUNDS -> RenderPipelines.OIT_DEPTH_BOUNDS_SNIPPET;
					case TRANSMITTANCE -> RenderPipelines.OIT_TRANSMITTANCE_SNIPPET;
					case ACCUMULATE -> RenderPipelines.OIT_ACCUMULATE_SNIPPET;
				}).withLocation("pipeline/oit_" + stage.name().toLowerCase(Locale.ROOT) + "_" + name);
				if (stage == OitStage.ACCUMULATE) {
					colour.accept(builder);
				}
				stages.put(stage, builder.build());
			}
			return new SeeThrough(stages::get);
		}
	}

	/** A render type drawn with {@code pipeline}, always. */
	public static RenderSetup.RenderSetupBuilder setup(RenderPipeline pipeline) {
		return RenderSetup.nonOitBuilder(pipeline);
	}

	/** A see-through render type: {@code pipeline}, or {@code improved} with Improved Transparency on. */
	public static RenderSetup.RenderSetupBuilder setup(RenderPipeline pipeline, SeeThrough improved) {
		return RenderSetup.builder((@Nullable OitStage stage) -> stage == null ? pipeline : improved.stages().apply(stage));
	}
}
