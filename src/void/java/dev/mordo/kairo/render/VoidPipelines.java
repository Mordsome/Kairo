package dev.mordo.kairo.render;

import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import dev.mordo.kairo.core.ClientInfo;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;

/** Kairo Void's render pipelines. Compiled the first time an effect draws, so a switched-off effect never compiles one. */
public final class VoidPipelines {
	static final BindGroupLayout VOID_CONFIG = BindGroupLayout.builder()
		.withUniform("VoidConfig", UniformType.UNIFORM_BUFFER)
		.build();

	/** Kairo Void's combat effects (slashes, shockwaves, totem blast) over a copy of the frame. */
	public static final RenderPipeline VOID_FX = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
		.withLocation(ClientInfo.id("pipeline/void_fx"))
		.withVertexShader("core/screenquad")
		.withFragmentShader(ClientInfo.id("post/void_fx"))
		.withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
		.withBindGroupLayout(VOID_CONFIG)
		.withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
		.withColorTargetState(ColorTargetState.DEFAULT)
		.build();

	static final BindGroupLayout SKY_INPUTS = BindGroupLayout.builder()
		.withUniform("DepthSampler", UniformType.COMBINED_IMAGE_SAMPLER)
		.withUniform("SolidDepthSampler", UniformType.COMBINED_IMAGE_SAMPLER)
		.withUniform("SkyImage", UniformType.COMBINED_IMAGE_SAMPLER)
		.withUniform("SkyConfig", UniformType.UNIFORM_BUFFER)
		.build();

	static final BindGroupLayout NOIR_INPUTS = BindGroupLayout.builder()
		.withUniform("DepthSampler", UniformType.COMBINED_IMAGE_SAMPLER)
		.withUniform("NoirConfig", UniformType.UNIFORM_BUFFER)
		.build();

	/** Kairo Void's cinematic kill: the world as a white drawing with black outlines, over a copy of it (before the hand). */
	public static final RenderPipeline VOID_NOIR = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
		.withLocation(ClientInfo.id("pipeline/void_noir"))
		.withVertexShader("core/screenquad")
		.withFragmentShader(ClientInfo.id("post/void_noir"))
		.withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
		.withBindGroupLayout(NOIR_INPUTS)
		.withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
		.withColorTargetState(ColorTargetState.DEFAULT)
		.build();

	/** "Your look: Hologram": your own player in see-through light with scan lines (vanilla's entity vertex shader). */
	public static final RenderPipeline HOLOGRAM = RenderPipeline.builder(RenderPipelines.ENTITY_EMISSIVE_SNIPPET)
		.withLocation(ClientInfo.id("pipeline/hologram"))
		.withFragmentShader(ClientInfo.id("core/hologram"))
		.withShaderDefine("NO_OVERLAY")
		.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
		.build();

	/** Plain light on both sides, over what's behind it (see VoidGlow). */
	public static final RenderPipeline GLOW = RenderPipeline.builder(RenderPipelines.ENTITY_EMISSIVE_SNIPPET)
		.withLocation(ClientInfo.id("pipeline/void_glow"))
		.withBindGroupLayout(BindGroupLayouts.SAMPLER1)
		.withShaderDefine("NO_CARDINAL_LIGHTING")
		.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
		.withDepthStencilState(new com.mojang.renderpearl.api.pipeline.DepthStencilState(
			com.mojang.renderpearl.api.pipeline.DepthStencilState.DEFAULT.depthTest(), false))
		.withCull(false)
		.build();

	/** Player trail "Afterimage": the same light, more solid and without scan lines. */
	public static final RenderPipeline AFTERIMAGE = RenderPipeline.builder(RenderPipelines.ENTITY_EMISSIVE_SNIPPET)
		.withLocation(ClientInfo.id("pipeline/afterimage"))
		.withFragmentShader(ClientInfo.id("core/hologram"))
		.withShaderDefine("NO_OVERLAY")
		.withShaderDefine("AFTERIMAGE")
		.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
		.build();

	/** The same three with Improved Transparency: Minecraft stops with an error for a see-through type without these. */
	public static final OitPipelineSet OIT_HOLOGRAM = OitPipelineSet.builder("kairo_hologram", hologram()).build();
	public static final OitPipelineSet OIT_AFTERIMAGE = OitPipelineSet.builder("kairo_afterimage", hologram().withShaderDefine("AFTERIMAGE")).build();
	public static final OitPipelineSet OIT_NETHER_PORTAL = OitPipelineSet.builder("kairo_nether_portal",
		RenderPipeline.builder()
			.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
			.withBindGroupLayout(BindGroupLayouts.FOG)
			.withVertexShader(ClientInfo.id("core/void_portal"))
			.withFragmentShader(ClientInfo.id("core/void_nether_portal"))
			.withVertexBinding(0, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR)
			.withPrimitiveTopology(PrimitiveTopology.QUADS)
			.withCull(false))
		.withAccumulateModifier(b -> b.withBindGroupLayout(BindGroupLayouts.GLOBALS)) // the other stages have it already
		.build();

	private static RenderPipeline.Builder hologram() {
		return RenderPipeline.builder(RenderPipelines.OIT_ENTITY_SNIPPET)
			.withFragmentShader(ClientInfo.id("core/hologram"))
			.withShaderDefine("EMISSIVE")
			.withShaderDefine("NO_OVERLAY");
	}

	/** Kairo Void's cosmic sky, aurora, sunsets and depth fog, over a copy of the world (before the hand). */
	public static final RenderPipeline VOID_SKY = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
		.withLocation(ClientInfo.id("pipeline/void_sky"))
		.withVertexShader("core/screenquad")
		.withFragmentShader(ClientInfo.id("post/void_sky"))
		.withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
		.withBindGroupLayout(SKY_INPUTS)
		.withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
		.withColorTargetState(ColorTargetState.DEFAULT)
		.build();

	static final BindGroupLayout PANORAMA_CONFIG = BindGroupLayout.builder()
		.withUniform("PanoramaConfig", UniformType.UNIFORM_BUFFER)
		.build();

	/** Kairo Void's drawn menu background (space scene) in place of the panorama. */
	public static final RenderPipeline VOID_PANORAMA = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
		.withLocation(ClientInfo.id("pipeline/void_panorama"))
		.withVertexShader("core/screenquad")
		.withFragmentShader(ClientInfo.id("post/void_panorama"))
		.withBindGroupLayout(PANORAMA_CONFIG)
		.withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
		.withColorTargetState(ColorTargetState.DEFAULT)
		.build();

	static final BindGroupLayout CLOUD_STYLE = BindGroupLayout.builder()
		.withUniform("CloudMap", UniformType.COMBINED_IMAGE_SAMPLER)
		.withUniform("KairoClouds", UniformType.UNIFORM_BUFFER)
		.build();

	private static RenderPipeline.Builder clouds(String name, RenderPipeline.Snippet... base) {
		return RenderPipeline.builder(base)
			.withLocation(ClientInfo.id("pipeline/" + name))
			.withVertexShader(ClientInfo.id("core/void_clouds"))
			.withFragmentShader(ClientInfo.id("core/void_clouds"))
			.withBindGroupLayout(CLOUD_STYLE);
	}

	/** Cloud styles, for Fancy and Fast clouds, and the same with Improved Transparency (its colour stage). */
	public static final RenderPipeline CLOUDS = clouds("void_clouds", RenderPipelines.CLOUDS_SNIPPET).build();
	public static final RenderPipeline FLAT_CLOUDS = clouds("void_flat_clouds", RenderPipelines.CLOUDS_SNIPPET).withCull(false).build();
	public static final RenderPipeline OIT_CLOUDS = clouds("void_oit_clouds", RenderPipelines.OIT_CLOUDS_SNIPPET,
		RenderPipelines.OIT_ACCUMULATE_SNIPPET).build();
	public static final RenderPipeline OIT_FLAT_CLOUDS = clouds("void_oit_flat_clouds", RenderPipelines.OIT_CLOUDS_SNIPPET,
		RenderPipelines.OIT_ACCUMULATE_SNIPPET).withCull(false).build();

	/** Portal glow: a vortex over a Nether portal (position, place in the portal, size and strength as the colour). */
	public static final RenderPipeline NETHER_PORTAL = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
		.withLocation(ClientInfo.id("pipeline/void_nether_portal"))
		.withVertexShader(ClientInfo.id("core/void_portal"))
		.withFragmentShader(ClientInfo.id("core/void_nether_portal"))
		.withVertexBinding(0, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR)
		.withPrimitiveTopology(PrimitiveTopology.QUADS)
		.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
		.withDepthStencilState(new com.mojang.renderpearl.api.pipeline.DepthStencilState(
			com.mojang.renderpearl.api.pipeline.DepthStencilState.DEFAULT.depthTest(), false))
		.withCull(false)
		.build();

	/** Portal glow on End portals and gateways: layers of stars behind the face (its place in the world, axis and strength). */
	public static final RenderPipeline END_PORTAL = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
		.withLocation(ClientInfo.id("pipeline/void_end_portal"))
		.withVertexShader(ClientInfo.id("core/void_end_portal"))
		.withFragmentShader(ClientInfo.id("core/void_end_portal"))
		.withVertexBinding(0, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR)
		.withPrimitiveTopology(PrimitiveTopology.QUADS)
		.withColorTargetState(ColorTargetState.DEFAULT)
		.withDepthStencilState(com.mojang.renderpearl.api.pipeline.DepthStencilState.DEFAULT)
		.withCull(false)
		.build();

	static final BindGroupLayout SHATTER_CONFIG = BindGroupLayout.builder()
		.withUniform("ShatterConfig", UniformType.UNIFORM_BUFFER)
		.build();

	/** Death: the last picture in pieces. The shards are made in the vertex shader. */
	public static final RenderPipeline SHATTER = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
		.withLocation(ClientInfo.id("pipeline/void_shatter"))
		.withVertexShader(ClientInfo.id("post/void_shatter"))
		.withFragmentShader(ClientInfo.id("post/void_shatter"))
		.withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
		.withBindGroupLayout(SHATTER_CONFIG)
		.withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
		.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
		.withCull(false)
		.build();

	private VoidPipelines() {
	}
}
