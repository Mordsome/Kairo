package dev.mordo.kairo.port;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Supplier;

/** Drawing straight onto a texture. */
public final class Passes {
	private Passes() {
	}

	/** Starts drawing over what {@code target} has (an ordinary RGBA texture). Close it when done. */
	public static RenderPass open(CommandEncoder encoder, Supplier<String> label, GpuTextureView target) {
		return encoder.createRenderPass(label, target, Optional.empty());
	}

	public static RenderPass open(Supplier<String> label, GpuTextureView target) {
		return open(RenderSystem.getDevice().createCommandEncoder(), label, target);
	}

	/** The same with a depth texture. */
	public static RenderPass open(Supplier<String> label, GpuTextureView target, GpuTextureView depth) {
		return RenderSystem.getDevice().createCommandEncoder().createRenderPass(label, target, Optional.empty(), depth, OptionalDouble.empty());
	}

	public static void use(RenderPass pass, RenderPipeline pipeline) {
		pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
	}

	/** Compiles a pipeline that draws onto an ordinary texture without depth, before it's needed. */
	public static void warmUp(RenderPipeline pipeline) {
		RenderSystem.getCompiledPipeline(pipeline);
	}
}
