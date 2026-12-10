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

	private VoidPipelines() {
	}
}
