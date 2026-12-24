package dev.mordo.kairo.port;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.RenderPassLayouts;

import java.util.function.Supplier;

/** Drawing straight onto a texture. */
public final class Passes {
	private Passes() {
	}

	/** Starts drawing over what {@code target} has (an ordinary RGBA texture). Close it when done. */
	public static RenderPass open(CommandEncoder encoder, Supplier<String> label, GpuTextureView target) {
		return encoder.createRenderPass(label, RenderPassLayouts.COLOR_ONLY, target);
	}

	public static RenderPass open(Supplier<String> label, GpuTextureView target) {
		return open(RenderSystem.getDevice().createCommandEncoder(), label, target);
	}

	/** The same with a depth texture. */
	public static RenderPass open(Supplier<String> label, GpuTextureView target, GpuTextureView depth) {
		return RenderSystem.getDevice().createCommandEncoder().createRenderPass(label, RenderPassLayouts.COLOR_DEPTH, target, depth);
	}

	public static void use(RenderPass pass, RenderPipeline pipeline) {
		pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
	}

	/** Compiles a pipeline that draws onto an ordinary texture without depth, before it's needed. */
	public static void warmUp(RenderPipeline pipeline) {
		RenderSystem.getCompiledPipeline(pipeline, RenderPassLayouts.COLOR_ONLY.subpass(0));
	}
}
